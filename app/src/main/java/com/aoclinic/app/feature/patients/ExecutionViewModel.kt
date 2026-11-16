package com.aoclinic.app.feature.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.NextStep
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.Visit
import com.aoclinic.app.domain.repository.ExecutionRepository
import com.aoclinic.app.domain.repository.ExecutionSyncEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ExecutionViewModel(
    val executionRepository: ExecutionRepository
) : ViewModel() {

    val visits: StateFlow<List<Visit>> = executionRepository.visits
    val procedures: StateFlow<List<Procedure>> = executionRepository.procedures
    val sessions: StateFlow<List<Session>> = executionRepository.sessions
    val syncEvents: SharedFlow<ExecutionSyncEvent> = executionRepository.syncEvents

    private var autoSaveJob: Job? = null

    fun initForPatient(clinicId: String, patientId: String) {
        executionRepository.observePatient(clinicId, patientId)
    }

    override fun onCleared() {
        super.onCleared()
        executionRepository.stopObserving()
    }

    fun startVisit(
        clinicId: String,
        patientId: String,
        doctorUid: String,
        chiefComplaint: String? = null
    ): Boolean {
        return executionRepository.startVisit(clinicId, patientId, doctorUid, chiefComplaint)
    }

    fun startProcedureFromPlanItem(
        clinicId: String,
        patientId: String,
        item: PlanItem,
        doctorUid: String,
        discountAmount: Double? = null,
        discountReason: String? = null
    ): String? {
        return executionRepository.startProcedureFromPlanItem(clinicId, patientId, item, doctorUid, discountAmount, discountReason)
    }

    fun startAdHoc(
        clinicId: String,
        patientId: String,
        drafts: List<PlanItemDraft>,
        doctorUid: String,
        discountAmount: Double? = null,
        discountReason: String? = null
    ): List<String> {
        return executionRepository.startAdHoc(clinicId, patientId, drafts, doctorUid, discountAmount, discountReason)
    }

    fun continueProcedure(clinicId: String, patientId: String, procedure: Procedure, doctorUid: String): String? =
        executionRepository.continueProcedure(clinicId, patientId, procedure, doctorUid)

    fun addSession(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        doctorUid: String
    ): String? {
        return executionRepository.addSession(clinicId, patientId, procedure, doctorUid)
    }

    fun onSessionDraftChangedDebounced(
        clinicId: String,
        patientId: String,
        session: Session,
        note: String?,
        complications: List<String>,
        data: Map<String, Any>
    ) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(800)
            executionRepository.saveSessionDraft(clinicId, patientId, session, note, complications, data)
        }
    }

    fun flushSessionDraft(
        clinicId: String,
        patientId: String,
        session: Session,
        note: String?,
        complications: List<String>,
        data: Map<String, Any>
    ) {
        autoSaveJob?.cancel()
        executionRepository.saveSessionDraft(clinicId, patientId, session, note, complications, data)
    }

    fun finishSession(
        clinicId: String,
        patientId: String,
        session: Session,
        byUid: String
    ) {
        autoSaveJob?.cancel()
        executionRepository.finishSession(clinicId, patientId, session, byUid)
    }

    fun holdProcedure(
        clinicId: String,
        patientId: String,
        procedureId: String,
        reason: String?,
        byUid: String
    ) {
        executionRepository.holdProcedure(clinicId, patientId, procedureId, reason, byUid)
    }

    fun resumeProcedure(
        clinicId: String,
        patientId: String,
        procedureId: String,
        byUid: String
    ) {
        executionRepository.resumeProcedure(clinicId, patientId, procedureId, byUid)
    }

    fun completeProcedure(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        item: PlanItem?,
        lastDraftSession: Session?,
        byUid: String
    ) {
        autoSaveJob?.cancel()
        executionRepository.completeProcedure(clinicId, patientId, procedure, item, lastDraftSession, byUid)
    }

    fun cancelProcedure(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        reason: String,
        byUid: String
    ) {
        executionRepository.cancelProcedure(clinicId, patientId, procedure, reason, byUid)
    }

    fun closeVisit(
        clinicId: String,
        patientId: String,
        visit: Visit,
        nextStep: NextStep,
        note: String?,
        byUid: String
    ) {
        executionRepository.closeVisit(clinicId, patientId, visit, nextStep, note, byUid)
    }

    fun updateChiefComplaint(
        clinicId: String,
        patientId: String,
        visitId: String,
        chiefComplaint: String?,
        byUid: String
    ) {
        executionRepository.updateChiefComplaint(clinicId, patientId, visitId, chiefComplaint, byUid)
    }

    fun closeStaleVisits(
        clinicId: String,
        patientId: String,
        byUid: String,
        role: com.aoclinic.app.domain.model.ClinicRole
    ) {
        executionRepository.closeStaleVisits(clinicId, patientId, byUid, role)
    }

    fun saveComplaint(
        clinicId: String,
        patientId: String,
        text: String?,
        byUid: String,
        role: com.aoclinic.app.domain.model.ClinicRole
    ) {
        executionRepository.saveComplaint(clinicId, patientId, text, byUid, role)
    }

    fun handoverPatient(
        clinicId: String,
        patientId: String,
        visit: Visit,
        nextStep: NextStep,
        note: String?,
        byUid: String
    ) {
        autoSaveJob?.cancel()
        executionRepository.handoverPatient(clinicId, patientId, visit, nextStep, note, byUid)
    }

    fun finishStaleDraftAndContinue(
        clinicId: String,
        patientId: String,
        staleDraftSession: Session,
        procedure: Procedure,
        byUid: String,
        role: com.aoclinic.app.domain.model.ClinicRole
    ): String? {
        autoSaveJob?.cancel()
        return executionRepository.finishStaleDraftAndContinue(clinicId, patientId, staleDraftSession, procedure, byUid, role)
    }
}
