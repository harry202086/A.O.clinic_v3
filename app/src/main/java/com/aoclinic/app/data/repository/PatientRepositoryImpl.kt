package com.aoclinic.app.data.repository

import com.aoclinic.app.core.util.ArabicNormalizer
import com.aoclinic.app.core.util.FileCodeGenerator
import com.aoclinic.app.core.util.NetworkMonitor
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PatientStatus
import com.aoclinic.app.domain.model.PhoneOwner
import com.aoclinic.app.domain.repository.DuplicateCheckResult
import com.aoclinic.app.domain.repository.PatientAddResult
import com.aoclinic.app.domain.repository.PatientRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.io.IOException

class PatientRepositoryImpl(
    private val firestore: FirebaseFirestore,
    private val networkMonitor: NetworkMonitor
) : PatientRepository {

    private val _patientsCache = MutableStateFlow<List<Patient>>(emptyList())
    override val patientsCache: StateFlow<List<Patient>> = _patientsCache.asStateFlow()

    private val _isCacheLoaded = MutableStateFlow(false)
    override val isCacheLoaded: StateFlow<Boolean> = _isCacheLoaded.asStateFlow()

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

    override suspend fun addPatient(
        clinicId: String,
        patient: Patient,
        createdByUid: String
    ): Result<PatientAddResult> = runCatching {
        val clinicRef = firestore.collection("clinics_v3").document(clinicId)
        val counterRef = clinicRef.collection("counters").document("patients")
        val patientsCol = clinicRef.collection("patients")

        val patientId = "PAT_" + patientsCol.document().id
        val patientDocRef = patientsCol.document(patientId)

        val normalizedName = ArabicNormalizer.normalize(patient.fullName)
        val normalizedPhone = ArabicNormalizer.normalizePhone(patient.phone)
        val normalizedPhone2 = patient.phone2?.takeIf { it.isNotBlank() }?.let { ArabicNormalizer.normalizePhone(it) }

        val now = System.currentTimeMillis()

        if (networkMonitor.isOnline.value) {
            try {
                val (savedPatient, pending) = firestore.runTransaction { tx ->
                    val snapshot = tx.get(counterRef)
                    val currentSeq = if (snapshot.exists()) (snapshot.getLong("lastSequence") ?: 0L) else 0L
                    val nextSeq = currentSeq + 1L
                    val generatedCode = FileCodeGenerator.fromNumber(nextSeq)

                    tx.set(
                        counterRef,
                        mapOf(
                            "lastSequence" to nextSeq,
                            "updatedAt" to now
                        )
                    )

                    val patientData = buildPatientMap(
                        patientId = patientId,
                        clinicId = clinicId,
                        patient = patient,
                        normalizedName = normalizedName,
                        normalizedPhone = normalizedPhone,
                        normalizedPhone2 = normalizedPhone2,
                        fileCode = generatedCode,
                        createdByUid = createdByUid,
                        now = now
                    )
                    tx.set(patientDocRef, patientData)

                    val createdPatient = buildPatientModel(
                        patientId = patientId,
                        clinicId = clinicId,
                        patient = patient,
                        normalizedName = normalizedName,
                        normalizedPhone = normalizedPhone,
                        normalizedPhone2 = normalizedPhone2,
                        fileCode = generatedCode,
                        createdByUid = createdByUid,
                        now = now
                    )
                    createdPatient to false
                }.await()

                PatientAddResult(savedPatient, codePending = pending)
            } catch (e: Exception) {
                if (isNetworkOrUnavailableError(e)) {
                    saveOfflinePatient(
                        patientDocRef = patientDocRef,
                        patientId = patientId,
                        clinicId = clinicId,
                        patient = patient,
                        normalizedName = normalizedName,
                        normalizedPhone = normalizedPhone,
                        normalizedPhone2 = normalizedPhone2,
                        createdByUid = createdByUid,
                        now = now
                    )
                } else if (isPermissionDeniedError(e)) {
                    throw com.aoclinic.app.domain.repository.PatientPermissionDeniedException()
                } else {
                    throw e
                }
            }
        } else {
            saveOfflinePatient(
                patientDocRef = patientDocRef,
                patientId = patientId,
                clinicId = clinicId,
                patient = patient,
                normalizedName = normalizedName,
                normalizedPhone = normalizedPhone,
                normalizedPhone2 = normalizedPhone2,
                createdByUid = createdByUid,
                now = now
            )
        }
    }

    private suspend fun saveOfflinePatient(
        patientDocRef: com.google.firebase.firestore.DocumentReference,
        patientId: String,
        clinicId: String,
        patient: Patient,
        normalizedName: String,
        normalizedPhone: String,
        normalizedPhone2: String?,
        createdByUid: String,
        now: Long
    ): PatientAddResult {
        val patientData = buildPatientMap(
            patientId = patientId,
            clinicId = clinicId,
            patient = patient,
            normalizedName = normalizedName,
            normalizedPhone = normalizedPhone,
            normalizedPhone2 = normalizedPhone2,
            fileCode = null,
            createdByUid = createdByUid,
            now = now
        )
        patientDocRef.set(patientData).await()

        val createdPatient = buildPatientModel(
            patientId = patientId,
            clinicId = clinicId,
            patient = patient,
            normalizedName = normalizedName,
            normalizedPhone = normalizedPhone,
            normalizedPhone2 = normalizedPhone2,
            fileCode = null,
            createdByUid = createdByUid,
            now = now
        )
        return PatientAddResult(createdPatient, codePending = true)
    }

    private fun isNetworkOrUnavailableError(e: Throwable): Boolean {
        var current: Throwable? = e
        while (current != null) {
            if (current is FirebaseNetworkException || current is IOException) {
                return true
            }
            if (current is FirebaseFirestoreException) {
                if (current.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    return true
                }
            }
            current = current.cause
        }
        return false
    }

    private fun isPermissionDeniedError(e: Throwable): Boolean {
        var current: Throwable? = e
        while (current != null) {
            if (current is FirebaseFirestoreException &&
                current.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            ) {
                return true
            }
            current = current.cause
        }
        return false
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
        fullName: String
    ): DuplicateCheckResult {
        if (!_isCacheLoaded.value) {
            return DuplicateCheckResult.Checking
        }

        val cache = _patientsCache.value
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
