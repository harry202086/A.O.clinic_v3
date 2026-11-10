package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.PlanItemStatus
import com.aoclinic.app.domain.model.TreatmentPlan
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

sealed class PlanSyncEvent {
    data class Rejected(val reason: String?) : PlanSyncEvent()
}

interface PlanRepository {
    val plans: StateFlow<List<TreatmentPlan>>
    val items: StateFlow<List<PlanItem>>
    val syncEvents: SharedFlow<PlanSyncEvent>

    fun observePatient(clinicId: String, patientId: String)
    fun stopObserving()
    fun addItems(clinicId: String, patientId: String, drafts: List<PlanItemDraft>, byUid: String, planTitle: String = "Treatment plan")
    fun setStatus(clinicId: String, patientId: String, itemId: String, status: PlanItemStatus, reason: String?, byUid: String)
    fun setManualPrice(clinicId: String, patientId: String, itemId: String, amount: Double, reason: String, byUid: String)
    fun updateNote(clinicId: String, patientId: String, itemId: String, note: String?, byUid: String)
    fun setStatusBatch(clinicId: String, patientId: String, itemIds: List<String>, status: PlanItemStatus, reason: String?, byUid: String)
}
