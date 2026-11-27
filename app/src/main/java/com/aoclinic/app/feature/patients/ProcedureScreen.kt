package com.aoclinic.app.feature.patients

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.ComplicationCatalog
import com.aoclinic.app.domain.model.DiagnosisUpdateSuggester
import com.aoclinic.app.domain.model.FamilySessionPolicy
import com.aoclinic.app.domain.model.Finding
import com.aoclinic.app.domain.model.MoneyFormatter
import com.aoclinic.app.domain.model.NewFinding
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureLabelFormatter
import com.aoclinic.app.domain.model.ProcedureStatus
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.SessionPolicy
import com.aoclinic.app.domain.model.SessionStatus
import com.aoclinic.app.domain.model.ToothNotation
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProcedureScreen(
    procedure: Procedure,
    sessions: List<Session>,
    planItem: PlanItem?,
    findings: List<Finding>,
    effectiveRole: ClinicRole,
    notation: ToothNotation,
    isArabic: Boolean,
    sessionDraftController: SessionDraftController,
    onBack: () -> Unit,
    onAddSession: () -> Unit,
    onFlushSessionDraft: (session: Session) -> Unit,
    onFinishSession: (session: Session) -> Unit,
    onEditDoneSession: (session: Session, note: String) -> Unit,
    onHoldProcedure: (reason: String?) -> Unit,
    onResumeProcedure: () -> Unit,
    onCompleteProcedure: (procedure: Procedure, item: PlanItem?, lastDraftSession: Session?) -> Unit,
    onCancelProcedure: (reason: String) -> Unit,
    onApplyDiagnosisUpdates: (resolveIds: List<String>, newFindings: List<NewFinding>) -> Unit,
    modifier: Modifier = Modifier
) {
    val canManage = effectiveRole == ClinicRole.OWNER || effectiveRole == ClinicRole.DOCTOR
    val isOwner = effectiveRole == ClinicRole.OWNER

    val procLabel = ProcedureLabelFormatter.formatProcedure(procedure, notation, isArabic)

    val (statusRes, tone) = when (procedure.status) {
        ProcedureStatus.IN_PROGRESS -> R.string.procedure_status_in_progress to AoPillTone.Warning
        ProcedureStatus.ON_HOLD -> R.string.procedure_status_on_hold to AoPillTone.Info
        ProcedureStatus.COMPLETED -> R.string.procedure_status_completed to AoPillTone.Success
        ProcedureStatus.CANCELLED -> R.string.procedure_status_cancelled to AoPillTone.Neutral
    }

    val currentDraftSession = remember(sessions) { sessions.firstOrNull { it.status == SessionStatus.DRAFT } }

    val draftsMap by sessionDraftController.drafts.collectAsState()
    val currentDraft = currentDraftSession?.let { sess ->
        draftsMap[sess.id] ?: SessionDraft(
            note = sess.note ?: "",
            complications = sess.complications.toSet(),
            workspace = sess.data
        )
    }

    // Lifecycle & Composition flush
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(currentDraftSession?.id, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                currentDraftSession?.let { onFlushSessionDraft(it) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            currentDraftSession?.let { onFlushSessionDraft(it) }
        }
    }

    var showFinishSheet by remember { mutableStateOf(false) }
    var currentFinishType by remember { mutableStateOf(FinishType.END_TODAYS_WORK) }

    var showHoldDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var overflowMenuExpanded by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<Session?>(null) }
    var editNoteText by remember { mutableStateOf("") }

    val policy = remember(procedure.familyId) {
        FamilySessionPolicy.getPolicy(procedure.familyId)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Bar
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
                    text = procLabel,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AoPill(text = stringResource(statusRes), tone = tone)
                    if (effectiveRole != ClinicRole.DOCTOR && procedure.priceAmount != null) {
                        Text(
                            text = MoneyFormatter.format(procedure.priceAmount, isArabic),
                            fontSize = 13.sp,
                            color = AoTheme.colors.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (canManage && (procedure.status == ProcedureStatus.IN_PROGRESS || procedure.status == ProcedureStatus.ON_HOLD)) {
                Box {
                    IconButton(onClick = { overflowMenuExpanded = true }) {
                        Icon(imageVector = Icons.Default.MoreVert, contentDescription = stringResource(R.string.more_options), tint = AoTheme.colors.ink)
                    }
                    DropdownMenu(
                        expanded = overflowMenuExpanded,
                        onDismissRequest = { overflowMenuExpanded = false }
                    ) {
                        if (procedure.status == ProcedureStatus.IN_PROGRESS) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.procedure_hold)) },
                                onClick = {
                                    overflowMenuExpanded = false
                                    showHoldDialog = true
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.procedure_resume)) },
                                onClick = {
                                    overflowMenuExpanded = false
                                    onResumeProcedure()
                                }
                            )
                        }

                        if (isOwner) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.procedure_cancel), color = AoTheme.colors.danger) },
                                onClick = {
                                    overflowMenuExpanded = false
                                    showCancelDialog = true
                                }
                            )
                        }
                    }
                }
            }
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
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AoPill(text = stringResource(sessStatusRes), tone = sessTone)
                                if (sess.status == SessionStatus.DONE && sess.doneAt != null && sess.updatedAt != null && sess.updatedAt > sess.doneAt) {
                                    AoPill(text = stringResource(R.string.session_edited), tone = AoPillTone.Info)
                                }
                            }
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
                            if (canManage) {
                                TextButton(onClick = {
                                    editNoteText = sess.note ?: ""
                                    editingSession = sess
                                }) {
                                    Text(stringResource(R.string.session_edit))
                                }
                            }
                        }
                    }
                }

                // Current DRAFT Session Editor (Clinician only, when procedure IN_PROGRESS)
                if (canManage && currentDraftSession != null && procedure.status == ProcedureStatus.IN_PROGRESS && currentDraft != null) {
                    val noteText = currentDraft.note
                    val selectedComplications = currentDraft.complications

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
                                    sessionDraftController.edit(currentDraftSession, note = newVal)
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
                                        val newSet = if (isSel) selectedComplications - comp.code else selectedComplications + comp.code
                                        sessionDraftController.edit(currentDraftSession, complications = newSet)
                                    },
                                    label = { Text(comp.label(isArabic), fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Workspace Card
        val template = remember(procedure.familyId) {
            com.aoclinic.app.domain.model.workspace.WorkspaceTemplates.forFamily(procedure.familyId)
        }

        if (template != null && currentDraftSession != null) {
            val workspaceCtx = remember(procedure, planItem, findings, isArabic) {
                val linked = findings.filter { it.id in planItem?.findingIds.orEmpty() }
                com.aoclinic.app.domain.model.workspace.WorkspaceContext(
                    teeth = procedure.teeth,
                    ageYears = 30,
                    procedure = procedure,
                    planItem = planItem,
                    linkedFindings = linked,
                    lastUsed = emptyMap(),
                    isArabic = isArabic
                )
            }

            val workspaceState = remember(currentDraftSession.id) {
                sessionDraftController.getOrCreateWorkspaceState(currentDraftSession.id, currentDraftSession.data)
            }

            WorkspaceCard(
                template = template,
                ctx = workspaceCtx,
                state = workspaceState,
                isEditable = canManage && procedure.status == ProcedureStatus.IN_PROGRESS,
                onStateChanged = {
                    sessionDraftController.edit(currentDraftSession, workspace = workspaceState.toSaveMap())
                },
                onAddPulpCappingClick = {},
                onAddRctClick = {},
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Procedure Actions (Clinician only)
        if (canManage && procedure.status == ProcedureStatus.IN_PROGRESS && currentDraftSession != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (policy == SessionPolicy.SINGLE) {
                    AoButton(
                        text = stringResource(R.string.finish_procedure),
                        onClick = {
                            currentFinishType = FinishType.FINISH_PROCEDURE
                            showFinishSheet = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    AoButton(
                        text = stringResource(R.string.end_todays_work),
                        onClick = {
                            currentFinishType = FinishType.END_TODAYS_WORK
                            showFinishSheet = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    AoButton(
                        text = stringResource(R.string.complete_treatment),
                        onClick = {
                            currentFinishType = FinishType.COMPLETE_TREATMENT
                            showFinishSheet = true
                        },
                        style = AoButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Finish Sheet
    if (showFinishSheet && currentDraftSession != null) {
        val updates = remember(procedure, findings, planItem) {
            DiagnosisUpdateSuggester.suggest(
                procedure = procedure,
                findings = findings,
                linkedFindingIds = planItem?.findingIds.orEmpty()
            )
        }

        FinishSheet(
            sheetState = rememberModalBottomSheetState(),
            finishType = currentFinishType,
            procedure = procedure,
            session = currentDraftSession,
            diagnosisUpdates = updates,
            notation = notation,
            isArabic = isArabic,
            onDismissRequest = { showFinishSheet = false },
            onConfirm = { checkedUpdates ->
                showFinishSheet = false
                when (currentFinishType) {
                    FinishType.END_TODAYS_WORK -> {
                        onFinishSession(currentDraftSession)
                    }
                    FinishType.FINISH_PROCEDURE, FinishType.COMPLETE_TREATMENT -> {
                        onCompleteProcedure(procedure, planItem, currentDraftSession)
                        val resolveIds = checkedUpdates.mapNotNull { it.findingId }
                        val newFindings = checkedUpdates.mapNotNull { it.newFinding }
                        if (resolveIds.isNotEmpty() || newFindings.isNotEmpty()) {
                            onApplyDiagnosisUpdates(resolveIds, newFindings)
                        }
                    }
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

    val editing = editingSession
    if (editing != null) {
        AlertDialog(
            onDismissRequest = { editingSession = null },
            title = { Text(stringResource(R.string.session_edit)) },
            text = {
                OutlinedTextField(
                    value = editNoteText,
                    onValueChange = { if (it.length <= 1000) editNoteText = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onEditDoneSession(editing, editNoteText)
                    editingSession = null
                }) { Text(stringResource(R.string.session_edit_save), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { editingSession = null }) { Text(stringResource(R.string.patient_cancel)) }
            }
        )
    }
}
