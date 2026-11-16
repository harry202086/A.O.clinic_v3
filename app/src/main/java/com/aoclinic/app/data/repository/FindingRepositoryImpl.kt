package com.aoclinic.app.data.repository

import com.aoclinic.app.BuildConfig
import com.aoclinic.app.domain.model.Finding
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.FindingStatus
import com.aoclinic.app.domain.model.NewFinding
import com.aoclinic.app.domain.repository.FindingRepository
import com.aoclinic.app.domain.repository.FindingSyncEvent
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class FindingRepositoryImpl(
    private val firestore: FirebaseFirestore
) : FindingRepository {

    private val _findings = MutableStateFlow<List<Finding>>(emptyList())
    override val findings: StateFlow<List<Finding>> = _findings.asStateFlow()

    private val _syncEvents = MutableSharedFlow<FindingSyncEvent>(extraBufferCapacity = 64)
    override val syncEvents: SharedFlow<FindingSyncEvent> = _syncEvents.asSharedFlow()

    private var listenerRegistration: ListenerRegistration? = null
    private var currentClinicId: String? = null
    private var currentPatientId: String? = null

    override fun observePatient(clinicId: String, patientId: String) {
        if (currentClinicId == clinicId && currentPatientId == patientId && listenerRegistration != null) {
            return
        }
        stopObserving()

        currentClinicId = clinicId
        currentPatientId = patientId

        val collectionRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("findings")

        listenerRegistration = collectionRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(FindingSyncEvent.Rejected(error.code.name))
                }
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        val id = doc.getString("id") ?: doc.id
                        val pId = doc.getString("patientId") ?: patientId
                        val scopeStr = doc.getString("scope") ?: "TOOTH"
                        val scope = try { FindingScope.valueOf(scopeStr) } catch (_: Exception) { FindingScope.TOOTH }

                        @Suppress("UNCHECKED_CAST")
                        val teethRaw = (doc.get("teeth") as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
                        val quadrant = (doc.get("quadrant") as? Number)?.toInt()
                        val arch = doc.getString("arch")
                        val type = doc.getString("type") ?: return@mapNotNull null

                        @Suppress("UNCHECKED_CAST")
                        val surfacesRaw = (doc.get("surfaces") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                        val severity = doc.getString("severity")
                        val note = doc.getString("note")
                        val statusStr = doc.getString("status") ?: "ACTIVE"
                        val status = try { FindingStatus.valueOf(statusStr) } catch (_: Exception) { FindingStatus.ACTIVE }
                        val examDate = (doc.get("examDate") as? Number)?.toLong() ?: System.currentTimeMillis()
                        val recordedAt = (doc.get("recordedAt") as? Number)?.toLong() ?: System.currentTimeMillis()
                        val recordedBy = doc.getString("recordedBy") ?: ""
                        val updatedAt = (doc.get("updatedAt") as? Number)?.toLong()
                        val resolvedAt = (doc.get("resolvedAt") as? Number)?.toLong()
                        val resolvedBy = doc.getString("resolvedBy")
                        val resolveReason = doc.getString("resolveReason")
                        val planDismissed = doc.getBoolean("planDismissed") ?: false

                        Finding(
                            id = id,
                            patientId = pId,
                            scope = scope,
                            teeth = teethRaw,
                            quadrant = quadrant,
                            arch = arch,
                            typeId = type,
                            surfaces = surfacesRaw,
                            severityId = severity,
                            note = note,
                            status = status,
                            examDate = examDate,
                            recordedAt = recordedAt,
                            recordedBy = recordedBy,
                            updatedAt = updatedAt,
                            resolvedAt = resolvedAt,
                            resolvedBy = resolvedBy,
                            resolveReason = resolveReason,
                            planDismissed = planDismissed
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
                // Order by examDate desc in memory
                _findings.value = list.sortedByDescending { it.examDate }
            }
        }
    }

    override fun stopObserving() {
        listenerRegistration?.remove()
        listenerRegistration = null
        currentClinicId = null
        currentPatientId = null
        _findings.value = emptyList()
    }

    override fun addFindings(
        clinicId: String,
        patientId: String,
        requests: List<NewFinding>,
        byUid: String,
        todayVisitId: String?
    ): List<Finding> {
        if (requests.isEmpty()) return emptyList()

        val collectionRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("findings")

        val batch = firestore.batch()
        val now = System.currentTimeMillis()
        val createdFindings = mutableListOf<Finding>()

        for (request in requests) {
            val docRef = collectionRef.document()
            val docId = docRef.id

            val finding = Finding(
                id = docId,
                patientId = patientId,
                scope = request.scope,
                teeth = request.teeth,
                quadrant = request.quadrant,
                arch = request.arch,
                typeId = request.typeId,
                surfaces = request.surfaces,
                severityId = request.severityId,
                note = request.note?.trim()?.take(500),
                status = FindingStatus.ACTIVE,
                examDate = request.examDate,
                recordedAt = now,
                recordedBy = byUid
            )
            createdFindings.add(finding)

            val dataMap = mutableMapOf<String, Any>()
            dataMap["id"] = docId
            dataMap["patientId"] = patientId
            dataMap["scope"] = request.scope.name
            dataMap["type"] = request.typeId
            dataMap["status"] = "ACTIVE"
            dataMap["examDate"] = request.examDate
            dataMap["recordedAt"] = now
            dataMap["recordedBy"] = byUid
            dataMap["source"] = "MANUAL"
            dataMap["schemaVersion"] = 1

            if (!todayVisitId.isNullOrBlank()) {
                dataMap["visitId"] = todayVisitId
            }

            if (request.scope == FindingScope.TOOTH && request.teeth.isNotEmpty()) {
                dataMap["teeth"] = request.teeth
            }
            if (request.scope == FindingScope.QUADRANT && request.quadrant != null) {
                dataMap["quadrant"] = request.quadrant
            }
            if (request.scope == FindingScope.ARCH && request.arch != null) {
                dataMap["arch"] = request.arch
            }
            if (request.surfaces.isNotEmpty()) {
                dataMap["surfaces"] = request.surfaces
            }
            if (!request.severityId.isNullOrBlank()) {
                dataMap["severity"] = request.severityId
            }
            val trimmedNote = request.note?.trim()?.take(500)
            if (!trimmedNote.isNullOrBlank()) {
                dataMap["note"] = trimmedNote
            }

            batch.set(docRef, dataMap)
        }

        batch.commit().addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(FindingSyncEvent.Rejected(error.message))
            }
        }
        return createdFindings
    }

    override fun updateNote(
        clinicId: String,
        patientId: String,
        findingId: String,
        note: String?,
        byUid: String
    ) {
        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("findings")
            .document(findingId)

        val now = System.currentTimeMillis()
        val updateMap = mutableMapOf<String, Any>()
        updateMap["updatedAt"] = now
        updateMap["updatedBy"] = byUid

        val trimmedNote = note?.trim()?.take(500)
        if (trimmedNote.isNullOrBlank()) {
            updateMap["note"] = FieldValue.delete()
        } else {
            updateMap["note"] = trimmedNote
        }

        docRef.update(updateMap).addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(FindingSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun resolve(
        clinicId: String,
        patientId: String,
        findingId: String,
        reason: String?,
        byUid: String
    ) {
        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("findings")
            .document(findingId)

        val now = System.currentTimeMillis()
        val updateMap = mutableMapOf<String, Any>()
        updateMap["status"] = "RESOLVED"
        updateMap["resolvedAt"] = now
        updateMap["resolvedBy"] = byUid
        updateMap["updatedAt"] = now
        updateMap["updatedBy"] = byUid

        val trimmedReason = reason?.trim()?.take(500)
        if (!trimmedReason.isNullOrBlank()) {
            updateMap["resolveReason"] = trimmedReason
        }

        docRef.update(updateMap).addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(FindingSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun cancel(
        clinicId: String,
        patientId: String,
        findingId: String,
        byUid: String
    ) {
        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("findings")
            .document(findingId)

        val now = System.currentTimeMillis()
        val updateMap = mutableMapOf<String, Any>()
        updateMap["status"] = "CANCELLED"
        updateMap["resolvedAt"] = now
        updateMap["resolvedBy"] = byUid
        updateMap["updatedAt"] = now
        updateMap["updatedBy"] = byUid

        docRef.update(updateMap).addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(FindingSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun cancelBatch(
        clinicId: String,
        patientId: String,
        findingIds: List<String>,
        byUid: String
    ) {
        if (findingIds.isEmpty()) return

        val collectionRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("findings")

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        for (id in findingIds) {
            val docRef = collectionRef.document(id)
            val updateMap = mutableMapOf<String, Any>()
            updateMap["status"] = "CANCELLED"
            updateMap["resolvedAt"] = now
            updateMap["resolvedBy"] = byUid
            updateMap["updatedAt"] = now
            updateMap["updatedBy"] = byUid
            batch.update(docRef, updateMap)
        }

        batch.commit().addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(FindingSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun setPlanDismissed(
        clinicId: String,
        patientId: String,
        findingId: String,
        dismissed: Boolean,
        byUid: String
    ) {
        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("findings")
            .document(findingId)

        val now = System.currentTimeMillis()
        val updateMap = mapOf(
            "planDismissed" to dismissed,
            "updatedAt" to now,
            "updatedBy" to byUid
        )

        docRef.update(updateMap).addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(FindingSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun applyDiagnosisUpdates(
        clinicId: String,
        patientId: String,
        resolveIds: List<String>,
        newFindings: List<NewFinding>,
        byUid: String
    ) {
        if (resolveIds.isEmpty() && newFindings.isEmpty()) return

        val collectionRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("findings")

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        for (id in resolveIds) {
            val docRef = collectionRef.document(id)
            val updateMap = mutableMapOf<String, Any>()
            updateMap["status"] = "RESOLVED"
            updateMap["resolvedAt"] = now
            updateMap["resolvedBy"] = byUid
            updateMap["resolveReason"] = "Treated"
            updateMap["updatedAt"] = now
            updateMap["updatedBy"] = byUid
            batch.update(docRef, updateMap)
        }

        for (request in newFindings) {
            val docRef = collectionRef.document()
            val docId = docRef.id

            val dataMap = mutableMapOf<String, Any>()
            dataMap["id"] = docId
            dataMap["patientId"] = patientId
            dataMap["scope"] = request.scope.name
            dataMap["type"] = request.typeId
            dataMap["status"] = "ACTIVE"
            dataMap["examDate"] = request.examDate
            dataMap["recordedAt"] = now
            dataMap["recordedBy"] = byUid
            dataMap["source"] = "FROM_PROCEDURE"
            dataMap["schemaVersion"] = 1

            if (request.scope == FindingScope.TOOTH && request.teeth.isNotEmpty()) {
                dataMap["teeth"] = request.teeth
            }
            if (request.scope == FindingScope.QUADRANT && request.quadrant != null) {
                dataMap["quadrant"] = request.quadrant
            }
            if (request.scope == FindingScope.ARCH && request.arch != null) {
                dataMap["arch"] = request.arch
            }
            if (request.surfaces.isNotEmpty()) {
                dataMap["surfaces"] = request.surfaces
            }
            if (!request.severityId.isNullOrBlank()) {
                dataMap["severity"] = request.severityId
            }
            val trimmedNote = request.note?.trim()?.take(500)
            if (!trimmedNote.isNullOrBlank()) {
                dataMap["note"] = trimmedNote
            }

            batch.set(docRef, dataMap)
        }

        batch.commit().addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(FindingSyncEvent.Rejected(error.message))
            }
        }
    }
}
