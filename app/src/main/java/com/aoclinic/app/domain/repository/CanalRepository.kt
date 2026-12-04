package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.TreatmentCanals
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface CanalRepository {
    val canals: StateFlow<List<TreatmentCanals>>
    val syncEvents: SharedFlow<TreatmentSyncEvent>

    fun observePatient(clinicId: String, patientId: String)
    fun stopObserving()

    fun save(clinicId: String, canals: TreatmentCanals, byUid: String)
}
