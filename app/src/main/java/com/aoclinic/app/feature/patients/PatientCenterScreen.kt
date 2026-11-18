package com.aoclinic.app.feature.patients

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.rememberModalBottomSheetState
import com.aoclinic.app.core.ui.chart.ToothSelectionFormatter
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.BuildConfig
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.components.PatientAvatar
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PatientStatus
import com.aoclinic.app.domain.model.PhoneOwner
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.StartOutcome
import com.aoclinic.app.domain.model.Visit
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun formatSyncRejectMessage(context: android.content.Context, reason: String?): String {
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
                if (outcome.reason == "discount_limit") context.getString(R.string.discount_doctor_limit, 10)
                else context.getString(R.string.sync_issue_generic)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientCenterScreen(
    patientId: String,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    onNavigateBack: () -> Unit,
    onNavigateToPatient: (String) -> Unit,
    onShowComingSoon: () -> Unit,
    onShowSnackbarMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PatientCenterViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val chartViewModel: com.aoclinic.app.feature.chart.ToothChartViewModel = koinViewModel()
    val executionViewModel: ExecutionViewModel = koinViewModel()
    val ledgerRepository: com.aoclinic.app.domain.repository.LedgerRepository = koinInject()

    var showAlreadyOpenDialog by remember { mutableStateOf(false) }
    var pendingAlreadyOpenProcId by remember { mutableStateOf<String?>(null) }
    var pendingStaleSession by remember { mutableStateOf<Session?>(null) }
    var pendingStaleProcedure by remember { mutableStateOf<Procedure?>(null) }
    var pendingProcedureId by remember { mutableStateOf<String?>(null) }
    var isStarting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        chartViewModel.findingSyncEvents.collect { event ->
            if (event is com.aoclinic.app.domain.repository.FindingSyncEvent.Rejected) {
                onShowSnackbarMessage(formatSyncRejectMessage(context, event.reason))
            }
        }
    }
    LaunchedEffect(Unit) {
        chartViewModel.planSyncEvents.collect { event ->
            if (event is com.aoclinic.app.domain.repository.PlanSyncEvent.Rejected) {
                onShowSnackbarMessage(formatSyncRejectMessage(context, event.reason))
            }
        }
    }
    LaunchedEffect(Unit) {
        executionViewModel.syncEvents.collect { event ->
            if (event is com.aoclinic.app.domain.repository.ExecutionSyncEvent.Rejected) {
                onShowSnackbarMessage(formatSyncRejectMessage(context, event.reason))
            }
        }
    }
    LaunchedEffect(Unit) {
        ledgerRepository.syncEvents.collect { event ->
            if (event is com.aoclinic.app.domain.repository.LedgerSyncEvent.Rejected) {
                onShowSnackbarMessage(formatSyncRejectMessage(context, event.reason))
            }
        }
    }

    LaunchedEffect(patientId) {
        viewModel.initPatientId(patientId)
    }

    val patient = state.patient
    val ledgerEntries by viewModel.ledgerEntries.collectAsState()
    LaunchedEffect(patient?.id, member.clinicId, effectiveRole) {
        if (patient != null) viewModel.observeLedger(member.clinicId, effectiveRole, patient.id)
        else viewModel.stopLedgerObservation()
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel.stopLedgerObservation() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AoTheme.colors.background)
    ) {
        if (state.isLoading || patient == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AoTheme.colors.primary)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Top App Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = AoTheme.colors.ink
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = patient.fullName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Card
                    PatientHeaderCard(
                        patient = patient,
                        onCallClick = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${patient.phone}"))
                            context.startActivity(intent)
                        },
                        onWhatsAppClick = {
                            val cleanPhone = patient.phone.replace("+", "").replace(" ", "")
                            val formattedPhone = if (cleanPhone.startsWith("0")) "2" + cleanPhone else if (cleanPhone.startsWith("20")) cleanPhone else "20$cleanPhone"
                            val whatsappUrl = "https://wa.me/$formattedPhone"
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))
                            context.startActivity(intent)
                        }
                    )

                    // Scrollable Tab Row
                    PatientTabRow(
                        selectedIndex = state.selectedTab,
                        effectiveRole = effectiveRole,
                        onTabSelected = { index ->
                            if (index in 0..4 && (index != 3 || effectiveRole != ClinicRole.DOCTOR)) {
                                viewModel.selectTab(index)
                            } else {
                                onShowComingSoon()
                            }
                        }
                    )

                    val executionViewModel: ExecutionViewModel = koinViewModel()
                    val visits by executionViewModel.visits.collectAsState()
                    val procedures by executionViewModel.procedures.collectAsState()
                    val sessions by executionViewModel.sessions.collectAsState()
                    val patientsCache by viewModel.patientsCache.collectAsState()
                    val themePreferences: com.aoclinic.app.core.ui.theme.ThemePreferences = koinInject()
                    val notation by themePreferences.toothNotation.collectAsState(initial = com.aoclinic.app.domain.model.ToothNotation.PALMER)
                    val isArabic = remember { Locale.getDefault().language == "ar" }

                    var selectedProcedure by remember { mutableStateOf<Procedure?>(null) }
                    LaunchedEffect(procedures, pendingProcedureId) {
                        pendingProcedureId?.let { id ->
                            procedures.firstOrNull { it.id == id }?.let { selectedProcedure = it; pendingProcedureId = null }
                        }
                    }
                    var selectedVisit by remember { mutableStateOf<Visit?>(null) }
                    var showHandoverSheet by remember { mutableStateOf(false) }
                    var showPaymentSheet by remember { mutableStateOf(false) }
                    var showStartProcedureSheet by remember { mutableStateOf(false) }
                    var receiptEntry by remember { mutableStateOf<com.aoclinic.app.domain.model.LedgerEntry?>(null) }

                    LaunchedEffect(patient.id, member.clinicId) {
                        executionViewModel.initForPatient(member.clinicId, patient.id)
                        if (effectiveRole == ClinicRole.OWNER || effectiveRole == ClinicRole.DOCTOR) {
                            executionViewModel.closeStaleVisits(member.clinicId, patient.id, member.uid, effectiveRole)
                        }
                    }

                    val todayState = remember(visits, sessions, procedures) {
                        com.aoclinic.app.domain.model.TodayResolver.resolve(
                            visits = visits,
                            sessions = sessions,
                            procedures = procedures,
                            now = System.currentTimeMillis(),
                            zone = java.time.ZoneId.systemDefault()
                        )
                    }

                    if (selectedVisit != null) {
                        VisitDetailScreen(
                            visit = selectedVisit!!,
                            procedures = procedures,
                            sessions = sessions,
                            notation = notation,
                            isArabic = isArabic,
                            onBack = { selectedVisit = null },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (selectedProcedure != null) {
                        val proc = selectedProcedure!!
                        val procSessions = sessions.filter { it.procedureId == proc.id }
                        val planItems by chartViewModel.planItems.collectAsState()
                        val rawFindings by chartViewModel.rawFindings.collectAsState()
                        val procPlanItem = planItems.firstOrNull { it.id == proc.planItemId }

                        ProcedureScreen(
                            procedure = proc,
                            sessions = procSessions,
                            planItem = procPlanItem,
                            findings = rawFindings,
                            effectiveRole = effectiveRole,
                            notation = notation,
                            isArabic = isArabic,
                            sessionDraftController = executionViewModel.sessionDraftController,
                            onBack = { selectedProcedure = null },
                            onAddSession = {
                                executionViewModel.addSession(member.clinicId, patient.id, proc, member.uid, effectiveRole)
                            },
                            onFlushSessionDraft = { sess ->
                                executionViewModel.flushSessionDraft(sess)
                            },
                            onFinishSession = { sess ->
                                executionViewModel.finishSession(member.clinicId, patient.id, sess, member.uid)
                            },
                            onHoldProcedure = { reason ->
                                executionViewModel.holdProcedure(member.clinicId, patient.id, proc.id, reason, member.uid)
                            },
                            onResumeProcedure = {
                                executionViewModel.resumeProcedure(member.clinicId, patient.id, proc.id, member.uid)
                            },
                            onCompleteProcedure = { procedure, item, lastDraftSession ->
                                executionViewModel.completeProcedure(member.clinicId, patient.id, procedure, item, lastDraftSession, member.uid)
                            },
                            onCancelProcedure = { reason ->
                                executionViewModel.cancelProcedure(member.clinicId, patient.id, proc, reason, member.uid)
                            },
                            onApplyDiagnosisUpdates = { resolveIds, newFindings ->
                                chartViewModel.findingRepository.applyDiagnosisUpdates(member.clinicId, patient.id, resolveIds, newFindings, member.uid)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        // Tab Content
                        when (state.selectedTab) {
                            0 -> {
                                TodayTab(
                                    todayVisit = todayState.todayVisit,
                                    unfinishedSessions = todayState.unfinishedSessions,
                                    todaySessions = todayState.todaySessions,
                                    procedures = procedures,
                                    allSessions = sessions,
                                    storedBalance = patient.balance,
                                    effectiveRole = effectiveRole,
                                    notation = notation,
                                    isArabic = isArabic,
                                    onReceivePaymentClick = { showPaymentSheet = true },
                                    onSaveComplaint = { text ->
                                        executionViewModel.saveComplaint(member.clinicId, patient.id, text, member.uid, effectiveRole)
                                    },
                                    onReviewSession = { sess ->
                                        val proc = procedures.firstOrNull { it.id == sess.procedureId }
                                        if (proc != null) selectedProcedure = proc
                                    },
                                    onOpenProcedureScreen = { proc ->
                                        selectedProcedure = proc
                                    },
                                    onContinueProcedure = { proc ->
                                        continueOrDecide(
                                            procedure = proc,
                                            executionViewModel = executionViewModel,
                                            member = member,
                                            patient = patient,
                                            effectiveRole = effectiveRole,
                                            context = context,
                                            onOpenProcedure = { selectedProcedure = it },
                                            onShowStaleDialog = { stale, p ->
                                                pendingStaleSession = stale
                                                pendingStaleProcedure = p
                                            },
                                            onShowSnackbar = onShowSnackbarMessage
                                        )
                                    },
                                    onResumeProcedure = { proc ->
                                        executionViewModel.resumeProcedure(member.clinicId, patient.id, proc.id, member.uid)
                                        continueOrDecide(
                                            procedure = proc,
                                            executionViewModel = executionViewModel,
                                            member = member,
                                            patient = patient,
                                            effectiveRole = effectiveRole,
                                            context = context,
                                            onOpenProcedure = { selectedProcedure = it },
                                            onShowStaleDialog = { stale, p ->
                                                pendingStaleSession = stale
                                                pendingStaleProcedure = p
                                            },
                                            onShowSnackbar = onShowSnackbarMessage
                                        )
                                    },
                                    onChooseToothClick = { viewModel.selectTab(1) },
                                    onStartFromPlanClick = { viewModel.selectTab(2) },
                                    onHandoverClick = { showHandoverSheet = true }
                                )
                            }
                            1 -> {
                                TeethTabContent(
                                    patient = patient,
                                    member = member,
                                    effectiveRole = effectiveRole,
                                    onShowSnackbarMessage = onShowSnackbarMessage,
                                    onShowAlreadyOpenDialog = { id -> pendingAlreadyOpenProcId = id; showAlreadyOpenDialog = true },
                                    onStartedProcedure = { pendingProcedureId = it },
                                    onContinueProcedure = { proc -> continueOrDecide(proc, executionViewModel, member, patient, effectiveRole, context,
                                        onOpenProcedure = { selectedProcedure = it },
                                        onShowStaleDialog = { stale, p -> pendingStaleSession = stale; pendingStaleProcedure = p },
                                        onShowSnackbar = onShowSnackbarMessage) },
                                    onResumeProcedure = { proc ->
                                        executionViewModel.resumeProcedure(member.clinicId, patient.id, proc.id, member.uid)
                                        continueOrDecide(proc, executionViewModel, member, patient, effectiveRole, context,
                                            onOpenProcedure = { selectedProcedure = it },
                                            onShowStaleDialog = { stale, p -> pendingStaleSession = stale; pendingStaleProcedure = p },
                                            onShowSnackbar = onShowSnackbarMessage)
                                    },
                                    onOpenProcedure = { selectedProcedure = it },
                                    onNavigateToPlanTab = { viewModel.selectTab(2) },
                                    onNavigateToVisitTab = { viewModel.selectTab(0) }
                                )
                            }
                            2 -> {
                                TreatmentPlanTabContent(
                                    patient = patient,
                                    member = member,
                                    effectiveRole = effectiveRole,
                                    onShowSnackbarMessage = onShowSnackbarMessage,
                                    onShowStaleDialog = { stale, proc -> pendingStaleSession = stale; pendingStaleProcedure = proc },
                                    onShowAlreadyOpenDialog = { id -> pendingAlreadyOpenProcId = id; showAlreadyOpenDialog = true },
                                    onStartedProcedure = { pendingProcedureId = it },
                                    onOpenProcedure = { selectedProcedure = it },
                                    onNavigateToTeethTabWithHighlight = { teeth ->
                                        chartViewModel.setHighlightedTeeth(teeth)
                                        viewModel.selectTab(1)
                                    },
                                    onNavigateToVisitTab = { viewModel.selectTab(0) }
                                )
                            }
                            3 -> {
                                if (effectiveRole != ClinicRole.DOCTOR) {
                                    FinanceTab(
                                        ledgerEntries = ledgerEntries,
                                        storedBalance = patient.balance,
                                        effectiveRole = effectiveRole,
                                        isArabic = isArabic,
                                        onReceivePaymentClick = { showPaymentSheet = true },
                                        onPaymentClick = { receiptEntry = it },
                                        onRecalculateBalance = { viewModel.recalculateBalance(member.clinicId, patient.id, member.uid) }
                                    )
                                }
                            }
                            4 -> {
                                FileTab(
                                    patient = patient,
                                    patientsCache = patientsCache,
                                    visits = visits,
                                    procedures = procedures,
                                    sessions = sessions,
                                    member = member,
                                    effectiveRole = effectiveRole,
                                    state = state,
                                    viewModel = viewModel,
                                    onNavigateToPatient = onNavigateToPatient,
                                    onSelectVisit = { selectedVisit = it },
                                    onShowSnackbarMessage = onShowSnackbarMessage,
                                    onShowComingSoon = onShowComingSoon
                                )
                            }
                        }
                    }

                    if (showHandoverSheet && todayState.todayVisit != null) {
                        HandoverSheet(
                            sheetState = rememberModalBottomSheetState(),
                            todaySessions = todayState.todaySessions,
                            procedures = procedures,
                            notation = notation,
                            isArabic = isArabic,
                            onDismissRequest = { showHandoverSheet = false },
                            onConfirmHandover = { nextStep, note ->
                                executionViewModel.handoverPatient(member.clinicId, patient.id, todayState.todayVisit!!, nextStep, note, member.uid)
                                showHandoverSheet = false
                                onShowSnackbarMessage(context.getString(R.string.handover_done))
                            }
                        )
                    }

                    if (showPaymentSheet && effectiveRole != ClinicRole.DOCTOR) {
                        PaymentSheet(
                            sheetState = rememberModalBottomSheetState(),
                            currentBalance = patient.balance,
                            isArabic = isArabic,
                            onDismissRequest = { showPaymentSheet = false },
                            onSavePayment = { amount, method, note ->
                                viewModel.addPayment(member.clinicId, patient.id, amount, method, note, member.uid)
                                showPaymentSheet = false
                            }
                        )
                    }

                    receiptEntry?.let { entry ->
                        ReceiptSheet(
                            sheetState = rememberModalBottomSheetState(),
                            entry = entry,
                            patientName = patient.fullName,
                            patientFileCode = patient.fileCode.orEmpty(),
                            clinicName = member.clinicId,
                            isArabic = isArabic,
                            onDismissRequest = { receiptEntry = null }
                        )
                    }

                    if (showAlreadyOpenDialog) {
                        AlreadyOpenDialog(
                            existingProcedureId = pendingAlreadyOpenProcId,
                            isArabic = isArabic,
                            onContinueExisting = {
                                val existing = procedures.firstOrNull { it.id == pendingAlreadyOpenProcId }
                                showAlreadyOpenDialog = false
                                pendingAlreadyOpenProcId = null
                                existing?.let { continueOrDecide(it, executionViewModel, member, patient, effectiveRole, context,
                                    onOpenProcedure = { selectedProcedure = it },
                                    onShowStaleDialog = { stale, proc -> pendingStaleSession = stale; pendingStaleProcedure = proc },
                                    onShowSnackbar = onShowSnackbarMessage) }
                            },
                            onDismiss = { showAlreadyOpenDialog = false; pendingAlreadyOpenProcId = null }
                        )
                    }
                    if (pendingStaleSession != null && pendingStaleProcedure != null) {
                        val stale = pendingStaleSession!!
                        val proc = pendingStaleProcedure!!
                        StaleSessionDecision(
                            staleSession = stale,
                            procedure = proc,
                            isArabic = isArabic,
                            onFinishAndContinue = {
                                executionViewModel.finishStaleDraftAndContinue(member.clinicId, patient.id, stale, proc, member.uid, effectiveRole)
                                pendingStaleSession = null; pendingStaleProcedure = null; selectedProcedure = proc
                            },
                            onOpenOld = { pendingStaleSession = null; pendingStaleProcedure = null; selectedProcedure = proc },
                            onDismiss = { pendingStaleSession = null; pendingStaleProcedure = null }
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    // Confirmation dialog for Archive / Restore
    if (state.isConfirmArchiveOpen && patient != null) {
        AlertDialog(
            onDismissRequest = { viewModel.closeArchiveDialog() },
            title = { Text(stringResource(R.string.archive_confirm_title)) },
            text = { Text(stringResource(R.string.archive_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val isArchiving = patient.status == PatientStatus.ACTIVE
                        viewModel.confirmArchiveToggle(member.clinicId) { isArchived ->
                            val msgRes = if (isArchived) R.string.patient_archived else R.string.patient_restored
                            onShowSnackbarMessage(context.getString(msgRes))
                        }
                    }
                ) {
                    Text(stringResource(R.string.archive_patient), color = AoTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeArchiveDialog() }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeethTabContent(
    patient: Patient,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    onShowSnackbarMessage: (String) -> Unit,
    onShowAlreadyOpenDialog: (String?) -> Unit,
    onStartedProcedure: (String?) -> Unit,
    onContinueProcedure: (Procedure) -> Unit,
    onResumeProcedure: (Procedure) -> Unit,
    onOpenProcedure: (Procedure) -> Unit,
    onNavigateToPlanTab: () -> Unit,
    onNavigateToVisitTab: () -> Unit,
    chartViewModel: com.aoclinic.app.feature.chart.ToothChartViewModel = koinViewModel(),
    priceRepository: com.aoclinic.app.domain.repository.PriceRepository = koinInject(),
    themePreferences: com.aoclinic.app.core.ui.theme.ThemePreferences = koinInject()
) {
    val context = LocalContext.current
    val selectionState by chartViewModel.selectionState.collectAsState()
    val viewMode by chartViewModel.viewMode.collectAsState()
    val keepPrimary by chartViewModel.keepPrimary.collectAsState()
    val overrides by chartViewModel.effectiveOverrides.collectAsState()
    val visuals by chartViewModel.visuals.collectAsState()
    val rawFindings by chartViewModel.rawFindings.collectAsState()
    val demoVisuals by chartViewModel.demoVisuals.collectAsState()
    val highlightedTeeth by chartViewModel.highlightedTeeth.collectAsState()
    val priceRows by priceRepository.rows.collectAsState()
    val planItems by chartViewModel.planItems.collectAsState()
    val notation by themePreferences.toothNotation.collectAsState(initial = com.aoclinic.app.domain.model.ToothNotation.PALMER)

    val currentAge = patient.currentAgeYears()
    var isStarting by remember { mutableStateOf(false) }
    val isArabic = remember { Locale.getDefault().language == "ar" }

    val showPermanent = com.aoclinic.app.domain.model.ToothDentitionRules.showPermanent(currentAge)
    val showPrimary = com.aoclinic.app.domain.model.ToothDentitionRules.showPrimary(currentAge, keepPrimary)
    val selectableTeeth = remember(currentAge, overrides, visuals, showPermanent, showPrimary) {
        com.aoclinic.app.domain.model.SelectableTeeth.compute(currentAge, overrides, visuals, showPermanent, showPrimary)
    }

    var showAddFindingSheet by remember { mutableStateOf(false) }
    var showAddToPlanSheet by remember { mutableStateOf(false) }
    var showStartFromChartSheet by remember { mutableStateOf(false) }
    var pendingChartStarts by remember { mutableStateOf<List<com.aoclinic.app.domain.model.PlanItemDraft>>(emptyList()) }
    var showChartPriceConfirmation by remember { mutableStateOf(false) }
    val executionViewModel: ExecutionViewModel = koinViewModel()
    val planItemsForStart by chartViewModel.planItems.collectAsState()
    val chartProcedures by executionViewModel.procedures.collectAsState()

    LaunchedEffect(patient.id, currentAge, member.clinicId) {
        chartViewModel.initForPatient(member.clinicId, patient.id, currentAge)
    }
    LaunchedEffect(patient.id, member.clinicId) {
        executionViewModel.initForPatient(member.clinicId, patient.id)
    }

    LaunchedEffect(highlightedTeeth) {
        if (highlightedTeeth.isNotEmpty()) {
            chartViewModel.onSelectionChange(selectionState.copy(selected = highlightedTeeth))
            chartViewModel.clearHighlight()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Tooth Chart
        com.aoclinic.app.feature.chart.ToothChart(
            visuals = visuals,
            selection = selectionState,
            onSelectionChange = chartViewModel::onSelectionChange,
            notation = notation,
            ageYears = currentAge,
            view = viewMode,
            onViewChange = chartViewModel::onViewChange,
            keepPrimary = keepPrimary,
            onKeepPrimaryChange = chartViewModel::onKeepPrimaryChange,
            overrides = overrides,
            onOverridesChange = chartViewModel::onOverridesChange,
            modifier = Modifier.fillMaxWidth()
        )

        // Selection & Action Card
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectionState.selected.isEmpty()) {
                    Text(
                        text = stringResource(R.string.chart_coming_next),
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )
                } else {
                    val scopeWords = remember(selectionState.selected, selectableTeeth, notation, isArabic) {
                        val countPart = context.resources.getQuantityString(R.plurals.selection_count, selectionState.selected.size, selectionState.selected.size)
                        val formatPart = ToothSelectionFormatter.formatSelection(selectionState.selected, selectableTeeth.all, notation, context)
                        "$countPart - $formatPart"
                    }

                    Text(
                        text = scopeWords,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )

                    val detectedScope = remember(selectionState.selected, selectableTeeth) {
                        com.aoclinic.app.domain.model.ToothScopeDetector.detect(selectionState.selected, selectableTeeth.byRow)
                    }

                    val matchingPlanItems = remember(planItems, selectionState.selected, detectedScope) {
                        if (selectionState.selected.isEmpty()) emptyList()
                        else planItems.filter { item ->
                            if (item.status == com.aoclinic.app.domain.model.PlanItemStatus.CANCELLED) return@filter false
                            if (item.teeth.isNotEmpty()) {
                                item.teeth.any { t -> t in selectionState.selected }
                            } else {
                                when (detectedScope) {
                                    is com.aoclinic.app.domain.model.SelectionScope.FullMouth -> true
                                    is com.aoclinic.app.domain.model.SelectionScope.Arch -> {
                                        val isUpper = detectedScope.isUpper
                                        val targetArch = if (isUpper) "UPPER" else "LOWER"
                                        item.scope == com.aoclinic.app.domain.model.FindingScope.FULL_MOUTH ||
                                            (item.scope == com.aoclinic.app.domain.model.FindingScope.ARCH && item.arch == targetArch)
                                    }
                                    is com.aoclinic.app.domain.model.SelectionScope.Quadrant -> {
                                        item.scope == com.aoclinic.app.domain.model.FindingScope.FULL_MOUTH ||
                                            item.quadrant == detectedScope.q
                                    }
                                    is com.aoclinic.app.domain.model.SelectionScope.Teeth -> false
                                }
                            }
                        }
                    }

                    val matchingOpenProcedures = chartProcedures.filter { procedure ->
                        (procedure.status == com.aoclinic.app.domain.model.ProcedureStatus.IN_PROGRESS || procedure.status == com.aoclinic.app.domain.model.ProcedureStatus.ON_HOLD) &&
                            (procedure.teeth.any { it in selectionState.selected } || procedure.scope == com.aoclinic.app.domain.model.FindingScope.FULL_MOUTH ||
                                (detectedScope is com.aoclinic.app.domain.model.SelectionScope.Arch && procedure.arch == if (detectedScope.isUpper) "UPPER" else "LOWER") ||
                                (detectedScope is com.aoclinic.app.domain.model.SelectionScope.Quadrant && procedure.quadrant == detectedScope.q))
                    }
                    if (matchingOpenProcedures.isNotEmpty()) {
                        HorizontalDivider(color = AoTheme.colors.divider)
                        Text(text = stringResource(R.string.visit_open_procedures), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                        matchingOpenProcedures.forEach { procedure ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = com.aoclinic.app.domain.model.ProcedureLabelFormatter.formatProcedure(procedure, notation, isArabic),
                                    modifier = Modifier.weight(1f), fontSize = 12.sp, color = AoTheme.colors.ink
                                )
                                AoButton(
                                    text = stringResource(if (procedure.status == com.aoclinic.app.domain.model.ProcedureStatus.ON_HOLD) R.string.procedure_resume else R.string.visit_continue),
                                    onClick = {
                                        if (procedure.status == com.aoclinic.app.domain.model.ProcedureStatus.ON_HOLD) {
                                            onResumeProcedure(procedure)
                                        } else {
                                            onContinueProcedure(procedure)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (matchingPlanItems.isNotEmpty()) {
                        HorizontalDivider(color = AoTheme.colors.divider)
                        Text(
                            text = stringResource(R.string.plan_for_selection),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            matchingPlanItems.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            chartViewModel.setHighlightedTeeth(item.teeth.toSet())
                                            onNavigateToPlanTab()
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val toothLabel = if (item.teeth.isEmpty()) {
                                        when (item.scope) {
                                            com.aoclinic.app.domain.model.FindingScope.FULL_MOUTH -> stringResource(R.string.selection_scope_full)
                                            com.aoclinic.app.domain.model.FindingScope.ARCH -> if (item.arch == "UPPER") stringResource(R.string.selection_scope_arch_upper) else stringResource(R.string.selection_scope_arch_lower)
                                            com.aoclinic.app.domain.model.FindingScope.QUADRANT -> stringResource(R.string.selection_scope_quadrant, item.quadrant ?: 1)
                                            else -> ""
                                        }
                                    } else {
                                        item.teeth.joinToString(", ") { com.aoclinic.app.domain.model.ToothNumbering.display(it, notation) }
                                    }

                                    val family = remember(item.familyId) { com.aoclinic.app.domain.model.PriceCatalog.familyById(item.familyId) }
                                    val familyName = family?.name?.forLocale(isArabic) ?: item.familyId
                                    val selValues = item.selections.values.filter { it.isNotBlank() }
                                    val dimText = if (selValues.isNotEmpty()) " (${selValues.joinToString(", ")})" else ""

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$toothLabel · $familyName$dimText",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AoTheme.colors.ink
                                        )
                                    if (effectiveRole != ClinicRole.DOCTOR) {
                                        val priceText = if (item.priceAmount != null) "${item.priceAmount.toInt()} EGP" else stringResource(R.string.plan_no_price)
                                        Text(text = priceText, fontSize = 12.sp, color = AoTheme.colors.primary, fontWeight = FontWeight.Bold)
                                    }
                                    }

                                    val (statusRes, tone) = when (item.status) {
                                        com.aoclinic.app.domain.model.PlanItemStatus.PROPOSED -> R.string.plan_status_proposed to com.aoclinic.app.core.ui.components.AoPillTone.Warning
                                        com.aoclinic.app.domain.model.PlanItemStatus.ACCEPTED -> R.string.plan_status_accepted to com.aoclinic.app.core.ui.components.AoPillTone.Success
                                        com.aoclinic.app.domain.model.PlanItemStatus.DECLINED -> R.string.plan_status_declined to com.aoclinic.app.core.ui.components.AoPillTone.Neutral
                                        com.aoclinic.app.domain.model.PlanItemStatus.DEFERRED -> R.string.plan_status_deferred to com.aoclinic.app.core.ui.components.AoPillTone.Info
                                        com.aoclinic.app.domain.model.PlanItemStatus.IN_PROGRESS -> R.string.plan_status_in_progress to com.aoclinic.app.core.ui.components.AoPillTone.Info
                                        com.aoclinic.app.domain.model.PlanItemStatus.COMPLETED -> R.string.plan_status_completed to com.aoclinic.app.core.ui.components.AoPillTone.Success
                                        com.aoclinic.app.domain.model.PlanItemStatus.CANCELLED -> R.string.plan_status_cancelled to com.aoclinic.app.core.ui.components.AoPillTone.Neutral
                                    }
                                    com.aoclinic.app.core.ui.components.AoPill(text = stringResource(statusRes), tone = tone)
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.chart_coming_next),
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )

                    val canEditPlan = effectiveRole == ClinicRole.OWNER || effectiveRole == ClinicRole.DOCTOR
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AoButton(
                            text = stringResource(R.string.start_procedure),
                            onClick = { showStartFromChartSheet = true },
                            enabled = canEditPlan && selectionState.selected.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                        AoButton(
                            text = stringResource(R.string.add_finding),
                            onClick = { showAddFindingSheet = true },
                            enabled = canEditPlan,
                            style = AoButtonStyle.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AoButton(
                            text = stringResource(R.string.plan_add),
                            onClick = { showAddToPlanSheet = true },
                            enabled = canEditPlan,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (effectiveRole == ClinicRole.ASSISTANT) {
                        Text(
                            text = stringResource(R.string.plan_clinician_only),
                            fontSize = 11.sp,
                            color = AoTheme.colors.muted
                        )
                    }
                }

                // DEBUG TOOL - demo data, memory only
                if (BuildConfig.DEBUG) {
                    TextButton(
                        onClick = {
                            if (demoVisuals.isEmpty()) chartViewModel.fillDemoData() else chartViewModel.clearDemoData()
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = if (demoVisuals.isEmpty()) stringResource(R.string.chart_demo_fill) else "Clear demo data",
                            fontSize = 12.sp,
                            color = AoTheme.colors.primary
                        )
                    }
                }
            }
        }

        // Findings List Card
        FindingsCard(
            findings = rawFindings,
            planItems = planItems,
            effectiveRole = effectiveRole,
            notation = notation,
            isArabic = isArabic,
            onSelectTooth = { fdi ->
                chartViewModel.onSelectionChange(selectionState.copy(selected = setOf(fdi)))
            },
            onUpdateNote = { findingId, newNote ->
                chartViewModel.updateNote(member.clinicId, patient.id, findingId, newNote, member.uid)
            },
            onResolveFinding = { findingId, reason ->
                chartViewModel.resolveFinding(member.clinicId, patient.id, findingId, reason, member.uid)
            },
            onCancelFinding = { findingId ->
                chartViewModel.cancelFinding(member.clinicId, patient.id, findingId, member.uid)
            },
            onCancelBatchFinding = { findingIds ->
                chartViewModel.cancelBatchFinding(member.clinicId, patient.id, findingIds, member.uid)
            },
            onSetPlanDismissed = { findingId, dismissed ->
                chartViewModel.setPlanDismissed(member.clinicId, patient.id, findingId, dismissed, member.uid)
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (showAddFindingSheet) {
            val sheetState = rememberModalBottomSheetState()
            AddFindingSheet(
                sheetState = sheetState,
                selection = selectionState,
                selectableTeeth = selectableTeeth,
                notation = notation,
                isArabic = isArabic,
                onDismissRequest = { showAddFindingSheet = false },
                onSaveFindings = { requests ->
                    chartViewModel.addFindings(member.clinicId, patient.id, requests, member.uid)
                    showAddFindingSheet = false
                    onShowSnackbarMessage(context.getString(R.string.finding_saved))
                }
            )
        }

        if (showAddToPlanSheet) {
            val sheetState = rememberModalBottomSheetState()
            AddToPlanSheet(
                sheetState = sheetState,
                selection = selectionState,
                selectableTeeth = selectableTeeth,
                existingPlanItems = planItems,
                findings = rawFindings,
                patientAgeYears = currentAge,
                notation = notation,
                isArabic = isArabic,
                priceRows = priceRows,
                onDismissRequest = { showAddToPlanSheet = false },
                onAddItems = { drafts ->
                    chartViewModel.addPlanItems(member.clinicId, patient.id, drafts, member.uid, context.getString(R.string.plan_default_title))
                    showAddToPlanSheet = false
                    onShowSnackbarMessage(context.getString(R.string.plan_added))
                }
            )
        }

        if (showStartFromChartSheet) {
            val sheetState = rememberModalBottomSheetState()
            AddToPlanSheet(
                sheetState = sheetState,
                selection = selectionState,
                selectableTeeth = selectableTeeth,
                existingPlanItems = planItems,
                findings = rawFindings,
                patientAgeYears = currentAge,
                notation = notation,
                isArabic = isArabic,
                priceRows = priceRows,
                onDismissRequest = { showStartFromChartSheet = false },
                onAddItems = {},
                isStartNow = true,
                onStartNow = { drafts ->
                    pendingChartStarts = drafts
                    showStartFromChartSheet = false
                    showChartPriceConfirmation = true
                }
            )
        }

        if (showChartPriceConfirmation && pendingChartStarts.isNotEmpty()) {
            val totalPrice = pendingChartStarts.sumOf { it.priceAmount ?: it.manualPrice ?: 0.0 }
            val label = pendingChartStarts.joinToString("; ") { draft ->
                val family = com.aoclinic.app.domain.model.PriceCatalog.familyById(draft.familyId)
                val famName = family?.name?.forLocale(isArabic) ?: draft.familyId
                "$famName · ${draft.teeth.joinToString(", ")}"
            }
            ProcedureStartSheet(
                sheetState = rememberModalBottomSheetState(),
                procedureLabel = label,
                listPrice = totalPrice,
                effectiveRole = effectiveRole,
                isArabic = isArabic,
                onDismissRequest = { showChartPriceConfirmation = false; pendingChartStarts = emptyList() },
                onConfirm = { discount, reason ->
                    if (!isStarting) {
                        isStarting = true
                        val requestedCount = pendingChartStarts.size
                        val outcome = executionViewModel.startAdHoc(member.clinicId, patient.id, pendingChartStarts, member.uid, effectiveRole, discount, reason, context.getString(R.string.plan_default_title))
                        isStarting = false
                        showChartPriceConfirmation = false
                        pendingChartStarts = emptyList()
                        handleStartOutcome(
                            outcome = outcome,
                            context = context,
                            onShowSnackbar = onShowSnackbarMessage,
                            onStarted = { ids ->
                                onStartedProcedure(ids.firstOrNull())
                                val skipped = requestedCount - ids.size
                                if (skipped > 0) onShowSnackbarMessage(context.getString(R.string.skipped_count, skipped))
                            },
                            onAlreadyOpen = onShowAlreadyOpenDialog
                        )
                    }
                }
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun TreatmentPlanTabContent(
    patient: Patient,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    onShowSnackbarMessage: (String) -> Unit,
    onShowStaleDialog: (Session, Procedure) -> Unit,
    onShowAlreadyOpenDialog: (String?) -> Unit,
    onStartedProcedure: (String?) -> Unit,
    onOpenProcedure: (Procedure) -> Unit,
    onNavigateToTeethTabWithHighlight: (Set<Int>) -> Unit,
    onNavigateToVisitTab: () -> Unit,
    chartViewModel: com.aoclinic.app.feature.chart.ToothChartViewModel = koinViewModel(),
    executionViewModel: ExecutionViewModel = koinViewModel(),
    priceRepository: com.aoclinic.app.domain.repository.PriceRepository = koinInject(),
    themePreferences: com.aoclinic.app.core.ui.theme.ThemePreferences = koinInject()
) {
    val context = LocalContext.current
    val items by chartViewModel.planItems.collectAsState()
    val findings by chartViewModel.rawFindings.collectAsState()
    val priceRows by priceRepository.rows.collectAsState()
    val currentAge = patient.currentAgeYears()
    val planContext = remember(currentAge, findings, items) {
        com.aoclinic.app.domain.model.PlanContext.build(currentAge, findings, items, emptySet())
    }
    val notation by themePreferences.toothNotation.collectAsState(initial = com.aoclinic.app.domain.model.ToothNotation.PALMER)
    val isArabic = remember { Locale.getDefault().language == "ar" }
    var pendingPlanStart by remember { mutableStateOf<PlanItem?>(null) }
    var isStarting by remember { mutableStateOf(false) }
    val knownProcedures by executionViewModel.procedures.collectAsState()

    TreatmentPlanTab(
        items = items,
        procedures = knownProcedures,
        findings = findings,
        priceRows = priceRows,
        planContext = planContext,
        patientAgeYears = currentAge,
        effectiveRole = effectiveRole,
        notation = notation,
        isArabic = isArabic,
        onNavigateToTeethTabWithHighlight = onNavigateToTeethTabWithHighlight,
        onSetStatus = { itemId, status, reason ->
            chartViewModel.setPlanItemStatus(member.clinicId, patient.id, itemId, status, reason, member.uid)
        },
        onSetStatusBatch = { itemIds, status, reason ->
            chartViewModel.setPlanItemStatusBatch(member.clinicId, patient.id, itemIds, status, reason, member.uid)
        },
        onSetManualPrice = { itemId, amount, reason ->
            chartViewModel.setPlanItemManualPrice(member.clinicId, patient.id, itemId, amount, reason, member.uid)
        },
        onUpdateNote = { itemId, note ->
            chartViewModel.updatePlanItemNote(member.clinicId, patient.id, itemId, note, member.uid)
        },
        onAddDrafts = { drafts ->
            chartViewModel.addPlanItems(member.clinicId, patient.id, drafts, member.uid, context.getString(R.string.plan_default_title))
        },
        onSetPlanDismissedBatch = { findingIds, dismissed ->
            chartViewModel.setPlanDismissedBatch(member.clinicId, patient.id, findingIds, dismissed, member.uid)
        },
        onStartProcedureFromPlan = { item ->
            if (item.status == com.aoclinic.app.domain.model.PlanItemStatus.IN_PROGRESS) {
                val procedure = knownProcedures.firstOrNull { it.planItemId == item.id }
                if (procedure != null) {
                    continueOrDecide(procedure, executionViewModel, member, patient, effectiveRole, context,
                        onOpenProcedure = onOpenProcedure,
                        onShowStaleDialog = onShowStaleDialog,
                        onShowSnackbar = onShowSnackbarMessage)
                }
            } else {
                val gate = com.aoclinic.app.domain.model.StartGate.check(knownProcedures, emptySet(), com.aoclinic.app.domain.model.ProcedureKey.fromPlanItem(item))
                if (gate is com.aoclinic.app.domain.model.StartGateCheck.AlreadyOpen) {
                    onShowAlreadyOpenDialog(gate.existingProcedureId)
                } else pendingPlanStart = item
            }
        },
        onShowSnackbarMessage = onShowSnackbarMessage,
        modifier = Modifier.fillMaxWidth()
    )
    pendingPlanStart?.let { item ->
        ProcedureStartSheet(
            sheetState = rememberModalBottomSheetState(),
            procedureLabel = com.aoclinic.app.domain.model.ProcedureLabelFormatter.formatPlanItem(item, notation, isArabic),
            listPrice = item.priceAmount ?: 0.0,
            effectiveRole = effectiveRole,
            isArabic = isArabic,
            onDismissRequest = { pendingPlanStart = null },
            onConfirm = { discount, reason ->
                if (isStarting) return@ProcedureStartSheet
                isStarting = true
                val outcome = executionViewModel.startProcedureFromPlanItem(member.clinicId, patient.id, item, member.uid, effectiveRole, discount, reason)
                isStarting = false
                pendingPlanStart = null
                handleStartOutcome(outcome, context, onShowSnackbarMessage,
                        onStarted = { ids -> onStartedProcedure(ids.firstOrNull()) },
                    onAlreadyOpen = onShowAlreadyOpenDialog)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitTabContent(
    patient: Patient,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    onShowSnackbarMessage: (String) -> Unit,
    onShowStaleDialog: (Session, Procedure) -> Unit = { _, _ -> },
    onShowAlreadyOpenDialog: (String?) -> Unit = {},
    chartViewModel: com.aoclinic.app.feature.chart.ToothChartViewModel = koinViewModel(),
    executionViewModel: ExecutionViewModel = koinViewModel(),
    priceRepository: com.aoclinic.app.domain.repository.PriceRepository = koinInject(),
    themePreferences: com.aoclinic.app.core.ui.theme.ThemePreferences = koinInject()
) {
    val context = LocalContext.current
    val visits by executionViewModel.visits.collectAsState()
    val procedures by executionViewModel.procedures.collectAsState()
    val sessions by executionViewModel.sessions.collectAsState()
    val planItems by chartViewModel.planItems.collectAsState()
    val findings by chartViewModel.rawFindings.collectAsState()
    val priceRows by priceRepository.rows.collectAsState()

    val currentAge = patient.currentAgeYears()
    val notation by themePreferences.toothNotation.collectAsState(initial = com.aoclinic.app.domain.model.ToothNotation.PALMER)
    val isArabic = remember { Locale.getDefault().language == "ar" }

    var selectedProcedure by remember { mutableStateOf<Procedure?>(null) }
    var pendingStartProcedureId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(procedures, pendingStartProcedureId) {
        pendingStartProcedureId?.let { id -> procedures.firstOrNull { it.id == id }?.let { selectedProcedure = it; pendingStartProcedureId = null } }
    }
    var selectedVisit by remember { mutableStateOf<Visit?>(null) }
    var pendingVisitPlanItem by remember { mutableStateOf<PlanItem?>(null) }
    var pendingVisitDrafts by remember { mutableStateOf<List<com.aoclinic.app.domain.model.PlanItemDraft>>(emptyList()) }
    var pendingProcedureId by remember { mutableStateOf<String?>(null) }
    var showStartNowSheet by remember { mutableStateOf(false) }

    val selectionState by chartViewModel.selectionState.collectAsState()
    val showPermanent = com.aoclinic.app.domain.model.ToothDentitionRules.showPermanent(currentAge)
    val showPrimary = com.aoclinic.app.domain.model.ToothDentitionRules.showPrimary(currentAge, true)
    val selectableTeeth = remember(currentAge, showPermanent, showPrimary) {
        com.aoclinic.app.domain.model.SelectableTeeth.compute(currentAge, emptySet(), emptyMap(), showPermanent, showPrimary)
    }

    LaunchedEffect(patient.id, member.clinicId) {
        chartViewModel.initForPatient(member.clinicId, patient.id, currentAge)
        executionViewModel.initForPatient(member.clinicId, patient.id)
    }

    LaunchedEffect(procedures, pendingProcedureId) {
        pendingProcedureId?.let { id ->
            procedures.firstOrNull { it.id == id }?.let { selectedProcedure = it; pendingProcedureId = null }
        }
    }

    if (selectedVisit != null) {
        VisitDetailScreen(
            visit = selectedVisit!!,
            procedures = procedures,
            sessions = sessions,
            notation = notation,
            isArabic = isArabic,
            onBack = { selectedVisit = null },
            modifier = Modifier.fillMaxWidth()
        )
    } else if (selectedProcedure != null) {
        val proc = selectedProcedure!!
        val procSessions = sessions.filter { it.procedureId == proc.id }
        val procPlanItem = planItems.firstOrNull { it.id == proc.planItemId }

        ProcedureScreen(
            procedure = proc,
            sessions = procSessions,
            planItem = procPlanItem,
            findings = findings,
            effectiveRole = effectiveRole,
            notation = notation,
            isArabic = isArabic,
            sessionDraftController = executionViewModel.sessionDraftController,
            onBack = { selectedProcedure = null },
            onAddSession = {
                executionViewModel.addSession(member.clinicId, patient.id, proc, member.uid, effectiveRole)
            },
            onFlushSessionDraft = { sess ->
                executionViewModel.flushSessionDraft(sess)
            },
            onFinishSession = { sess ->
                executionViewModel.finishSession(member.clinicId, patient.id, sess, member.uid)
            },
            onHoldProcedure = { reason ->
                executionViewModel.holdProcedure(member.clinicId, patient.id, proc.id, reason, member.uid)
            },
            onResumeProcedure = {
                executionViewModel.resumeProcedure(member.clinicId, patient.id, proc.id, member.uid)
            },
            onCompleteProcedure = { procedure, item, lastDraftSession ->
                executionViewModel.completeProcedure(member.clinicId, patient.id, procedure, item, lastDraftSession, member.uid)
            },
            onCancelProcedure = { reason ->
                executionViewModel.cancelProcedure(member.clinicId, patient.id, proc, reason, member.uid)
            },
            onApplyDiagnosisUpdates = { resolveIds, newFindings ->
                chartViewModel.findingRepository.applyDiagnosisUpdates(member.clinicId, patient.id, resolveIds, newFindings, member.uid)
            },
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        VisitTab(
            visits = visits,
            procedures = procedures,
            sessions = sessions,
            planItems = planItems,
            effectiveRole = effectiveRole,
            notation = notation,
            isArabic = isArabic,
            onStartVisit = { chiefComplaint ->
                executionViewModel.startVisit(member.clinicId, patient.id, member.uid, chiefComplaint)
            },
            onCloseVisit = { visit, nextStep, note ->
                executionViewModel.closeVisit(member.clinicId, patient.id, visit, nextStep, note, member.uid)
            },
            onUpdateChiefComplaint = { visitId, complaint ->
                executionViewModel.updateChiefComplaint(member.clinicId, patient.id, visitId, complaint, member.uid)
            },
            onStartProcedureFromPlan = { item ->
                pendingVisitPlanItem = item
            },
            onStartAdHocProcedure = {
                showStartNowSheet = true
            },
            onSelectProcedure = { proc ->
                selectedProcedure = proc
            },
            onContinueProcedure = { proc ->
                continueOrDecide(
                    procedure = proc,
                    executionViewModel = executionViewModel,
                    member = member,
                    patient = patient,
                    effectiveRole = effectiveRole,
                    context = context,
                    onOpenProcedure = { selectedProcedure = it },
                    onShowStaleDialog = onShowStaleDialog,
                    onShowSnackbar = onShowSnackbarMessage
                )
            },
            onResumeProcedure = { proc ->
                executionViewModel.resumeProcedure(member.clinicId, patient.id, proc.id, member.uid)
                continueOrDecide(
                    procedure = proc,
                    executionViewModel = executionViewModel,
                    member = member,
                    patient = patient,
                    effectiveRole = effectiveRole,
                    context = context,
                    onOpenProcedure = { selectedProcedure = it },
                    onShowStaleDialog = onShowStaleDialog,
                    onShowSnackbar = onShowSnackbarMessage
                )
            },
            onSelectVisit = { selectedVisit = it },
            modifier = Modifier.fillMaxWidth()
        )
    }

    var isStarting by remember { mutableStateOf(false) }

    if (showStartNowSheet) {
        val sheetState = rememberModalBottomSheetState()
        AddToPlanSheet(
            sheetState = sheetState,
            selection = selectionState,
            selectableTeeth = selectableTeeth,
            existingPlanItems = planItems,
            findings = findings,
            patientAgeYears = currentAge,
            notation = notation,
            isArabic = isArabic,
            priceRows = priceRows,
            onDismissRequest = { showStartNowSheet = false },
            onAddItems = {},
            isStartNow = true,
            onStartNow = { drafts ->
                pendingVisitDrafts = drafts
                showStartNowSheet = false
            }
        )
    }

    pendingVisitPlanItem?.let { item ->
        ProcedureStartSheet(
            sheetState = rememberModalBottomSheetState(),
            procedureLabel = com.aoclinic.app.domain.model.ProcedureLabelFormatter.formatPlanItem(item, notation, isArabic),
            listPrice = item.priceAmount ?: 0.0,
            effectiveRole = effectiveRole,
            isArabic = isArabic,
            onDismissRequest = { pendingVisitPlanItem = null },
            onConfirm = { discount, reason ->
                if (!isStarting) {
                    isStarting = true
                    val outcome = executionViewModel.startProcedureFromPlanItem(member.clinicId, patient.id, item, member.uid, effectiveRole, discount, reason)
                    isStarting = false
                    pendingVisitPlanItem = null
                    handleStartOutcome(
                        outcome = outcome,
                        context = context,
                        onShowSnackbar = onShowSnackbarMessage,
                                    onStarted = { ids -> pendingStartProcedureId = ids.firstOrNull() },
                        onAlreadyOpen = onShowAlreadyOpenDialog
                    )
                }
            }
        )
    }
    if (pendingVisitDrafts.isNotEmpty()) {
        val totalPrice = pendingVisitDrafts.sumOf { it.priceAmount ?: it.manualPrice ?: 0.0 }
        val procedureLabel = pendingVisitDrafts.joinToString("; ") { draft ->
            com.aoclinic.app.domain.model.PriceCatalog.familyById(draft.familyId)?.name?.forLocale(isArabic) ?: draft.familyId
        }
        ProcedureStartSheet(
            sheetState = rememberModalBottomSheetState(),
            procedureLabel = procedureLabel,
            listPrice = totalPrice,
            effectiveRole = effectiveRole,
            isArabic = isArabic,
            onDismissRequest = { pendingVisitDrafts = emptyList() },
            onConfirm = { discount, reason ->
                if (!isStarting) {
                    isStarting = true
                    val requestedCount = pendingVisitDrafts.size
                    val outcome = executionViewModel.startAdHoc(member.clinicId, patient.id, pendingVisitDrafts, member.uid, effectiveRole, discount, reason, context.getString(R.string.plan_default_title))
                    isStarting = false
                    pendingVisitDrafts = emptyList()
                    handleStartOutcome(
                        outcome = outcome,
                        context = context,
                        onShowSnackbar = onShowSnackbarMessage,
                        onStarted = { ids ->
                            pendingStartProcedureId = ids.firstOrNull()
                            val skipped = requestedCount - ids.size
                            if (skipped > 0) onShowSnackbarMessage(context.getString(R.string.skipped_count, skipped))
                        },
                        onAlreadyOpen = onShowAlreadyOpenDialog
                    )
                }
            }
        )
    }
}

@Composable
private fun PatientHeaderCard(
    patient: Patient,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit
) {
    val currentAge = patient.currentAgeYears()
    val genderStr = if (patient.gender == PatientGender.MALE) {
        stringResource(R.string.patient_gender_male)
    } else {
        stringResource(R.string.patient_gender_female)
    }
    val ageStr = if (patient.shouldShowAgeMonths()) {
        stringResource(R.string.age_years_months_text, currentAge, patient.ageMonths ?: 0)
    } else {
        stringResource(R.string.age_years_text, currentAge)
    }

    AoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PatientAvatar(
                    gender = patient.gender,
                    ageYears = currentAge,
                    size = 72.dp
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = patient.fullName,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$genderStr • $ageStr",
                        fontSize = 13.sp,
                        color = AoTheme.colors.muted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (patient.fileCode != null) {
                            AoPill(text = patient.fileCode, tone = AoPillTone.Info)
                        } else {
                            AoPill(text = stringResource(R.string.code_pending), tone = AoPillTone.Warning)
                        }

                        if (patient.status == PatientStatus.ARCHIVED) {
                            AoPill(text = stringResource(R.string.archived_badge), tone = AoPillTone.Neutral)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AoButton(
                    text = stringResource(R.string.patient_call),
                    onClick = onCallClick,
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.weight(1f)
                )
                AoButton(
                    text = stringResource(R.string.patient_whatsapp),
                    onClick = onWhatsAppClick,
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PatientTabRow(
    selectedIndex: Int,
    effectiveRole: ClinicRole,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf(
        0 to stringResource(R.string.tab_today),
        1 to stringResource(R.string.tab_teeth),
        2 to stringResource(R.string.tab_treatment),
        3 to stringResource(R.string.tab_account),
        4 to stringResource(R.string.tab_file)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.filter { it.first != 3 || effectiveRole != ClinicRole.DOCTOR }.forEach { (index, label) ->
            val isSelected = index == selectedIndex
            val bg = if (isSelected) AoTheme.colors.primary else AoTheme.colors.surface
            val contentColor = if (isSelected) AoTheme.colors.onPrimary else AoTheme.colors.ink

            Box(
                modifier = Modifier
                    .clip(AoTheme.shapes.chip)
                    .background(bg)
                    .clickable { onTabSelected(index) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
fun OverviewTabContent(
    patient: Patient,
    patientsCache: List<Patient>,
    effectiveRole: ClinicRole,
    ledgerEntries: List<com.aoclinic.app.domain.model.LedgerEntry>,
    onNavigateToPatient: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Contact Card
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val ownerLabel = when (patient.phoneOwner) {
                    PhoneOwner.PATIENT -> stringResource(R.string.phone_owner_patient)
                    PhoneOwner.FATHER -> stringResource(R.string.phone_owner_father)
                    PhoneOwner.MOTHER -> stringResource(R.string.phone_owner_mother)
                    PhoneOwner.SPOUSE -> stringResource(R.string.phone_owner_spouse)
                    PhoneOwner.OTHER -> stringResource(R.string.phone_owner_other)
                }
                DetailRow(label = stringResource(R.string.patient_phone), value = "${patient.phone} ($ownerLabel)")

                if (!patient.phone2.isNullOrBlank()) {
                    DetailRow(label = stringResource(R.string.patient_phone2), value = patient.phone2)
                }

                if (patient.address.isNotBlank()) {
                    DetailRow(label = stringResource(R.string.patient_address), value = patient.address)
                }
            }
        }

        // 4. Family Card (Shown ONLY when familyId != null)
        if (!patient.familyId.isNullOrBlank()) {
            val familyMembers = patientsCache.filter { it.familyId == patient.familyId && it.id != patient.id }
            if (familyMembers.isNotEmpty()) {
                AoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.family_card_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        familyMembers.forEach { familyMember ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToPatient(familyMember.id) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PatientAvatar(
                                    gender = familyMember.gender,
                                    ageYears = familyMember.currentAgeYears(),
                                    size = 40.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = familyMember.fullName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AoTheme.colors.ink
                                    )
                                    val roleLabel = familyRoleLabel(familyMember.familyRole)
                                    if (roleLabel.isNotBlank()) {
                                        Text(
                                            text = roleLabel,
                                            fontSize = 12.sp,
                                            color = AoTheme.colors.muted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Notes Card (Shown ONLY when notes is not blank)
        if (!patient.notes.isNullOrBlank()) {
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.notes_card_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = patient.notes,
                        fontSize = 13.sp,
                        color = AoTheme.colors.ink
                    )
                }
            }
        }
    }
}

@Composable
fun DataTabContent(
    patient: Patient,
    state: PatientCenterUiState,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    viewModel: PatientCenterViewModel,
    onShowSnackbarMessage: (String) -> Unit
) {
    val context = LocalContext.current

    if (!state.isEditing) {
        // Read-only View
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailRow(label = stringResource(R.string.patient_full_name), value = patient.fullName)

                    val genderStr = if (patient.gender == PatientGender.MALE) stringResource(R.string.patient_gender_male) else stringResource(R.string.patient_gender_female)
                    DetailRow(label = stringResource(R.string.patient_gender), value = genderStr)

                    val currentAge = patient.currentAgeYears()
                    val ageVal = if (patient.shouldShowAgeMonths()) {
                        stringResource(R.string.age_years_months_text, currentAge, patient.ageMonths ?: 0)
                    } else {
                        stringResource(R.string.age_years_text, currentAge)
                    }
                    DetailRow(label = stringResource(R.string.patient_age), value = ageVal)

                    val ownerLabel = when (patient.phoneOwner) {
                        PhoneOwner.PATIENT -> stringResource(R.string.phone_owner_patient)
                        PhoneOwner.FATHER -> stringResource(R.string.phone_owner_father)
                        PhoneOwner.MOTHER -> stringResource(R.string.phone_owner_mother)
                        PhoneOwner.SPOUSE -> stringResource(R.string.phone_owner_spouse)
                        PhoneOwner.OTHER -> stringResource(R.string.phone_owner_other)
                    }
                    DetailRow(label = stringResource(R.string.patient_phone), value = "${patient.phone} ($ownerLabel)")

                    if (!patient.phone2.isNullOrBlank()) {
                        DetailRow(label = stringResource(R.string.patient_phone2), value = patient.phone2)
                    }

                    if (patient.address.isNotBlank()) {
                        DetailRow(label = stringResource(R.string.patient_address), value = patient.address)
                    }

                    if (!patient.source.isNullOrBlank()) {
                        DetailRow(label = stringResource(R.string.patient_source), value = patient.source)
                    }

                    if (!patient.notes.isNullOrBlank()) {
                        DetailRow(label = stringResource(R.string.patient_notes), value = patient.notes)
                    }

                    DetailRow(label = stringResource(R.string.file_code_label), value = patient.fileCode ?: stringResource(R.string.code_pending))

                    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault()) }
                    val formattedCreatedAt = remember(patient.createdAt) {
                        Instant.ofEpochMilli(patient.createdAt).atZone(ZoneId.systemDefault()).format(dateFormatter)
                    }
                    DetailRow(label = stringResource(R.string.registered_on), value = formattedCreatedAt)
                }
            }

            // Edit Button
            AoButton(
                text = stringResource(R.string.patient_edit),
                onClick = { viewModel.openEditMode() },
                style = AoButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth()
            )

            // Archive / Restore Button (OWNER only)
            if (effectiveRole == ClinicRole.OWNER) {
                HorizontalDivider(color = AoTheme.colors.divider)
                val archiveText = if (patient.status == PatientStatus.ACTIVE) {
                    stringResource(R.string.archive_patient)
                } else {
                    stringResource(R.string.restore_patient)
                }
                AoButton(
                    text = archiveText,
                    onClick = { viewModel.openArchiveDialog() },
                    style = AoButtonStyle.Danger,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    } else {
        // Edit Mode Form using PatientFormFields
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    DetailRow(
                        label = stringResource(R.string.file_code_label),
                        value = patient.fileCode ?: stringResource(R.string.code_pending)
                    )
                }
            }

            PatientFormFields(
                fullName = state.editFullName,
                onFullNameChange = viewModel::onFullNameChange,
                nameWarning = state.editNameWarning,
                gender = state.editGender,
                onGenderChange = viewModel::onGenderChange,
                ageYearsText = state.editAgeYearsText,
                onAgeYearsChange = viewModel::onAgeYearsChange,
                showMonthsField = state.showMonthsField,
                ageMonthsText = state.editAgeMonthsText,
                onAgeMonthsChange = viewModel::onAgeMonthsChange,
                phone = state.editPhone,
                onPhoneChange = viewModel::onPhoneChange,
                phoneOwner = state.editPhoneOwner,
                onPhoneOwnerChange = viewModel::onPhoneOwnerChange,
                showChildPhoneOwnerHint = state.showChildPhoneOwnerHint,
                duplicateWarningContent = null, // No duplicate warning in edit mode
                phone2 = state.editPhone2,
                onPhone2Change = viewModel::onPhone2Change,
                address = state.editAddress,
                onAddressChange = viewModel::onAddressChange,
                addressSuggestions = state.addressSuggestions,
                onAddressSuggestionSelected = viewModel::onAddressSuggestionSelected,
                source = state.editSource,
                onSourceChange = viewModel::onSourceChange,
                notes = state.editNotes,
                onNotesChange = viewModel::onNotesChange
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AoButton(
                    text = stringResource(R.string.patient_save),
                    onClick = {
                        viewModel.saveEdits(member.clinicId) {
                            onShowSnackbarMessage(context.getString(R.string.patient_updated))
                        }
                    },
                    enabled = state.canSaveEdit,
                    loading = state.isSaving,
                    modifier = Modifier.weight(1f)
                )

                AoButton(
                    text = stringResource(R.string.patient_cancel),
                    onClick = { viewModel.cancelEditMode() },
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AoTheme.colors.muted
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = AoTheme.colors.ink
        )
    }
}

@Composable
private fun familyRoleLabel(roleKey: String?): String {
    if (roleKey.isNullOrBlank()) return ""
    return when (roleKey.lowercase()) {
        "father", "الأب" -> stringResource(R.string.family_role_father)
        "mother", "الأم" -> stringResource(R.string.family_role_mother)
        "son", "الابن" -> stringResource(R.string.family_role_son)
        "daughter", "الابنة" -> stringResource(R.string.family_role_daughter)
        "husband", "الزوج" -> stringResource(R.string.family_role_husband)
        "wife", "الزوجة" -> stringResource(R.string.family_role_wife)
        "brother", "الأخ" -> stringResource(R.string.family_role_brother)
        "sister", "الأخت" -> stringResource(R.string.family_role_sister)
        "other", "آخر" -> stringResource(R.string.family_role_other)
        else -> roleKey
    }
}
