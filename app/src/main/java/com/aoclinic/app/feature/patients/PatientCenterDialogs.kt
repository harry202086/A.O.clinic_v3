package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

@Composable
fun AlreadyOpenDialog(
    existingProcedureId: String?,
    isArabic: Boolean,
    onContinueExisting: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.procedure_already_open_title)) },
        text = { Text(stringResource(R.string.procedure_already_open_body)) },
        confirmButton = {
            TextButton(onClick = onContinueExisting) {
                Text(stringResource(R.string.procedure_continue_existing), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.next_step_close))
            }
        }
    )
}

@Composable
fun StaleSessionDecision(
    staleSession: Session,
    procedure: Procedure,
    isArabic: Boolean,
    onFinishAndContinue: () -> Unit,
    onOpenOld: () -> Unit,
    onDismiss: () -> Unit
) {
    val dateStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(staleSession.sessionDate))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.stale_dialog_title)) },
        text = { Text(stringResource(R.string.stale_dialog_body, dateStr)) },
        confirmButton = {
            TextButton(onClick = onFinishAndContinue) {
                Text(stringResource(R.string.stale_finish_continue), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpenOld) {
                    Text(stringResource(R.string.stale_open_old))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.next_step_close))
                }
            }
        }
    )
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
