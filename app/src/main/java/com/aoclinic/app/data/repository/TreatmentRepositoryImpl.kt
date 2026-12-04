package com.aoclinic.app.data.repository

import com.aoclinic.app.domain.model.NoteType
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

    override fun observePatient(clinicId: String, patientId: String) { TODO("E3k") }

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

    override fun add(clinicId: String, treatment: Treatment) { TODO("E3l") }

    override fun start(clinicId: String, treatment: Treatment, byUid: String) { TODO("E3m") }

    override fun finish(clinicId: String, treatment: Treatment, byUid: String) { TODO("E3n") }

    override fun cancel(clinicId: String, treatment: Treatment, reason: String, byUid: String) { TODO("E3n") }

    override fun changePrice(clinicId: String, treatment: Treatment, newFinal: Long, reason: String, byUid: String) { TODO("E3o") }

    override fun addNote(clinicId: String, note: TreatmentNote) { TODO("E3p") }
}
