package com.aoclinic.app.data.repository
import com.aoclinic.app.domain.model.CanalMapper
import com.aoclinic.app.domain.model.TreatmentCanals
import com.aoclinic.app.domain.repository.CanalRepository
import com.aoclinic.app.domain.repository.TreatmentSyncEvent
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
class CanalRepositoryImpl(
    private val firestore: FirebaseFirestore
) : CanalRepository {
    private val _canals = MutableStateFlow<List<TreatmentCanals>>(emptyList())
    override val canals: StateFlow<List<TreatmentCanals>> = _canals.asStateFlow()
    private val _syncEvents = MutableSharedFlow<TreatmentSyncEvent>(extraBufferCapacity = 64)
    override val syncEvents: SharedFlow<TreatmentSyncEvent> = _syncEvents.asSharedFlow()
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
        listener = patientRef(clinicId, patientId).collection("treatment_canals")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _syncEvents.tryEmit(TreatmentSyncEvent.Rejected(error.code.name))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    _canals.value = snapshot.documents
                        .mapNotNull { doc -> doc.data?.let { CanalMapper.fromMap(doc.id, it) } }
                }
            }
    }
    override fun stopObserving() {
        listener?.remove()
        listener = null
        currentClinicId = null
        currentPatientId = null
        _canals.value = emptyList()
    }
    override fun save(clinicId: String, canals: TreatmentCanals, byUid: String) {
        require(canals.treatmentId.isNotBlank() && canals.patientId.isNotBlank()) { "Ids required" }
        val stamped = canals.copy(updatedAt = System.currentTimeMillis(), updatedBy = byUid)
        val ref = patientRef(clinicId, canals.patientId).collection("treatment_canals").document(canals.treatmentId)
        val batch = firestore.batch()
        batch.set(ref, CanalMapper.toMap(stamped))
        batch.commit().addOnFailureListener { error ->
            _syncEvents.tryEmit(TreatmentSyncEvent.Rejected(error.message))
        }
    }
}
