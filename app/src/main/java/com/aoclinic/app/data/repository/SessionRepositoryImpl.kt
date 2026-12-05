package com.aoclinic.app.data.repository

import com.aoclinic.app.domain.model.SessionMapper
import com.aoclinic.app.domain.model.TreatmentSession
import com.aoclinic.app.domain.repository.SessionRepository
import com.aoclinic.app.domain.repository.TreatmentSyncEvent
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionRepositoryImpl(
    private val firestore: FirebaseFirestore
) : SessionRepository {

    private val _sessions = MutableStateFlow<List<TreatmentSession>>(emptyList())
    override val sessions: StateFlow<List<TreatmentSession>> = _sessions.asStateFlow()

    private val _syncEvents = MutableSharedFlow<TreatmentSyncEvent>(extraBufferCapacity = 64)
    val syncEvents: SharedFlow<TreatmentSyncEvent> = _syncEvents.asSharedFlow()

    private var listener: ListenerRegistration? = null
    private var currentClinicId: String? = null
    private var currentPatientId: String? = null

    private fun patientRef(clinicId: String, patientId: String) =
        firestore.collection("clinics_v3").document(clinicId).collection("patients").document(patientId)

    override fun observePatient(clinicId: String, patientId: String) {
        if (currentClinicId == clinicId && currentPatientId == patientId && listener != null) {
            return
        }
        stopObserving()
        currentClinicId = clinicId
        currentPatientId = patientId

        listener = patientRef(clinicId, patientId).collection("treatment_sessions")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _syncEvents.tryEmit(TreatmentSyncEvent.Rejected(error.code.name))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    _sessions.value = snapshot.documents
                        .mapNotNull { doc -> doc.data?.let { SessionMapper.fromMap(doc.id, it) } }
                        .sortedByDescending { it.sessionNo }
                }
            }
    }

    override fun stopObserving() {
        listener?.remove()
        listener = null
        currentClinicId = null
        currentPatientId = null
        _sessions.value = emptyList()
    }

    override fun add(clinicId: String, session: TreatmentSession) {
        require(session.id.isNotBlank() && session.patientId.isNotBlank()) { "Ids required" }
        val ref = patientRef(clinicId, session.patientId).collection("treatment_sessions").document(session.id)
        ref.set(SessionMapper.toMap(session))
            .addOnFailureListener { error ->
                _syncEvents.tryEmit(TreatmentSyncEvent.Rejected(error.message))
            }
    }

    override fun update(clinicId: String, session: TreatmentSession) {
        require(session.id.isNotBlank() && session.patientId.isNotBlank()) { "Ids required" }
        val ref = patientRef(clinicId, session.patientId).collection("treatment_sessions").document(session.id)
        ref.set(SessionMapper.toMap(session))
            .addOnFailureListener { error ->
                _syncEvents.tryEmit(TreatmentSyncEvent.Rejected(error.message))
            }
    }

    override fun delete(clinicId: String, patientId: String, sessionId: String) {
        require(sessionId.isNotBlank() && patientId.isNotBlank()) { "Ids required" }
        val ref = patientRef(clinicId, patientId).collection("treatment_sessions").document(sessionId)
        ref.delete()
            .addOnFailureListener { error ->
                _syncEvents.tryEmit(TreatmentSyncEvent.Rejected(error.message))
            }
    }
}
