package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.MoneyFormatter
import com.aoclinic.app.domain.model.NextStep
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureLabelFormatter
import com.aoclinic.app.domain.model.ProcedureStatus
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.SessionStatus
import com.aoclinic.app.domain.model.StartResult
import com.aoclinic.app.domain.model.StartRules
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.Visit
import com.aoclinic.app.domain.model.VisitStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VisitTab(
    visits: List<Visit>,
    procedures: List<Procedure>,
    sessions: List<Session>,
    planItems: List<PlanItem>,
    effectiveRole: ClinicRole,
    notation: ToothNotation,
    isArabic: Boolean,
    onStartVisit: (chiefComplaint: String?) -> Unit,
    onCloseVisit: (visit: Visit, nextStep: NextStep, note: String?) -> Unit,
    onUpdateChiefComplaint: (visitId: String, complaint: String?) -> Unit,
    onStartProcedureFromPlan: (PlanItem) -> Unit,
    onStartAdHocProcedure: () -> Unit,
    onSelectProcedure: (Procedure) -> Unit,
    onContinueProcedure: (Procedure) -> Unit,
    onResumeProcedure: (Procedure) -> Unit,
    onSelectVisit: (Visit) -> Unit,
    modifier: Modifier = Modifier
) {
    val canManage = effectiveRole == ClinicRole.OWNER || effectiveRole == ClinicRole.DOCTOR
    val openVisit = remember(visits) { visits.firstOrNull { it.status == VisitStatus.OPEN } }
    val previousVisits = remember(visits) { visits.filter { it.status == VisitStatus.CLOSED }.take(10) }
    val openProcedures = remember(procedures) { procedures.filter { it.status == ProcedureStatus.IN_PROGRESS || it.status == ProcedureStatus.ON_HOLD } }

    var showStartVisitDialog by remember { mutableStateOf(false) }
    var showCloseVisitDialog by remember { mutableStateOf(false) }
    var showStartProcedureSheet by remember { mutableStateOf(false) }
    var editingComplaint by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Open Procedures Section (Always Visible)
        Text(
            text = stringResource(R.string.visit_open_procedures) + " (${openProcedures.size})",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = AoTheme.colors.ink
        )

        if (openProcedures.isEmpty()) {
            Text(text = "No open procedures.", fontSize = 13.sp, color = AoTheme.colors.muted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                openProcedures.forEach { proc ->
                    val procLabel = ProcedureLabelFormatter.formatProcedure(proc, notation, isArabic)
                    val procSessions = sessions.filter { it.procedureId == proc.id }
                    val startedDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(proc.startedAt))

                    val (statusRes, tone) = when (proc.status) {
                        ProcedureStatus.IN_PROGRESS -> R.string.procedure_status_in_progress to AoPillTone.Warning
                        ProcedureStatus.ON_HOLD -> R.string.procedure_status_on_hold to AoPillTone.Info
                        else -> R.string.procedure_status_in_progress to AoPillTone.Neutral
                    }

                    AoCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectProcedure(proc) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = procLabel, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                                AoPill(text = stringResource(statusRes), tone = tone)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "${procSessions.size} session(s) · Started $startedDateStr", fontSize = 12.sp, color = AoTheme.colors.muted)
                                if (canManage) {
                                    if (proc.status == ProcedureStatus.ON_HOLD) {
                                        AoButton(
                                            text = stringResource(R.string.procedure_resume),
                                            onClick = { onResumeProcedure(proc) },
                                            style = AoButtonStyle.Secondary
                                        )
                                    } else {
                                        AoButton(
                                            text = stringResource(R.string.visit_continue),
                                            onClick = { onContinueProcedure(proc) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (openVisit == null) {
            // No open visit card
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.visit_none),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    AoButton(
                        text = stringResource(R.string.visit_start),
                        onClick = { showStartVisitDialog = true }
                    )
                }
            }

            // Previous visits list
            if (previousVisits.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.visit_previous),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    previousVisits.forEach { visit ->
                        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(visit.startedAt))
                        val visitProcs = procedures.filter { proc ->
                            proc.visitId == visit.id || sessions.any { s -> s.procedureId == proc.id && s.visitId == visit.id }
                        }

                        AoCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectVisit(visit) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.visit_started_title, dateStr),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AoTheme.colors.ink
                                    )
                                    AoPill(text = stringResource(R.string.visit_status_closed), tone = AoPillTone.Neutral)
                                }

                                if (!visit.chiefComplaint.isNullOrBlank()) {
                                    Text(
                                        text = visit.chiefComplaint,
                                        fontSize = 12.sp,
                                        color = AoTheme.colors.muted
                                    )
                                }

                                Text(
                                    text = "${visitProcs.size} procedure(s)",
                                    fontSize = 12.sp,
                                    color = AoTheme.colors.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Open Visit Card
            val startedStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(openVisit.startedAt))
            val visitProcedures = procedures.filter { proc ->
                proc.visitId == openVisit.id || sessions.any { s -> s.procedureId == proc.id && s.visitId == openVisit.id }
            }

            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.visit_started_title, startedStr),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = AoTheme.colors.ink
                            )
                        }
                        AoPill(text = stringResource(R.string.visit_status_open), tone = AoPillTone.Warning)
                    }

                    // Chief Complaint
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val complaintText = if (openVisit.chiefComplaint.isNullOrBlank()) {
                            stringResource(R.string.visit_chief_complaint)
                        } else {
                            openVisit.chiefComplaint
                        }
                        Text(
                            text = complaintText,
                            fontSize = 13.sp,
                            color = if (openVisit.chiefComplaint.isNullOrBlank()) AoTheme.colors.muted else AoTheme.colors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { editingComplaint = true }) {
                            Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = AoTheme.colors.primary)
                        }
                    }

                    // Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canManage) {
                            AoButton(
                                text = stringResource(R.string.visit_start_procedure),
                                onClick = { showStartProcedureSheet = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        AoButton(
                            text = stringResource(R.string.visit_close),
                            onClick = { showCloseVisitDialog = true },
                            style = AoButtonStyle.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Procedures in this visit
            Text(
                text = stringResource(R.string.visit_procedures) + " (${visitProcedures.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            if (visitProcedures.isEmpty()) {
                Text(
                    text = "No procedures in this visit yet.",
                    fontSize = 13.sp,
                    color = AoTheme.colors.muted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visitProcedures.forEach { proc ->
                        val procLabel = ProcedureLabelFormatter.formatProcedure(proc, notation, isArabic)
                        val procSessions = sessions.filter { it.procedureId == proc.id }
                        val lastSession = procSessions.maxByOrNull { it.sessionNo }

                        val (statusRes, tone) = when (proc.status) {
                            ProcedureStatus.IN_PROGRESS -> R.string.procedure_status_in_progress to AoPillTone.Warning
                            ProcedureStatus.ON_HOLD -> R.string.procedure_status_on_hold to AoPillTone.Info
                            ProcedureStatus.COMPLETED -> R.string.procedure_status_completed to AoPillTone.Success
                            ProcedureStatus.CANCELLED -> R.string.procedure_status_cancelled to AoPillTone.Neutral
                        }

                        AoCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectProcedure(proc) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = procLabel,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AoTheme.colors.ink
                                    )
                                    AoPill(text = stringResource(statusRes), tone = tone)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val sessionStatusStr = if (lastSession != null) {
                                        val res = if (lastSession.status == SessionStatus.DONE) R.string.session_status_done else R.string.session_status_draft
                                        " (${stringResource(res)})"
                                    } else ""
                                    Text(
                                        text = "${procSessions.size} session(s)$sessionStatusStr",
                                        fontSize = 12.sp,
                                        color = AoTheme.colors.muted
                                    )
                                    if (effectiveRole != ClinicRole.DOCTOR && proc.priceAmount != null) {
                                        Text(
                                            text = MoneyFormatter.format(proc.priceAmount, isArabic),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AoTheme.colors.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Start Visit Dialog
    if (showStartVisitDialog) {
        var complaintInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showStartVisitDialog = false },
            title = { Text(stringResource(R.string.visit_start)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = stringResource(R.string.visit_chief_complaint), fontSize = 13.sp)
                    OutlinedTextField(
                        value = complaintInput,
                        onValueChange = { if (it.length <= 300) complaintInput = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onStartVisit(complaintInput.takeIf { it.isNotBlank() })
                        showStartVisitDialog = false
                    }
                ) {
                    Text(stringResource(R.string.visit_start), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartVisitDialog = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Edit Chief Complaint Dialog
    if (editingComplaint && openVisit != null) {
        var complaintInput by remember { mutableStateOf(openVisit.chiefComplaint ?: "") }
        AlertDialog(
            onDismissRequest = { editingComplaint = false },
            title = { Text(stringResource(R.string.visit_chief_complaint)) },
            text = {
                OutlinedTextField(
                    value = complaintInput,
                    onValueChange = { if (it.length <= 300) complaintInput = it },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateChiefComplaint(openVisit.id, complaintInput.takeIf { it.isNotBlank() })
                        editingComplaint = false
                    }
                ) {
                    Text(stringResource(R.string.patient_updated), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingComplaint = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Close Visit Dialog
    if (showCloseVisitDialog && openVisit != null) {
        var selectedNextStep by remember { mutableStateOf(NextStep.NONE) }
        var noteInput by remember { mutableStateOf("") }
        val hasInProgressProcs = remember(procedures, openVisit) {
            procedures.any { it.visitId == openVisit.id && (it.status == ProcedureStatus.IN_PROGRESS || it.status == ProcedureStatus.ON_HOLD) }
        }

        AlertDialog(
            onDismissRequest = { showCloseVisitDialog = false },
            title = { Text(stringResource(R.string.visit_close_title)) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    if (hasInProgressProcs) {
                        AoPill(
                            text = stringResource(R.string.visit_in_progress_note),
                            tone = AoPillTone.Warning
                        )
                    }

                    Text(text = stringResource(R.string.visit_next_step), fontSize = 13.sp, fontWeight = FontWeight.Bold)

                    listOf(
                        NextStep.BOOK to stringResource(R.string.next_step_book),
                        NextStep.FOLLOWUP to stringResource(R.string.next_step_followup),
                        NextStep.NOT_NEEDED to stringResource(R.string.next_step_not_needed),
                        NextStep.DECLINED to stringResource(R.string.next_step_declined)
                    ).forEach { (step, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedNextStep = step }
                        ) {
                            RadioButton(selected = selectedNextStep == step, onClick = { selectedNextStep = step })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = label, fontSize = 13.sp)
                        }
                    }

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { if (it.length <= 300) noteInput = it },
                        placeholder = { Text("Note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCloseVisit(openVisit, selectedNextStep, noteInput.takeIf { it.isNotBlank() })
                        showCloseVisitDialog = false
                    }
                ) {
                    Text(stringResource(R.string.visit_close), fontWeight = FontWeight.Bold, color = AoTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseVisitDialog = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Start Procedure Chooser Sheet
    if (showStartProcedureSheet) {
        val startableItems = remember(planItems, procedures) {
            planItems.filter { item ->
                com.aoclinic.app.domain.model.StartGate.check(procedures, emptySet(), com.aoclinic.app.domain.model.ProcedureKey.fromPlanItem(item)) is com.aoclinic.app.domain.model.StartGateCheck.Allowed &&
                    StartRules.canStart(item, procedures) is StartResult.Ok
            }
        }
        val alreadyOpenItems = remember(planItems, procedures) {
            planItems.filter { item ->
                com.aoclinic.app.domain.model.StartGate.check(procedures, emptySet(), com.aoclinic.app.domain.model.ProcedureKey.fromPlanItem(item)) is com.aoclinic.app.domain.model.StartGateCheck.AlreadyOpen
            }
        }

        AlertDialog(
            onDismissRequest = { showStartProcedureSheet = false },
            title = { Text(stringResource(R.string.visit_start_procedure)) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(text = stringResource(R.string.visit_from_plan), fontSize = 13.sp, fontWeight = FontWeight.Bold)

                    if (startableItems.isEmpty()) {
                        Text(text = "No startable items in the plan.", fontSize = 12.sp, color = AoTheme.colors.muted)
                    } else {
                        startableItems.forEach { item ->
                            val itemLabel = ProcedureLabelFormatter.formatPlanItem(item, notation, isArabic)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onStartProcedureFromPlan(item)
                                        showStartProcedureSheet = false
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = itemLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                if (item.priceAmount != null) {
                                    Text(text = MoneyFormatter.format(item.priceAmount, isArabic), fontSize = 13.sp, color = AoTheme.colors.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    alreadyOpenItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ProcedureLabelFormatter.formatPlanItem(item, notation, isArabic), modifier = Modifier.weight(1f), fontSize = 13.sp)
                            Text(stringResource(R.string.start_tag_already_open), fontSize = 12.sp, color = AoTheme.colors.muted)
                            TextButton(onClick = {
                                procedures.firstOrNull { proc ->
                                    (proc.status == com.aoclinic.app.domain.model.ProcedureStatus.IN_PROGRESS || proc.status == com.aoclinic.app.domain.model.ProcedureStatus.ON_HOLD) &&
                                        com.aoclinic.app.domain.model.ProcedureKey.fromProcedure(proc) == com.aoclinic.app.domain.model.ProcedureKey.fromPlanItem(item)
                                }?.let(onContinueProcedure)
                                showStartProcedureSheet = false
                            }) { Text(stringResource(R.string.visit_continue)) }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = stringResource(R.string.visit_not_in_plan), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        showStartProcedureSheet = false
                        onStartAdHocProcedure()
                    }) {
                        Text(stringResource(R.string.plan_add), fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStartProcedureSheet = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }
}
