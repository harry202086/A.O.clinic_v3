package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.aoclinic.app.domain.model.ComplaintCatalog
import com.aoclinic.app.domain.model.MoneyFormatter
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureLabelFormatter
import com.aoclinic.app.domain.model.ProcedureStatus
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.SessionStatus
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.Visit
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayTab(
    todayVisit: Visit?,
    unfinishedSessions: List<Session>,
    todaySessions: List<Session>,
    procedures: List<Procedure>,
    allSessions: List<Session>,
    storedBalance: Double,
    effectiveRole: ClinicRole,
    notation: ToothNotation,
    isArabic: Boolean,
    onReceivePaymentClick: () -> Unit,
    onSaveComplaint: (text: String?) -> Unit,
    onReviewSession: (Session) -> Unit,
    onOpenProcedureScreen: (Procedure) -> Unit,
    onContinueProcedure: (Procedure) -> Unit,
    onResumeProcedure: (Procedure) -> Unit,
    onFinishStaleDraftAndContinue: (staleSession: Session, procedure: Procedure) -> Unit,
    onChooseToothClick: () -> Unit,
    onStartFromPlanClick: () -> Unit,
    onHandoverClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canManage = effectiveRole == ClinicRole.OWNER || effectiveRole == ClinicRole.DOCTOR
    val isDoctor = effectiveRole == ClinicRole.DOCTOR
    val dateStr = remember { SimpleDateFormat("EEEE, d MMMM yyyy", if (isArabic) Locale.forLanguageTag("ar") else Locale.US).format(Date()) }

    // Complaint state
    var selectedChipIds by remember(todayVisit?.chiefComplaint) {
        mutableStateOf(
            todayVisit?.chiefComplaint?.let { text ->
                ComplaintCatalog.ITEMS.filter { item ->
                    text.contains(item.labelEn, ignoreCase = true) || text.contains(item.labelAr, ignoreCase = true)
                }.map { it.id }.toSet()
            } ?: emptySet()
        )
    }
    var freeText by remember(todayVisit?.chiefComplaint) {
        mutableStateOf(
            todayVisit?.chiefComplaint?.let { text ->
                val chipsPart = ComplaintCatalog.ITEMS.filter { item ->
                    text.contains(item.labelEn, ignoreCase = true) || text.contains(item.labelAr, ignoreCase = true)
                }.joinToString(" - ") { it.label(isArabic) }

                if (chipsPart.isNotBlank() && text.startsWith(chipsPart)) {
                    text.removePrefix(chipsPart).removePrefix(" - ").trim()
                } else {
                    text
                }
            } ?: ""
        )
    }

    // Debounced autosave for complaint
    LaunchedEffect(selectedChipIds, freeText) {
        delay(800)
        val formatted = ComplaintCatalog.formatChiefComplaint(selectedChipIds, freeText, isArabic)
        if (formatted != (todayVisit?.chiefComplaint ?: "")) {
            onSaveComplaint(formatted.takeIf { it.isNotBlank() })
        }
    }

    // Stale Draft Dialog state
    var pendingStaleContinueProcedure by remember { mutableStateOf<Procedure?>(null) }
    var pendingStaleSession by remember { mutableStateOf<Session?>(null) }

    val todayProcIds = remember(todaySessions) { todaySessions.map { it.procedureId }.toSet() }
    val todayProcedures = remember(procedures, todayProcIds) { procedures.filter { it.id in todayProcIds } }

    val openProceduresNoTodaySession = remember(procedures, todayProcIds) {
        procedures.filter {
            (it.status == ProcedureStatus.IN_PROGRESS || it.status == ProcedureStatus.ON_HOLD) && it.id !in todayProcIds
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // (1) Date Strip & Compact Account Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.today_screen_title, dateStr),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
        }

        if (!isDoctor) {
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val (titleRes, tone) = when {
                            storedBalance > 0.001 -> R.string.balance_due to AoPillTone.Warning
                            storedBalance < -0.001 -> R.string.balance_credit to AoPillTone.Success
                            else -> R.string.balance_settled to AoPillTone.Neutral
                        }
                        AoPill(text = stringResource(titleRes), tone = tone)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = MoneyFormatter.format(kotlin.math.abs(storedBalance), isArabic),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (storedBalance > 0.001) AoTheme.colors.danger else AoTheme.colors.ink
                        )
                    }
                    AoButton(
                        text = stringResource(R.string.finance_receive_payment),
                        onClick = onReceivePaymentClick,
                        style = AoButtonStyle.Secondary
                    )
                }
            }
        }

        // (2) Complaint Card
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.today_complaint),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComplaintCatalog.ITEMS.forEach { item ->
                        val isSelected = item.id in selectedChipIds
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedChipIds = if (isSelected) selectedChipIds - item.id else selectedChipIds + item.id
                            },
                            label = { Text(item.label(isArabic), fontSize = 12.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = freeText,
                    onValueChange = { if (it.length <= 300) freeText = it },
                    placeholder = { Text(stringResource(R.string.today_complaint_other)) },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "${freeText.length}/300",
                    fontSize = 11.sp,
                    color = AoTheme.colors.muted,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }

        // (3) Alert Card: Unfinished sessions from earlier days
        if (unfinishedSessions.isNotEmpty()) {
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.today_unfinished) + " (${unfinishedSessions.size})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.danger
                    )

                    unfinishedSessions.forEach { sess ->
                        val proc = procedures.firstOrNull { it.id == sess.procedureId }
                        val procLabel = if (proc != null) {
                            ProcedureLabelFormatter.formatProcedure(proc, notation, isArabic)
                        } else "Procedure"
                        val sessDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(sess.sessionDate))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = procLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                                Text(text = "Session ${sess.sessionNo} · $sessDateStr", fontSize = 11.sp, color = AoTheme.colors.muted)
                            }
                            if (canManage) {
                                AoButton(
                                    text = stringResource(R.string.today_review),
                                    onClick = { onReviewSession(sess) },
                                    style = AoButtonStyle.Secondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // (4) Today's Work Card
        if (todayProcedures.isNotEmpty()) {
            Text(
                text = stringResource(R.string.today_work) + " (${todayProcedures.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            todayProcedures.forEach { proc ->
                val procSessions = todaySessions.filter { it.procedureId == proc.id }
                val procLabel = ProcedureLabelFormatter.formatProcedure(proc, notation, isArabic)
                val lastSession = procSessions.maxByOrNull { it.sessionNo }

                AoCard(modifier = Modifier.fillMaxWidth()) {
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
                            val isDone = lastSession?.status == SessionStatus.DONE
                            val statusRes = if (isDone) R.string.session_status_done else R.string.session_status_draft
                            val tone = if (isDone) AoPillTone.Success else AoPillTone.Warning
                            AoPill(text = stringResource(statusRes), tone = tone)
                        }

                        if (lastSession != null) {
                            Text(
                                text = "Session ${lastSession.sessionNo}" + if (!lastSession.note.isNullOrBlank()) " · ${lastSession.note}" else "",
                                fontSize = 12.sp,
                                color = AoTheme.colors.muted,
                                maxLines = 1
                            )
                        }

                        if (canManage) {
                            AoButton(
                                text = "Open",
                                onClick = { onOpenProcedureScreen(proc) },
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }
            }
        }

        // (5) Open Procedures Section
        if (openProceduresNoTodaySession.isNotEmpty()) {
            Text(
                text = stringResource(R.string.visit_open_procedures) + " (${openProceduresNoTodaySession.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            openProceduresNoTodaySession.forEach { proc ->
                val procLabel = ProcedureLabelFormatter.formatProcedure(proc, notation, isArabic)
                val procSessions = allSessions.filter { it.procedureId == proc.id }
                val lastSession = procSessions.maxByOrNull { it.sessionNo }

                val (statusRes, tone) = when (proc.status) {
                    ProcedureStatus.IN_PROGRESS -> R.string.procedure_status_in_progress to AoPillTone.Warning
                    ProcedureStatus.ON_HOLD -> R.string.procedure_status_on_hold to AoPillTone.Info
                    else -> R.string.procedure_status_in_progress to AoPillTone.Neutral
                }

                AoCard(modifier = Modifier.fillMaxWidth()) {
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
                            Text(text = "${procSessions.size} session(s)", fontSize = 12.sp, color = AoTheme.colors.muted)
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
                                        onClick = {
                                            if (lastSession?.status == SessionStatus.DRAFT && todayVisit?.id != null && lastSession.visitId != todayVisit.id) {
                                                pendingStaleContinueProcedure = proc
                                                pendingStaleSession = lastSession
                                            } else {
                                                onContinueProcedure(proc)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // (6) Quick Actions Row
        if (canManage) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AoButton(
                    text = stringResource(R.string.today_choose_tooth),
                    onClick = onChooseToothClick,
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.weight(1f)
                )
                AoButton(
                    text = stringResource(R.string.today_start_from_plan),
                    onClick = onStartFromPlanClick,
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.weight(1f)
                )
            }

            // (7) Hand over the patient Button
            AoButton(
                text = stringResource(R.string.handover_button),
                onClick = onHandoverClick,
                enabled = todayVisit != null,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // Stale Draft Continuation Dialog
    if (pendingStaleContinueProcedure != null && pendingStaleSession != null) {
        val proc = pendingStaleContinueProcedure!!
        val staleSess = pendingStaleSession!!
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(staleSess.sessionDate))

        AlertDialog(
            onDismissRequest = {
                pendingStaleContinueProcedure = null
                pendingStaleSession = null
            },
            title = { Text(stringResource(R.string.stale_dialog_title)) },
            text = { Text(stringResource(R.string.stale_dialog_body, dateStr)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onFinishStaleDraftAndContinue(staleSess, proc)
                        pendingStaleContinueProcedure = null
                        pendingStaleSession = null
                    }
                ) {
                    Text(stringResource(R.string.stale_finish_continue), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            onReviewSession(staleSess)
                            pendingStaleContinueProcedure = null
                            pendingStaleSession = null
                        }
                    ) {
                        Text(stringResource(R.string.stale_open_old))
                    }
                    TextButton(
                        onClick = {
                            pendingStaleContinueProcedure = null
                            pendingStaleSession = null
                        }
                    ) {
                        Text(stringResource(R.string.patient_cancel))
                    }
                }
            }
        )
    }
}
