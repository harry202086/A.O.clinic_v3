package com.aoclinic.app.data.repository

import com.aoclinic.app.core.util.ArabicNormalizer
import com.aoclinic.app.core.util.NetworkMonitor
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.FamilyLink
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PatientStatus
import com.aoclinic.app.domain.model.PhoneOwner
import com.aoclinic.app.domain.repository.DuplicateCheckResult
import com.aoclinic.app.domain.repository.PatientAddResult
import com.aoclinic.app.domain.repository.PatientEdit
import com.aoclinic.app.domain.repository.PatientRepository
import com.aoclinic.app.domain.repository.PatientSyncEvent
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

class PatientRepositoryImpl(
    private val firestore: FirebaseFirestore,
    private val networkMonitor: NetworkMonitor
) : PatientRepository {

    private val _patientsCache = MutableStateFlow<List<Patient>>(emptyList())
    override val patientsCache: StateFlow<List<Patient>> = _patientsCache.asStateFlow()

    private val _isCacheLoaded = MutableStateFlow(false)
    override val isCacheLoaded: StateFlow<Boolean> = _isCacheLoaded.asStateFlow()

    private val _syncEvents = MutableSharedFlow<PatientSyncEvent>(extraBufferCapacity = 64)
    override val syncEvents: SharedFlow<PatientSyncEvent> = _syncEvents.asSharedFlow()

    private var listenerRegistration: ListenerRegistration? = null
    private var activeClinicId: String? = null

    @Synchronized
    override fun startObservingPatients(clinicId: String) {
        if (activeClinicId == clinicId && listenerRegistration != null) return
        stopObservingPatients()
        activeClinicId = clinicId

        val query = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .orderBy("createdAt", Query.Direction.DESCENDING)

        listenerRegistration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                _patientsCache.value = emptyList()
                _isCacheLoaded.value = false
                return@addSnapshotListener
            }
            val patients = snapshot?.documents?.mapNotNull { it.toPatient() } ?: emptyList()
            _patientsCache.value = patients
            _isCacheLoaded.value = true
        }
    }

    @Synchronized
    override fun stopObservingPatients() {
        listenerRegistration?.remove()
        listenerRegistration = null
        activeClinicId = null
        _patientsCache.value = emptyList()
        _isCacheLoaded.value = false
    }

    override fun addPatient(
        clinicId: String,
        patient: Patient,
        createdByUid: String,
        familyLink: FamilyLink?
    ): PatientAddResult {
        val clinicRef = firestore.collection("clinics_v3").document(clinicId)
        val patientsCol = clinicRef.collection("patients")

        val patientId = "PAT_" + patientsCol.document().id
        val patientDocRef = patientsCol.document(patientId)

        val normalizedName = ArabicNormalizer.normalize(patient.fullName)
        val normalizedPhone = ArabicNormalizer.normalizePhone(patient.phone)
        val normalizedPhone2 = patient.phone2?.takeIf { it.isNotBlank() }?.let { ArabicNormalizer.normalizePhone(it) }

        val now = System.currentTimeMillis()

        val finalFamilyId = familyLink?.familyId ?: patient.familyId
        val finalFamilyRole = familyLink?.newPatientRole?.name ?: patient.familyRole

        val patientToCreate = patient.copy(
            familyId = finalFamilyId,
            familyRole = finalFamilyRole
        )

        val patientData = buildPatientMap(
            patientId = patientId,
            clinicId = clinicId,
            patient = patientToCreate,
            normalizedName = normalizedName,
            normalizedPhone = normalizedPhone,
            normalizedPhone2 = normalizedPhone2,
            fileCode = null,
            createdByUid = createdByUid,
            now = now
        )

        val batch = firestore.batch()
        batch.set(patientDocRef, patientData)

        if (familyLink != null && familyLink.candidateRoleToStore != null) {
            val candidateDocRef = patientsCol.document(familyLink.candidateId)
            val candidateUpdates = mapOf<String, Any?>(
                "familyId" to familyLink.familyId,
                "familyRole" to familyLink.candidateRoleToStore.name,
                "updatedAt" to now
            )
            batch.update(candidateDocRef, candidateUpdates)
        }

        val batchTask = batch.commit()
        batchTask.addOnFailureListener { err ->
            val reason = extractErrorReason(err)
            _syncEvents.tryEmit(PatientSyncEvent.Rejected(patient.fullName.trim(), reason))
        }

        val createdPatient = buildPatientModel(
            patientId = patientId,
            clinicId = clinicId,
            patient = patientToCreate,
            normalizedName = normalizedName,
            normalizedPhone = normalizedPhone,
            normalizedPhone2 = normalizedPhone2,
            fileCode = null,
            createdByUid = createdByUid,
            now = now
        )

        _patientsCache.value = listOf(createdPatient) + _patientsCache.value.filter { it.id != createdPatient.id }

        if (familyLink != null && familyLink.candidateRoleToStore != null) {
            _patientsCache.value = _patientsCache.value.map { cached ->
                if (cached.id == familyLink.candidateId) {
                    cached.copy(
                        familyId = familyLink.familyId,
                        familyRole = familyLink.candidateRoleToStore.name,
                        updatedAt = now
                    )
                } else cached
            }
        }

        return PatientAddResult(createdPatient, codePending = true)
    }

    override fun updatePatient(
        clinicId: String,
        patientId: String,
        edit: PatientEdit,
        role: ClinicRole
    ) {
        if (role != ClinicRole.OWNER) return

        val clinicRef = firestore.collection("clinics_v3").document(clinicId)
        val patientDocRef = clinicRef.collection("patients").document(patientId)

        val existing = _patientsCache.value.firstOrNull { it.id == patientId }
        val now = System.currentTimeMillis()

        val ageChanged = existing == null || existing.ageYears != edit.ageYears || existing.ageMonths != edit.ageMonths
        val newAgeAsOf = if (ageChanged) now else existing.ageAsOf

        val normalizedName = ArabicNormalizer.normalize(edit.fullName)
        val normalizedPhone = ArabicNormalizer.normalizePhone(edit.phone)
        val normalizedPhone2 = edit.phone2?.takeIf { it.isNotBlank() }?.let { ArabicNormalizer.normalizePhone(it) }

        val updates = hashMapOf<String, Any?>(
            "fullName" to edit.fullName.trim(),
            "nameSearch" to normalizedName,
            "gender" to edit.gender.name,
            "ageYears" to edit.ageYears,
            "ageMonths" to edit.ageMonths,
            "ageAsOf" to newAgeAsOf,
            "phone" to normalizedPhone,
            "phoneOwner" to edit.phoneOwner.name,
            "phone2" to normalizedPhone2,
            "address" to edit.address.trim(),
            "source" to edit.source?.trim()?.takeIf { it.isNotBlank() },
            "assignedDoctorId" to edit.assignedDoctorId,
            "notes" to edit.notes?.trim()?.takeIf { it.isNotBlank() },
            "updatedAt" to now
        )

        try {
            val updateTask = patientDocRef.update(updates)
            updateTask.addOnFailureListener { err ->
                val reason = extractErrorReason(err)
                _syncEvents.tryEmit(PatientSyncEvent.Rejected(edit.fullName.trim(), reason))
            }

            if (existing != null) {
                val updatedLocal = existing.copy(
                    fullName = edit.fullName.trim(),
                    nameSearch = normalizedName,
                    gender = edit.gender,
                    ageYears = edit.ageYears,
                    ageMonths = edit.ageMonths,
                    ageAsOf = newAgeAsOf,
                    phone = normalizedPhone,
                    phoneOwner = edit.phoneOwner,
                    phone2 = normalizedPhone2,
                    address = edit.address.trim(),
                    source = edit.source?.trim()?.takeIf { it.isNotBlank() },
                    assignedDoctorId = edit.assignedDoctorId,
                    notes = edit.notes?.trim()?.takeIf { it.isNotBlank() },
                    updatedAt = now
                )
                _patientsCache.value = _patientsCache.value.map { if (it.id == patientId) updatedLocal else it }
            }
        } catch (e: Exception) {
            val reason = extractErrorReason(e)
            _syncEvents.tryEmit(PatientSyncEvent.Rejected(edit.fullName.trim(), reason))
            throw e
        }
    }

    override fun setArchived(
        clinicId: String,
        patientId: String,
        archived: Boolean
    ) {
        val clinicRef = firestore.collection("clinics_v3").document(clinicId)
        val patientDocRef = clinicRef.collection("patients").document(patientId)

        val existing = _patientsCache.value.firstOrNull { it.id == patientId }
        val now = System.currentTimeMillis()
        val newStatus = if (archived) PatientStatus.ARCHIVED else PatientStatus.ACTIVE

        val updates = mapOf<String, Any>(
            "status" to newStatus.name,
            "updatedAt" to now
        )

        try {
            val updateTask = patientDocRef.update(updates)
            updateTask.addOnFailureListener { err ->
                val name = existing?.fullName ?: ""
                val reason = extractErrorReason(err)
                _syncEvents.tryEmit(PatientSyncEvent.Rejected(name, reason))
            }

            if (existing != null) {
                val updatedLocal = existing.copy(
                    status = newStatus,
                    updatedAt = now
                )
                _patientsCache.value = _patientsCache.value.map { if (it.id == patientId) updatedLocal else it }
            }
        } catch (e: Exception) {
            val name = existing?.fullName ?: ""
            val reason = extractErrorReason(e)
            _syncEvents.tryEmit(PatientSyncEvent.Rejected(name, reason))
            throw e
        }
    }

    override fun observePatient(patientId: String): Flow<Patient?> = flow {
        val cached = _patientsCache.value.firstOrNull { it.id == patientId }
        if (cached != null) {
            emit(cached)
        } else {
            val fetched = activeClinicId?.let { getPatient(it, patientId) }
            emit(fetched)
        }
        _patientsCache.collect { list ->
            val p = list.firstOrNull { it.id == patientId }
            emit(p)
        }
    }

    private fun extractErrorReason(e: Throwable): String {
        var current: Throwable? = e
        while (current != null) {
            if (current is FirebaseFirestoreException) {
                return current.code.name
            }
            current = current.cause
        }
        return e::class.java.simpleName.ifBlank { "Error" }
    }

    private fun buildPatientMap(
        patientId: String,
        clinicId: String,
        patient: Patient,
        normalizedName: String,
        normalizedPhone: String,
        normalizedPhone2: String?,
        fileCode: String?,
        createdByUid: String,
        now: Long
    ): Map<String, Any?> {
        return hashMapOf(
            "id" to patientId,
            "clinicId" to clinicId,
            "fullName" to patient.fullName.trim(),
            "nameSearch" to normalizedName,
            "gender" to patient.gender.name,
            "ageYears" to patient.ageYears,
            "ageMonths" to patient.ageMonths,
            "ageAsOf" to patient.ageAsOf,
            "phone" to normalizedPhone,
            "phoneOwner" to patient.phoneOwner.name,
            "phone2" to normalizedPhone2,
            "address" to patient.address.trim(),
            "source" to patient.source?.trim()?.takeIf { it.isNotBlank() },
            "assignedDoctorId" to patient.assignedDoctorId,
            "familyId" to patient.familyId,
            "familyRole" to patient.familyRole,
            "notes" to patient.notes?.trim()?.takeIf { it.isNotBlank() },
            "fileCode" to fileCode,
            "status" to PatientStatus.ACTIVE.name,
            "balance" to 0.0,
            "walletBalance" to 0.0,
            "lastVisitAt" to null,
            "nextAppointmentAt" to null,
            "activeCasesCount" to 0,
            "createdBy" to createdByUid,
            "createdAt" to now,
            "updatedAt" to now,
            "legacyId" to null,
            "legacyMedical" to null,
            "schemaVersion" to 3
        )
    }

    private fun buildPatientModel(
        patientId: String,
        clinicId: String,
        patient: Patient,
        normalizedName: String,
        normalizedPhone: String,
        normalizedPhone2: String?,
        fileCode: String?,
        createdByUid: String,
        now: Long
    ): Patient {
        return patient.copy(
            id = patientId,
            clinicId = clinicId,
            fullName = patient.fullName.trim(),
            nameSearch = normalizedName,
            phone = normalizedPhone,
            phone2 = normalizedPhone2,
            address = patient.address.trim(),
            source = patient.source?.trim()?.takeIf { it.isNotBlank() },
            notes = patient.notes?.trim()?.takeIf { it.isNotBlank() },
            fileCode = fileCode,
            createdBy = createdByUid,
            createdAt = now,
            updatedAt = now
        )
    }

    override fun checkDuplicate(
        phone: String,
        fullName: String,
        excludePatientId: String?,
        dismissedIds: Set<String>
    ): DuplicateCheckResult {
        if (!_isCacheLoaded.value) {
            return DuplicateCheckResult.Checking
        }

        val cache = _patientsCache.value.filter { p ->
            p.id.isNotBlank() && p.id != excludePatientId && p.id !in dismissedIds
        }

        val normalizedPhone = ArabicNormalizer.normalizePhone(phone)
        val normalizedName = ArabicNormalizer.normalize(fullName)

        val phoneMatches = if (normalizedPhone.length >= 8) {
            cache.filter { p ->
                val pPhone1 = ArabicNormalizer.normalizePhone(p.phone)
                val pPhone2 = p.phone2?.let { ArabicNormalizer.normalizePhone(it) }
                pPhone1 == normalizedPhone || pPhone2 == normalizedPhone
            }
        } else emptyList()

        val nameMatches = if (normalizedName.length >= 4) {
            cache.filter { p ->
                isNameMatch(p, normalizedName)
            }
        } else emptyList()

        val samePatients = phoneMatches.filter { isNameMatch(it, normalizedName) }.take(3)
        if (samePatients.isNotEmpty()) {
            return DuplicateCheckResult.SamePatient(samePatients)
        }

        val familyPatients = phoneMatches.filter { !isNameMatch(it, normalizedName) }.take(3)
        if (familyPatients.isNotEmpty()) {
            return DuplicateCheckResult.FamilyCandidate(familyPatients)
        }

        val similarNamePatients = nameMatches.filter { p ->
            val pPhone1 = ArabicNormalizer.normalizePhone(p.phone)
            val pPhone2 = p.phone2?.let { ArabicNormalizer.normalizePhone(it) }
            pPhone1 != normalizedPhone && pPhone2 != normalizedPhone
        }.take(3)
        if (similarNamePatients.isNotEmpty()) {
            return DuplicateCheckResult.SimilarName(similarNamePatients)
        }

        return DuplicateCheckResult.None
    }

    override suspend fun getPatient(clinicId: String, patientId: String): Patient? = runCatching {
        _patientsCache.value.firstOrNull { it.id == patientId && it.clinicId == clinicId }
            ?: firestore.collection("clinics_v3")
                .document(clinicId)
                .collection("patients")
                .document(patientId)
                .get()
                .await()
                .toPatient()
    }.getOrNull()

    private fun isNameMatch(patient: Patient, normalizedName: String): Boolean {
        if (patient.nameSearch == normalizedName) return true
        if (ArabicNormalizer.normalize(patient.fullName) == normalizedName) return true
        return isVerySimilar(patient.nameSearch, normalizedName)
    }

    private fun isVerySimilar(a: String, b: String): Boolean {
        if (a == b) return true
        val wordsA = a.split(" ").filter { it.isNotBlank() }
        val wordsB = b.split(" ").filter { it.isNotBlank() }
        if (wordsA.size >= 2 && wordsB.size >= 2) {
            return wordsA[0] == wordsB[0] && wordsA[1] == wordsB[1]
        }
        return false
    }

    private fun DocumentSnapshot.toPatient(): Patient? {
        if (!exists()) return null
        return try {
            Patient(
                id = id,
                clinicId = reference.parent.parent?.id ?: "",
                fullName = getString("fullName") ?: "",
                nameSearch = getString("nameSearch") ?: "",
                gender = try {
                    PatientGender.valueOf(getString("gender") ?: PatientGender.MALE.name)
                } catch (e: Exception) {
                    PatientGender.MALE
                },
                ageYears = getLong("ageYears")?.toInt() ?: 0,
                ageMonths = getLong("ageMonths")?.toInt(),
                ageAsOf = getLong("ageAsOf") ?: 0L,
                phone = getString("phone") ?: "",
                phoneOwner = try {
                    PhoneOwner.valueOf(getString("phoneOwner") ?: PhoneOwner.PATIENT.name)
                } catch (e: Exception) {
                    PhoneOwner.PATIENT
                },
                phone2 = getString("phone2"),
                address = getString("address") ?: "",
                source = getString("source"),
                assignedDoctorId = getString("assignedDoctorId"),
                familyId = getString("familyId"),
                familyRole = getString("familyRole"),
                notes = getString("notes"),
                fileCode = getString("fileCode"),
                status = try {
                    PatientStatus.valueOf(getString("status") ?: PatientStatus.ACTIVE.name)
                } catch (e: Exception) {
                    PatientStatus.ACTIVE
                },
                balance = getDouble("balance") ?: 0.0,
                walletBalance = getDouble("walletBalance") ?: 0.0,
                lastVisitAt = getLong("lastVisitAt"),
                nextAppointmentAt = getLong("nextAppointmentAt"),
                activeCasesCount = getLong("activeCasesCount")?.toInt() ?: 0,
                createdBy = getString("createdBy") ?: "",
                createdAt = getLong("createdAt") ?: 0L,
                updatedAt = getLong("updatedAt") ?: 0L,
                legacyId = getString("legacyId"),
                schemaVersion = getLong("schemaVersion")?.toInt() ?: 3
            )
        } catch (e: Exception) {
            null
        }
    }
}
