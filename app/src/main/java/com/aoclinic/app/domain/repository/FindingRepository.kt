package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.Finding
import com.aoclinic.app.domain.model.NewFinding
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

sealed class FindingSyncEvent {
    data class Rejected(val reason: String?) : FindingSyncEvent()
}

interface FindingRepository {
    val findings: StateFlow<List<Finding>>
    val syncEvents: SharedFlow<FindingSyncEvent>

    fun observePatient(clinicId: String, patientId: String)
    fun stopObserving()
    fun addFindings(clinicId: String, patientId: String, requests: List<NewFinding>, byUid: String, todayVisitId: String? = null): List<Finding>
    fun updateNote(clinicId: String, patientId: String, findingId: String, note: String?, byUid: String)
    fun resolve(clinicId: String, patientId: String, findingId: String, reason: String?, byUid: String)
    fun cancel(clinicId: String, patientId: String, findingId: String, byUid: String)
    fun cancelBatch(clinicId: String, patientId: String, findingIds: List<String>, byUid: String)
    fun setPlanDismissed(clinicId: String, patientId: String, findingId: String, dismissed: Boolean, byUid: String)
    fun applyDiagnosisUpdates(clinicId: String, patientId: String, resolveIds: List<String>, newFindings: List<NewFinding>, byUid: String)
}
