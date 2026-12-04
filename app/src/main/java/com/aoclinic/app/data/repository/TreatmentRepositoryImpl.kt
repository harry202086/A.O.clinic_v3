package com.aoclinic.app.data.repository

import com.aoclinic.app.domain.model.MoneyTx
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.NoteType
import com.aoclinic.app.domain.model.OverrideCheck
import com.aoclinic.app.domain.model.TransactionMapper
import com.aoclinic.app.domain.model.TreatmentMoney
import com.google.firebase.firestore.FieldValue
import com.aoclinic.app.domain.model.TreatmentRules
import com.aoclinic.app.domain.model.TreatmentStatus
import com.google.firebase.firestore.WriteBatch
import com.aoclinic.app.domain.model.Treatment
import com.aoclinic.app.domain.model.TreatmentMapper
import com.aoclinic.app.domain.model.TreatmentNote
import com.aoclinic.app.domain.repository.TreatmentRepository
import com.aoclinic.app.domain.repository.TreatmentSyncEvent
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class TreatmentRepositoryImpl(
    private val firestore: FirebaseFirestore
) : TreatmentRepository {

    private val _treatments = MutableStateFlow<List<Treatment>>(emptyList())
    override val treatments: StateFlow<List<Treatment>> = _treatments.asStateFlow()

    private val _notes = MutableStateFlow<List<TreatmentNote>>(emptyList())
    override val notes: StateFlow<List<TreatmentNote>> = _notes.asStateFlow()

    private val _syncEvents = MutableSharedFlow<TreatmentSyncEvent>(extraBufferCapacity = 64)
    override val syncEvents: SharedFlow<TreatmentSyncEvent> = _syncEvents.asSharedFlow()

    private var treatmentsListener: ListenerRegistration? = null
    private var notesListener: ListenerRegistration? = null
    private var currentClinicId: String? = null
    private var currentPatientId: String? = null

    override fun observePatient(clinicId: String, patientId: String) {
        if (currentClinicId == clinicId && currentPatientId == patientId && treatmentsListener != null) {
            return
        }
        stopObserving()
        currentClinicId = clinicId
        currentPatientId = patientId

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        treatmentsListener = patientRef.collection("treatments").addSnapshotListener { snapshot, error ->
            if (error != null) {
                _syncEvents.tryEmit(TreatmentSyncEvent.Rejected(error.code.name))
                return@addSnapshotListener
            }
            if (snapshot != null) {
                _treatments.value = snapshot.documents
                    .mapNotNull { doc -> doc.data?.let { TreatmentMapper.fromMap(doc.id, it) } }
                    .sortedBy { it.createdAt }
            }
        }

        notesListener = patientRef.collection("treatment_notes").addSnapshotListener { snapshot, error ->
            if (error != null) {
                _syncEvents.tryEmit(TreatmentSyncEvent.Rejected(error.code.name))
                return@addSnapshotListener
            }
            if (snapshot != null) {
                _notes.value = snapshot.documents
                    .mapNotNull { doc -> doc.data?.let { noteFromMap(doc.id, it) } }
                    .sortedByDescending { it.createdAt }
            }
        }
    }

    override fun stopObserving() {
        treatmentsListener?.remove()
        treatmentsListener = null
        notesListener?.remove()
        notesListener = null
        currentClinicId = null
        currentPatientId = null
        _treatments.value = emptyList()
        _notes.value = emptyList()
    }

    private fun noteFromMap(docId: String, m: Map<String, Any?>): TreatmentNote? {
        val type = (m["type"] as? String)?.let {
            try { NoteType.valueOf(it) } catch (_: Exception) { null }
        } ?: return null
        return TreatmentNote(
            id = (m["id"] as? String) ?: docId,
            patientId = m["patientId"] as? String ?: return null,
            treatmentId = m["treatmentId"] as? String,
            type = type,
            text = m["text"] as? String ?: return null,
            createdAt = (m["createdAt"] as? Number)?.toLong() ?: 0L,
            createdBy = m["createdBy"] as? String ?: return null
        )
    }

    private fun patientRef(clinicId: String, patientId: String) = firestore
        .collection("clinics_v3")
        .document(clinicId)
        .collection("patients")
        .document(patientId)

    private fun labelMap(t: Treatment, status: TreatmentStatus, now: Long): Map<String, Any> = mapOf(
        "id" to t.id,
        "patientId" to t.patientId,
        "familyId" to t.familyId,
        "teeth" to t.teeth.map { it.toLong() },
        "scope" to t.scope.name,
        "status" to status.name,
        "updatedAt" to now
    )

    private fun commit(batch: WriteBatch) {
        batch.commit().addOnFailureListener { error ->
            _syncEvents.tryEmit(TreatmentSyncEvent.Rejected(error.message))
        }
    }

    override fun add(clinicId: String, treatment: Treatment) {
        require(treatment.status == TreatmentStatus.PLANNED) { "New treatment must be PLANNED" }
        val now = System.currentTimeMillis()
        val patient = patientRef(clinicId, treatment.patientId)
        val batch = firestore.batch()
        batch.set(patient.collection("treatments").document(treatment.id), TreatmentMapper.toMap(treatment))
        batch.set(patient.collection("treatment_labels").document(treatment.id), labelMap(treatment, TreatmentStatus.PLANNED, now))
        commit(batch)
    }

    private fun postTx(batch: WriteBatch, clinicId: String, patientId: String, tx: MoneyTx, now: Long) {
        val clinic = firestore.collection("clinics_v3").document(clinicId)
        batch.set(clinic.collection("transactions").document(tx.id), TransactionMapper.toMap(tx))
        batch.update(
            patientRef(clinicId, patientId),
            mapOf("balance" to FieldValue.increment(tx.balanceEffect), "lastTxId" to tx.id, "updatedAt" to now)
        )
    }

    override fun start(clinicId: String, treatment: Treatment, byUid: String) {
        require(TreatmentRules.canStart(treatment.status))
        val list = requireNotNull(treatment.listAmount)
        val final = requireNotNull(treatment.finalAmount)
        val now = System.currentTimeMillis()
        val tx = TreatmentMoney.charge(treatment.patientId, treatment.id, list, final, byUid, now)
        val patient = patientRef(clinicId, treatment.patientId)
        val batch = firestore.batch()
        postTx(batch, clinicId, treatment.patientId, tx, now)
        batch.update(
            patient.collection("treatments").document(treatment.id),
            mapOf("status" to TreatmentStatus.IN_PROGRESS.name, "startedAt" to now, "startedBy" to byUid, "updatedAt" to now)
        )
        batch.set(patient.collection("treatment_labels").document(treatment.id), labelMap(treatment, TreatmentStatus.IN_PROGRESS, now))
        commit(batch)
    }

    override fun finish(clinicId: String, treatment: Treatment, byUid: String) {
        require(TreatmentRules.canFinish(treatment.status)) { "Treatment is not in progress" }
        val now = System.currentTimeMillis()
        val patient = patientRef(clinicId, treatment.patientId)
        val batch = firestore.batch()
        batch.update(
            patient.collection("treatments").document(treatment.id),
            mapOf("status" to TreatmentStatus.DONE.name, "doneAt" to now, "doneBy" to byUid, "updatedAt" to now)
        )
        batch.set(patient.collection("treatment_labels").document(treatment.id), labelMap(treatment, TreatmentStatus.DONE, now))
        commit(batch)
    }

    override fun cancel(clinicId: String, treatment: Treatment, reason: String, byUid: String) {
        require(TreatmentRules.canCancel(treatment.status))
        val why = reason.trim()
        require(why.isNotEmpty())
        val now = System.currentTimeMillis()
        val patient = patientRef(clinicId, treatment.patientId)
        val batch = firestore.batch()
        if (treatment.status == TreatmentStatus.IN_PROGRESS) {
            val final = requireNotNull(treatment.finalAmount)
            postTx(batch, clinicId, treatment.patientId, TreatmentMoney.reversal(treatment.patientId, treatment.id, final, why, byUid, now), now)
        }
        batch.update(
            patient.collection("treatments").document(treatment.id),
            mapOf("status" to TreatmentStatus.CANCELLED.name, "cancelledAt" to now, "cancelledBy" to byUid, "cancelReason" to why, "updatedAt" to now)
        )
        batch.set(patient.collection("treatment_labels").document(treatment.id), labelMap(treatment, TreatmentStatus.CANCELLED, now))
        commit(batch)
    }

    override fun changePrice(clinicId: String, treatment: Treatment, newFinal: Long, reason: String, byUid: String) {
        require(TreatmentRules.canOverride(ClinicRole.OWNER, treatment.status))
        val oldFinal = requireNotNull(treatment.finalAmount)
        require(newFinal != oldFinal)
        require(TreatmentRules.checkOverride(treatment.listAmount, newFinal, reason) == OverrideCheck.OK)
        val why = reason.trim()
        val now = System.currentTimeMillis()
        val update = mutableMapOf<String, Any>(
            "finalAmount" to newFinal,
            "overrideReason" to why,
            "overriddenBy" to byUid,
            "overriddenAt" to now,
            "updatedAt" to now
        )
        val batch = firestore.batch()
        if (treatment.status == TreatmentStatus.IN_PROGRESS) {
            val tx = TreatmentMoney.adjustment(treatment.patientId, treatment.id, TreatmentRules.adjustmentDelta(oldFinal, newFinal), why, byUid, now)
            postTx(batch, clinicId, treatment.patientId, tx, now)
            update["lastAdjTxId"] = tx.id
        }
        batch.update(patientRef(clinicId, treatment.patientId).collection("treatments").document(treatment.id), update)
        commit(batch)
    }

    override fun addNote(clinicId: String, note: TreatmentNote) {
        require(note.text.isNotBlank()) { "Note text required" }
        val map = mutableMapOf<String, Any>(
            "id" to note.id,
            "patientId" to note.patientId,
            "type" to note.type.name,
            "text" to note.text.trim(),
            "createdAt" to note.createdAt,
            "createdBy" to note.createdBy,
            "schemaVersion" to 1L
        )
        note.treatmentId?.let { map["treatmentId"] = it }
        val ref = patientRef(clinicId, note.patientId).collection("treatment_notes").document(note.id)
        commit(firestore.batch().also { it.set(ref, map) })
    }
}
