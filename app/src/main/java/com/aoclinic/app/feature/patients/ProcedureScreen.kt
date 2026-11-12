package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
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
import com.aoclinic.app.domain.model.ComplicationCatalog
import com.aoclinic.app.domain.model.DiagnosisUpdate
import com.aoclinic.app.domain.model.DiagnosisUpdateSuggester
import com.aoclinic.app.domain.model.Finding
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.NewFinding
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PriceCatalog
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureStatus
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.SessionStatus
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProcedureScreen(
    procedure: Procedure,
    sessions: List<Session>,
    planItem: PlanItem?,
    findings: List<Finding>,
    effectiveRole: ClinicRole,
    notation: ToothNotation,
    isArabic: Boolean,
    onBack: () -> Unit,
    onAddSession: () -> Unit,
    onSaveSessionDraftDebounced: (session: Session, note: String?, complications: List<String>, data: Map<String, Any>) -> Unit,
    onFinishSession: (session: Session) -> Unit,
    onHoldProcedure: (reason: String?) -> Unit,
    onResumeProcedure: () -> Unit,
    onCompleteProcedure: (procedure: Procedure, item: PlanItem?, lastDraftSession: Session?) -> Unit,
    onCancelProcedure: (reason: String) -> Unit,
    onApplyDiagnosisUpdates: (resolveIds: List<String>, newFindings: List<NewFinding>) -> Unit,
    modifier: Modifier = Modifier
) {
    val canManage = effectiveRole == ClinicRole.OWNER || effectiveRole == ClinicRole.DOCTOR
    val isOwner = effectiveRole == ClinicRole.OWNER

    val family = remember(procedure.familyId) { PriceCatalog.familyById(procedure.familyId) }
    val familyName = family?.name?.forLocale(isArabic) ?: procedure.familyId

    val toothLabel = if (procedure.teeth.isEmpty()) {
        when (procedure.scope) {
            FindingScope.FULL_MOUTH -> stringResource(R.string.selection_scope_full)
            FindingScope.ARCH -> if (procedure.arch == "UPPER") stringResource(R.string.selection_scope_arch_upper) else stringResource(R.string.selection_scope_arch_lower)
            FindingScope.QUADRANT -> if (procedure.quadrant != null) stringResource(R.string.selection_scope_quadrant, procedure.quadrant) else ""
            else -> ""
        }
    } else {
        procedure.teeth.joinToString(", ") { ToothNumbering.display(it, notation) }
    }

    val selValues = procedure.selections.values.filter { it.isNotBlank() }
    val dimText = if (selValues.isNotEmpty()) " (${selValues.joinToString(", ")})" else ""

    val (statusRes, tone) = when (procedure.status) {
        ProcedureStatus.IN_PROGRESS -> R.string.procedure_status_in_progress to AoPillTone.Warning
        ProcedureStatus.ON_HOLD -> R.string.procedure_status_on_hold to AoPillTone.Info
        ProcedureStatus.COMPLETED -> R.string.procedure_status_completed to AoPillTone.Success
        ProcedureStatus.CANCELLED -> R.string.procedure_status_cancelled to AoPillTone.Neutral
    }

    val currentDraftSession = remember(sessions) { sessions.firstOrNull { it.status == SessionStatus.DRAFT } }
    val lastSession = remember(sessions) { sessions.maxByOrNull { it.sessionNo } }

    var showCompleteConfirm by remember { mutableStateOf(false) }
    var showDiagnosisUpdateDialog by remember { mutableStateOf(false) }
    var diagnosisUpdatesToApply by remember { mutableStateOf<List<DiagnosisUpdate>>(emptyList()) }
    var checkedUpdateKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    var showHoldDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = AoTheme.colors.ink)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$toothLabel · $familyName$dimText",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                if (procedure.priceAmount != null) {
                    Text(
                        text = "${procedure.priceAmount.toInt()} EGP",
                        fontSize = 13.sp,
                        color = AoTheme.colors.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            AoPill(text = stringResource(statusRes), tone = tone)
        }

        // Sessions List & Current Editor
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Sessions (${sessions.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )

                sessions.forEach { sess ->
                    val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(sess.sessionDate))
                    val isDraft = sess.status == SessionStatus.DRAFT

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.session_n, sess.sessionNo) + " · $dateStr",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AoTheme.colors.ink
                            )
                            val sessStatusRes = if (isDraft) R.string.session_status_draft else R.string.session_status_done
                            val sessTone = if (isDraft) AoPillTone.Warning else AoPillTone.Success
                            AoPill(text = stringResource(sessStatusRes), tone = sessTone)
                        }

                        if (!isDraft) {
                            if (!sess.note.isNullOrBlank()) {
                                Text(text = sess.note, fontSize = 12.sp, color = AoTheme.colors.ink)
                            }
                            if (sess.complications.isNotEmpty()) {
                                Text(
                                    text = "Complications: " + sess.complications.joinToString(", "),
                                    fontSize = 11.sp,
                                    color = AoTheme.colors.warning
                                )
                            }
                        }
                    }
                }

                // Current DRAFT Session Editor (Clinician only, when procedure IN_PROGRESS)
                if (canManage && currentDraftSession != null && procedure.status == ProcedureStatus.IN_PROGRESS) {
                    var noteText by remember(currentDraftSession.id) { mutableStateOf(currentDraftSession.note ?: "") }
                    var selectedComplications by remember(currentDraftSession.id) { mutableStateOf(currentDraftSession.complications.toSet()) }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.session_note),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )

                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { newVal ->
                                if (newVal.length <= 2000) {
                                    noteText = newVal
                                    onSaveSessionDraftDebounced(currentDraftSession, noteText, selectedComplications.toList(), currentDraftSession.data)
                                }
                            },
                            placeholder = { Text("Session notes (max 2000 chars)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                        )

                        Text(
                            text = "${noteText.length}/2000",
                            fontSize = 11.sp,
                            color = AoTheme.colors.muted,
                            modifier = Modifier.align(Alignment.End)
                        )

                        // Complication chips
                        Text(
                            text = stringResource(R.string.session_complications),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ComplicationCatalog.ALL.forEach { comp ->
                                val isSel = comp.code in selectedComplications
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        selectedComplications = if (isSel) selectedComplications - comp.code else selectedComplications + comp.code
                                        onSaveSessionDraftDebounced(currentDraftSession, noteText, selectedComplications.toList(), currentDraftSession.data)
                                    },
                                    label = { Text(comp.label(isArabic), fontSize = 12.sp) }
                                )
                            }
                        }

                        AoButton(
                            text = stringResource(R.string.session_end),
                            onClick = { onFinishSession(currentDraftSession) },
                            style = AoButtonStyle.Secondary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Placeholder Workspace Card
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.workspace_coming_next),
                    fontSize = 13.sp,
                    color = AoTheme.colors.muted,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Procedure Actions (Clinician only)
        if (canManage && (procedure.status == ProcedureStatus.IN_PROGRESS || procedure.status == ProcedureStatus.ON_HOLD)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (lastSession?.status == SessionStatus.DONE && procedure.status == ProcedureStatus.IN_PROGRESS) {
                    AoButton(
                        text = stringResource(R.string.session_new),
                        onClick = onAddSession,
                        style = AoButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (procedure.status == ProcedureStatus.IN_PROGRESS) {
                    AoButton(
                        text = stringResource(R.string.procedure_complete),
                        onClick = { showCompleteConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    )

                    AoButton(
                        text = stringResource(R.string.procedure_hold),
                        onClick = { showHoldDialog = true },
                        style = AoButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    AoButton(
                        text = stringResource(R.string.procedure_resume),
                        onClick = onResumeProcedure,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (isOwner) {
                    AoButton(
                        text = stringResource(R.string.procedure_cancel),
                        onClick = { showCancelDialog = true },
                        style = AoButtonStyle.Danger,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Confirm Complete Dialog
    if (showCompleteConfirm) {
        AlertDialog(
            onDismissRequest = { showCompleteConfirm = false },
            title = { Text(stringResource(R.string.procedure_complete)) },
            text = { Text(stringResource(R.string.procedure_complete_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCompleteProcedure(procedure, planItem, currentDraftSession)
                        showCompleteConfirm = false

                        val updates = DiagnosisUpdateSuggester.suggest(
                            procedure = procedure,
                            findings = findings,
                            linkedFindingIds = planItem?.findingIds.orEmpty()
                        )
                        if (updates.isNotEmpty()) {
                            diagnosisUpdatesToApply = updates
                            checkedUpdateKeys = updates.filter { it.defaultChecked }.map { it.key }.toSet()
                            showDiagnosisUpdateDialog = true
                        }
                    }
                ) {
                    Text(stringResource(R.string.procedure_complete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompleteConfirm = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Diagnosis Updates Dialog
    if (showDiagnosisUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showDiagnosisUpdateDialog = false },
            title = { Text(stringResource(R.string.diagnosis_update_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    diagnosisUpdatesToApply.forEach { up ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    checkedUpdateKeys = if (up.key in checkedUpdateKeys) checkedUpdateKeys - up.key else checkedUpdateKeys + up.key
                                }
                        ) {
                            Checkbox(
                                checked = up.key in checkedUpdateKeys,
                                onCheckedChange = { chk ->
                                    checkedUpdateKeys = if (chk) checkedUpdateKeys + up.key else checkedUpdateKeys - up.key
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = up.labelText, fontSize = 13.sp, color = AoTheme.colors.ink)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedUpdates = diagnosisUpdatesToApply.filter { it.key in checkedUpdateKeys }
                        val resolveIds = selectedUpdates.mapNotNull { it.findingId }
                        val newFindings = selectedUpdates.mapNotNull { it.newFinding }
                        if (resolveIds.isNotEmpty() || newFindings.isNotEmpty()) {
                            onApplyDiagnosisUpdates(resolveIds, newFindings)
                        }
                        showDiagnosisUpdateDialog = false
                    }
                ) {
                    Text(stringResource(R.string.diagnosis_update_apply), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiagnosisUpdateDialog = false }) {
                    Text(stringResource(R.string.diagnosis_update_later))
                }
            }
        )
    }

    // Hold Dialog
    if (showHoldDialog) {
        var reasonText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showHoldDialog = false },
            title = { Text(stringResource(R.string.procedure_hold)) },
            text = {
                OutlinedTextField(
                    value = reasonText,
                    onValueChange = { if (it.length <= 500) reasonText = it },
                    placeholder = { Text("Reason (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onHoldProcedure(reasonText.takeIf { it.isNotBlank() })
                        showHoldDialog = false
                    }
                ) {
                    Text(stringResource(R.string.procedure_hold), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHoldDialog = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Cancel Dialog (Owner)
    if (showCancelDialog) {
        var reasonText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text(stringResource(R.string.procedure_cancel)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = stringResource(R.string.procedure_cancel_reason), fontSize = 13.sp)
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { if (it.length <= 500) reasonText = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (reasonText.isNotBlank()) {
                            onCancelProcedure(reasonText)
                            showCancelDialog = false
                        }
                    },
                    enabled = reasonText.isNotBlank()
                ) {
                    Text(stringResource(R.string.procedure_cancel), fontWeight = FontWeight.Bold, color = AoTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }
}
