package com.aoclinic.app.feature.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.NextStep
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.SessionStatus
import com.aoclinic.app.domain.model.StartOutcome
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.Visit
import com.aoclinic.app.domain.repository.ContinueResult
import com.aoclinic.app.domain.repository.ExecutionRepository
import com.aoclinic.app.domain.repository.ExecutionSyncEvent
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

    private var activeClinicId: String = ""
    private var activePatientId: String = ""

    val sessionDraftController = SessionDraftController(
        scope = viewModelScope,
        onSaveDraft = { sessionId, note, complications, workspace ->
            val session = sessions.value.firstOrNull { it.id == sessionId }
            if (session != null && activeClinicId.isNotBlank() && activePatientId.isNotBlank()) {
                executionRepository.saveSessionDraft(
                    activeClinicId,
                    activePatientId,
                    session,
                    note,
                    complications.toList(),
                    workspace
                )
            }
        }
    )

    init {
        viewModelScope.launch {
            sessions.collect { sessionList ->
                sessionDraftController.onSessionSnapshots(sessionList)
            }
        }
    }

    fun initForPatient(clinicId: String, patientId: String) {
        activeClinicId = clinicId
        activePatientId = patientId
        executionRepository.observePatient(clinicId, patientId)
    }

    override fun onCleared() {
        super.onCleared()
        executionRepository.stopObserving()
    }

    fun startProcedureFromPlanItem(
        clinicId: String,
        patientId: String,
        item: PlanItem,
        doctorUid: String,
        role: ClinicRole,
        notation: ToothNotation,
        isArabic: Boolean,
        discountAmount: Double? = null,
        discountReason: String? = null
    ): StartOutcome {
        return executionRepository.startProcedureFromPlanItem(clinicId, patientId, item, doctorUid, role, notation, isArabic, discountAmount, discountReason)
    }

    fun startAdHoc(
        clinicId: String,
        patientId: String,
        drafts: List<PlanItemDraft>,
        activePlanId: String?,
        doctorUid: String,
        role: ClinicRole,
        notation: ToothNotation,
        isArabic: Boolean,
        discountAmount: Double? = null,
        discountReason: String? = null
    ): StartOutcome {
        return executionRepository.startAdHoc(clinicId, patientId, drafts, activePlanId, doctorUid, role, notation, isArabic, discountAmount, discountReason)
    }

    fun continueProcedure(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        doctorUid: String,
        role: ClinicRole
    ): ContinueResult {
        return executionRepository.continueProcedure(clinicId, patientId, procedure, doctorUid, role)
    }

    fun addSession(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        doctorUid: String,
        role: ClinicRole
    ): String? {
        return executionRepository.addSession(clinicId, patientId, procedure, doctorUid, role)
    }

    fun flushSessionDraft(session: Session) {
        sessionDraftController.flush(session)
    }

    fun finishSession(
        clinicId: String,
        patientId: String,
        session: Session,
        byUid: String
    ) {
        sessionDraftController.flush(session)
        executionRepository.finishSession(clinicId, patientId, session, byUid)
    }

    fun editDoneSession(
        clinicId: String,
        patientId: String,
        session: Session,
        note: String?,
        complications: List<String>,
        data: Map<String, Any>,
        byUid: String
    ) {
        executionRepository.editDoneSession(clinicId, patientId, session, note, complications, data, byUid)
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
        lastDraftSession?.let { sessionDraftController.flush(it) }
        executionRepository.completeProcedure(clinicId, patientId, procedure, item, lastDraftSession, byUid)
    }

    fun cancelProcedure(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        reason: String,
        byUid: String,
        role: ClinicRole,
        notation: ToothNotation,
        isArabic: Boolean
    ) {
        executionRepository.cancelProcedure(clinicId, patientId, procedure, reason, byUid, role, notation, isArabic)
    }

    fun closeStaleVisits(
        clinicId: String,
        patientId: String,
        byUid: String,
        role: ClinicRole
    ) {
        executionRepository.closeStaleVisits(clinicId, patientId, byUid, role)
    }

    fun saveComplaint(
        clinicId: String,
        patientId: String,
        text: String?,
        byUid: String,
        role: ClinicRole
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
        val draftSessions = sessions.value.filter { it.visitId == visit.id && it.status == SessionStatus.DRAFT }
        sessionDraftController.flushAll(draftSessions)
        executionRepository.handoverPatient(clinicId, patientId, visit, nextStep, note, byUid)
    }

    fun finishStaleDraftAndContinue(
        clinicId: String,
        patientId: String,
        staleDraftSession: Session,
        procedure: Procedure,
        byUid: String,
        role: ClinicRole
    ): String? {
        sessionDraftController.flush(staleDraftSession)
        return executionRepository.finishStaleDraftAndContinue(clinicId, patientId, staleDraftSession, procedure, byUid, role)
    }
}
