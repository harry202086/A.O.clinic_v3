package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.NextStep
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.StartOutcome
import com.aoclinic.app.domain.model.Visit
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

sealed class ExecutionSyncEvent {
    data class Rejected(val reason: String?) : ExecutionSyncEvent()
}

sealed interface ContinueResult {
    data class Opened(val sessionId: String) : ContinueResult
    data class Created(val sessionId: String) : ContinueResult
    data class NeedsStaleDecision(val staleSession: Session) : ContinueResult
    data class Failed(val reason: String) : ContinueResult
}

interface ExecutionRepository {
    val visits: StateFlow<List<Visit>>
    val procedures: StateFlow<List<Procedure>>
    val sessions: StateFlow<List<Session>>
    val syncEvents: SharedFlow<ExecutionSyncEvent>

    fun observePatient(clinicId: String, patientId: String)
    fun stopObserving()

    fun startVisit(
        clinicId: String,
        patientId: String,
        doctorUid: String,
        chiefComplaint: String? = null
    ): Boolean

    fun startProcedureFromPlanItem(
        clinicId: String,
        patientId: String,
        item: PlanItem,
        doctorUid: String,
        role: ClinicRole,
        discountAmount: Double? = null,
        discountReason: String? = null
    ): StartOutcome

    fun startAdHoc(
        clinicId: String,
        patientId: String,
        drafts: List<PlanItemDraft>,
        doctorUid: String,
        role: ClinicRole,
        discountAmount: Double? = null,
        discountReason: String? = null,
        planTitle: String
    ): StartOutcome

    fun addSession(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        doctorUid: String,
        role: ClinicRole
    ): String?

    fun continueProcedure(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        doctorUid: String,
        role: ClinicRole
    ): ContinueResult

    fun saveSessionDraft(
        clinicId: String,
        patientId: String,
        session: Session,
        note: String?,
        complications: List<String>,
        data: Map<String, Any>
    )

    fun finishSession(
        clinicId: String,
        patientId: String,
        session: Session,
        byUid: String
    )

    fun holdProcedure(
        clinicId: String,
        patientId: String,
        procedureId: String,
        reason: String?,
        byUid: String
    )

    fun resumeProcedure(
        clinicId: String,
        patientId: String,
        procedureId: String,
        byUid: String
    )

    fun completeProcedure(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        item: PlanItem?,
        lastDraftSession: Session?,
        byUid: String
    )

    fun cancelProcedure(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        reason: String,
        byUid: String
    )

    fun closeVisit(
        clinicId: String,
        patientId: String,
        visit: Visit,
        nextStep: NextStep,
        note: String?,
        byUid: String
    )

    fun updateChiefComplaint(
        clinicId: String,
        patientId: String,
        visitId: String,
        chiefComplaint: String?,
        byUid: String
    )

    fun closeStaleVisits(
        clinicId: String,
        patientId: String,
        byUid: String,
        role: ClinicRole
    )

    fun saveComplaint(
        clinicId: String,
        patientId: String,
        text: String?,
        byUid: String,
        role: ClinicRole
    )

    fun handoverPatient(
        clinicId: String,
        patientId: String,
        visit: Visit,
        nextStep: NextStep,
        note: String?,
        byUid: String
    )

    fun finishStaleDraftAndContinue(
        clinicId: String,
        patientId: String,
        staleDraftSession: Session,
        procedure: Procedure,
        byUid: String,
        role: ClinicRole
    ): String?
}
