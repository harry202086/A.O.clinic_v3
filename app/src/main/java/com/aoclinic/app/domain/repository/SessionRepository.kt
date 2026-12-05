package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.TreatmentSession
import kotlinx.coroutines.flow.StateFlow

interface SessionRepository {
    val sessions: StateFlow<List<TreatmentSession>>
    fun observePatient(clinicId: String, patientId: String)
    fun stopObserving()
    fun add(clinicId: String, session: TreatmentSession)
    fun update(clinicId: String, session: TreatmentSession)
    fun delete(clinicId: String, patientId: String, sessionId: String)
}
