package com.aoclinic.app.feature.patients

import com.aoclinic.app.R
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.StartOutcome

internal fun formatSyncRejectMessage(context: android.content.Context, reason: String?): String {
    if (reason == "ledger_charge_not_found") {
        return context.getString(R.string.ledger_charge_not_found)
    }
    return if (com.aoclinic.app.BuildConfig.DEBUG && !reason.isNullOrBlank()) {
        context.getString(R.string.sync_issue_generic) + " ($reason)"
    } else {
        context.getString(R.string.sync_issue_generic)
    }
}

fun continueOrDecide(
    procedure: Procedure,
    executionViewModel: ExecutionViewModel,
    member: ClinicMember,
    patient: Patient,
    effectiveRole: ClinicRole,
    context: android.content.Context,
    onOpenProcedure: (Procedure) -> Unit,
    onShowStaleDialog: (Session, Procedure) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    val result = executionViewModel.continueProcedure(member.clinicId, patient.id, procedure, member.uid, effectiveRole)
    when (result) {
        is com.aoclinic.app.domain.repository.ContinueResult.Opened, is com.aoclinic.app.domain.repository.ContinueResult.Created -> {
            onOpenProcedure(procedure)
        }
        is com.aoclinic.app.domain.repository.ContinueResult.NeedsStaleDecision -> {
            onShowStaleDialog(result.staleSession, procedure)
        }
        is com.aoclinic.app.domain.repository.ContinueResult.Failed -> {
            onShowSnackbar(context.getString(R.string.sync_issue_generic))
        }
    }
}

fun handleStartOutcome(
    outcome: StartOutcome,
    context: android.content.Context,
    onShowSnackbar: (String) -> Unit,
    onStarted: (List<String>) -> Unit,
    onAlreadyOpen: (String?) -> Unit
) {
    when (outcome) {
        is StartOutcome.Started -> {
            onStarted(outcome.procedureIds)
        }
        is StartOutcome.AlreadyOpen -> {
            onAlreadyOpen(outcome.existingProcedureId)
        }
        is StartOutcome.NeedsPrice -> {
            onShowSnackbar(context.getString(R.string.start_needs_price))
        }
        is StartOutcome.InvalidItem -> {
            onShowSnackbar(context.getString(R.string.start_invalid_item))
        }
        is StartOutcome.Unauthorized -> {}
        is StartOutcome.Failed -> {
            onShowSnackbar(
                when (outcome.reason) {
                    "discount_limit" -> context.getString(R.string.discount_doctor_limit, 10)
                    "price_not_whole" -> context.getString(R.string.price_not_whole)
                    else -> context.getString(R.string.sync_issue_generic)
                }
            )
        }
    }
}
