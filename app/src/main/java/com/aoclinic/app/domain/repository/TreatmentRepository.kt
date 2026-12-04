package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.Treatment
import com.aoclinic.app.domain.model.TreatmentNote
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

sealed class TreatmentSyncEvent {
    data class Rejected(val reason: String?) : TreatmentSyncEvent()
}

interface TreatmentRepository {
    val treatments: StateFlow<List<Treatment>>
    val notes: StateFlow<List<TreatmentNote>>
    val syncEvents: SharedFlow<TreatmentSyncEvent>

    fun observePatient(clinicId: String, patientId: String)
    fun stopObserving()

    fun add(clinicId: String, treatment: Treatment)
    fun start(clinicId: String, treatment: Treatment, byUid: String)
    fun finish(clinicId: String, treatment: Treatment, byUid: String)
    fun cancel(clinicId: String, treatment: Treatment, reason: String, byUid: String)
    fun changePrice(clinicId: String, treatment: Treatment, newFinal: Long, reason: String, byUid: String)
    fun addNote(clinicId: String, note: TreatmentNote)
}
