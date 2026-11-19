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
            val currentPatient = patient!!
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
                        text = currentPatient.fullName,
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
                        patient = currentPatient,
                        onCallClick = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${currentPatient.phone}"))
                            context.startActivity(intent)
                        },
                        onWhatsAppClick = {
                            val cleanPhone = currentPatient.phone.replace("+", "").replace(" ", "")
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
                    var receiptEntry by remember { mutableStateOf<com.aoclinic.app.domain.model.LedgerEntry?>(null) }

                    LaunchedEffect(currentPatient.id, member.clinicId) {
                        executionViewModel.initForPatient(member.clinicId, currentPatient.id)
                        if (effectiveRole == ClinicRole.OWNER || effectiveRole == ClinicRole.DOCTOR) {
                            executionViewModel.closeStaleVisits(member.clinicId, currentPatient.id, member.uid, effectiveRole)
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
                                executionViewModel.addSession(member.clinicId, currentPatient.id, proc, member.uid, effectiveRole)
                            },
                            onFlushSessionDraft = { sess ->
                                executionViewModel.flushSessionDraft(sess)
                            },
                            onFinishSession = { sess ->
                                executionViewModel.finishSession(member.clinicId, currentPatient.id, sess, member.uid)
                            },
                            onHoldProcedure = { reason ->
                                executionViewModel.holdProcedure(member.clinicId, currentPatient.id, proc.id, reason, member.uid)
                            },
                            onResumeProcedure = {
                                executionViewModel.resumeProcedure(member.clinicId, currentPatient.id, proc.id, member.uid)
                            },
                            onCompleteProcedure = { procedure, item, lastDraftSession ->
                                executionViewModel.completeProcedure(member.clinicId, currentPatient.id, procedure, item, lastDraftSession, member.uid)
                            },
                            onCancelProcedure = { reason ->
                                executionViewModel.cancelProcedure(member.clinicId, currentPatient.id, proc, reason, member.uid, notation, isArabic)
                            },
                            onApplyDiagnosisUpdates = { resolveIds, newFindings ->
                                chartViewModel.findingRepository.applyDiagnosisUpdates(member.clinicId, currentPatient.id, resolveIds, newFindings, member.uid)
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
                                    storedBalance = currentPatient.balance,
                                    effectiveRole = effectiveRole,
                                    notation = notation,
                                    isArabic = isArabic,
                                    onReceivePaymentClick = { showPaymentSheet = true },
                                    onSaveComplaint = { text ->
                                        executionViewModel.saveComplaint(member.clinicId, currentPatient.id, text, member.uid, effectiveRole)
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
                                            patient = currentPatient,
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
                                        executionViewModel.resumeProcedure(member.clinicId, currentPatient.id, proc.id, member.uid)
                                        continueOrDecide(
                                            procedure = proc,
                                            executionViewModel = executionViewModel,
                                            member = member,
                                            patient = currentPatient,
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
                                    patient = currentPatient,
                                    member = member,
                                    effectiveRole = effectiveRole,
                                    onShowSnackbarMessage = onShowSnackbarMessage,
                                    onShowStaleDialog = { stale, p ->
                                        pendingStaleSession = stale
                                        pendingStaleProcedure = p
                                    },
                                    onShowAlreadyOpenDialog = { existingId ->
                                        pendingAlreadyOpenProcId = existingId
                                        showAlreadyOpenDialog = true
                                    },
                                    onStartedProcedure = { procId ->
                                        pendingProcedureId = procId
                                    },
                                    onOpenProcedure = { proc ->
                                        selectedProcedure = proc
                                    },
                                    onNavigateToPlanTab = { viewModel.selectTab(2) }
                                )
                            }
                            2 -> {
                                TreatmentPlanTabContent(
                                    patient = currentPatient,
                                    member = member,
                                    effectiveRole = effectiveRole,
                                    onShowSnackbarMessage = onShowSnackbarMessage,
                                    onShowStaleDialog = { stale, p ->
                                        pendingStaleSession = stale
                                        pendingStaleProcedure = p
                                    },
                                    onShowAlreadyOpenDialog = { existingId ->
                                        pendingAlreadyOpenProcId = existingId
                                        showAlreadyOpenDialog = true
                                    },
                                    onStartedProcedure = { procId ->
                                        pendingProcedureId = procId
                                    },
                                    onOpenProcedure = { proc ->
                                        selectedProcedure = proc
                                    },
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
                                        storedBalance = currentPatient.balance,
                                        effectiveRole = effectiveRole,
                                        isArabic = isArabic,
                                        onReceivePaymentClick = { showPaymentSheet = true },
                                        onPaymentClick = { receiptEntry = it },
                                        onRecalculateBalance = { viewModel.recalculateBalance(member.clinicId, currentPatient.id, member.uid) }
                                    )
                                }
                            }
                            4 -> {
                                FileTab(
                                    patient = currentPatient,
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
                }
            }

            if (showAlreadyOpenDialog) {
                AlreadyOpenDialog(
                    existingProcedureId = pendingAlreadyOpenProcId,
                    isArabic = remember { Locale.getDefault().language == "ar" },
                    onContinueExisting = {
                        showAlreadyOpenDialog = false
                        val proc = executionViewModel.procedures.value.firstOrNull { it.id == pendingAlreadyOpenProcId }
                        if (proc != null && patient != null) {
                            continueOrDecide(
                                procedure = proc,
                                executionViewModel = executionViewModel,
                                member = member,
                                patient = patient!!,
                                effectiveRole = effectiveRole,
                                context = context,
                                onOpenProcedure = { },
                                onShowStaleDialog = { stale, p ->
                                    pendingStaleSession = stale
                                    pendingStaleProcedure = p
                                },
                                onShowSnackbar = onShowSnackbarMessage
                            )
                        }
                        pendingAlreadyOpenProcId = null
                    },
                    onDismiss = {
                        showAlreadyOpenDialog = false
                        pendingAlreadyOpenProcId = null
                    }
                )
            }

            if (pendingStaleSession != null && pendingStaleProcedure != null && patient != null) {
                StaleSessionDecision(
                    staleSession = pendingStaleSession!!,
                    procedure = pendingStaleProcedure!!,
                    isArabic = remember { Locale.getDefault().language == "ar" },
                    onFinishAndContinue = {
                        val stale = pendingStaleSession!!
                        val proc = pendingStaleProcedure!!
                        pendingStaleSession = null
                        pendingStaleProcedure = null
                        val newSessionId = executionViewModel.finishStaleDraftAndContinue(
                            clinicId = member.clinicId,
                            patientId = patient!!.id,
                            staleDraftSession = stale,
                            procedure = proc,
                            byUid = member.uid,
                            role = effectiveRole
                        )
                        if (newSessionId == null) {
                            onShowSnackbarMessage(context.getString(R.string.sync_issue_generic))
                        }
                    },
                    onOpenOld = {
                        pendingStaleSession = null
                        pendingStaleProcedure = null
                    },
                    onDismiss = {
                        pendingStaleSession = null
                        pendingStaleProcedure = null
                    }
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun TeethTabContent(
    patient: Patient,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    onShowSnackbarMessage: (String) -> Unit,
    onShowStaleDialog: (Session, Procedure) -> Unit,
    onShowAlreadyOpenDialog: (String?) -> Unit,
    onStartedProcedure: (String?) -> Unit,
    onOpenProcedure: (Procedure) -> Unit,
    onNavigateToPlanTab: () -> Unit,
    chartViewModel: com.aoclinic.app.feature.chart.ToothChartViewModel = koinViewModel(),
    executionViewModel: ExecutionViewModel = koinViewModel(),
    priceRepository: com.aoclinic.app.domain.repository.PriceRepository = koinInject(),
    themePreferences: com.aoclinic.app.core.ui.theme.ThemePreferences = koinInject()
) {
    val context = LocalContext.current
    val visuals by chartViewModel.visuals.collectAsState()
    val selectionState by chartViewModel.selectionState.collectAsState()
    val viewMode by chartViewModel.viewMode.collectAsState()
    val keepPrimary by chartViewModel.keepPrimary.collectAsState()
    val overrides by chartViewModel.effectiveOverrides.collectAsState()
    val rawFindings by chartViewModel.rawFindings.collectAsState()
    val demoVisuals by chartViewModel.demoVisuals.collectAsState()
    val highlightedTeeth by chartViewModel.highlightedTeeth.collectAsState()
    val priceRows by priceRepository.rows.collectAsState()
    val planItems by chartViewModel.planItems.collectAsState()
    val notation by themePreferences.toothNotation.collectAsState(initial = com.aoclinic.app.domain.model.ToothNotation.PALMER)

    val currentAge = patient.currentAgeYears()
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
    var isStarting by remember { mutableStateOf(false) }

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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AoButton(
                            text = stringResource(R.string.add_finding),
                            onClick = { showAddFindingSheet = true },
                            modifier = Modifier.weight(1f)
                        )
                        AoButton(
                            text = stringResource(R.string.plan_add),
                            onClick = { showAddToPlanSheet = true },
                            style = AoButtonStyle.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                        if (effectiveRole == ClinicRole.OWNER || effectiveRole == ClinicRole.DOCTOR) {
                            AoButton(
                                text = stringResource(R.string.start_procedure),
                                onClick = { showStartFromChartSheet = true },
                                style = AoButtonStyle.Secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val detectedScope = remember(selectionState.selected) {
                        com.aoclinic.app.domain.model.ToothScopeDetector.detect(selectionState.selected, emptyMap())
                    }

                    val matchingPlanItems = planItems.filter { item ->
                        item.status != com.aoclinic.app.domain.model.PlanItemStatus.CANCELLED &&
                            (item.teeth.any { it in selectionState.selected } || item.scope == com.aoclinic.app.domain.model.FindingScope.FULL_MOUTH ||
                                (detectedScope is com.aoclinic.app.domain.model.SelectionScope.Arch && item.arch == if (detectedScope.isUpper) "UPPER" else "LOWER") ||
                                (detectedScope is com.aoclinic.app.domain.model.SelectionScope.Quadrant && item.quadrant == detectedScope.q))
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
                                            executionViewModel.resumeProcedure(member.clinicId, patient.id, procedure.id, member.uid)
                                        }
                                        continueOrDecide(
                                            procedure = procedure,
                                            executionViewModel = executionViewModel,
                                            member = member,
                                            patient = patient,
                                            effectiveRole = effectiveRole,
                                            context = context,
                                            onOpenProcedure = onOpenProcedure,
                                            onShowStaleDialog = onShowStaleDialog,
                                            onShowSnackbar = onShowSnackbarMessage
                                        )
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
                        matchingPlanItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = com.aoclinic.app.domain.model.ProcedureLabelFormatter.formatPlanItem(item, notation, isArabic),
                                    modifier = Modifier.weight(1f),
                                    fontSize = 12.sp,
                                    color = AoTheme.colors.ink
                                )
                                AoButton(
                                    text = stringResource(R.string.plan_add),
                                    onClick = onNavigateToPlanTab,
                                    style = AoButtonStyle.Secondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Findings Card
        FindingsCard(
            findings = rawFindings,
            planItems = planItems,
            effectiveRole = effectiveRole,
            notation = notation,
            isArabic = isArabic,
            onSelectTooth = {},
            onUpdateNote = { id, note ->
                chartViewModel.updateNote(member.clinicId, patient.id, id, note, member.uid)
            },
            onResolveFinding = { id, reason ->
                chartViewModel.resolveFinding(member.clinicId, patient.id, id, reason, member.uid)
            },
            onCancelFinding = { id ->
                chartViewModel.cancelFinding(member.clinicId, patient.id, id, member.uid)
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
                procedures = chartProcedures,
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
                procedures = chartProcedures,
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
                },
                onContinueProcedure = { proc ->
                    showStartFromChartSheet = false
                    continueOrDecide(
                        procedure = proc,
                        executionViewModel = executionViewModel,
                        member = member,
                        patient = patient,
                        effectiveRole = effectiveRole,
                        context = context,
                        onOpenProcedure = onOpenProcedure,
                        onShowStaleDialog = onShowStaleDialog,
                        onShowSnackbar = onShowSnackbarMessage
                    )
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
                        val activePlanId = chartViewModel.plans.value.firstOrNull { it.status == com.aoclinic.app.domain.model.PlanStatus.ACTIVE }?.id
                        val requestedCount = pendingChartStarts.size
                        val outcome = executionViewModel.startAdHoc(
                            clinicId = member.clinicId,
                            patientId = patient.id,
                            drafts = pendingChartStarts,
                            activePlanId = activePlanId,
                            doctorUid = member.uid,
                            role = effectiveRole,
                            notation = notation,
                            isArabic = isArabic,
                            discountAmount = discount,
                            discountReason = reason
                        )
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
                val outcome = executionViewModel.startProcedureFromPlanItem(
                    clinicId = member.clinicId,
                    patientId = patient.id,
                    item = item,
                    doctorUid = member.uid,
                    role = effectiveRole,
                    notation = notation,
                    isArabic = isArabic,
                    discountAmount = discount,
                    discountReason = reason
                )
                isStarting = false
                pendingPlanStart = null
                handleStartOutcome(
                    outcome = outcome,
                    context = context,
                    onShowSnackbar = onShowSnackbarMessage,
                    onStarted = { ids -> onStartedProcedure(ids.firstOrNull()) },
                    onAlreadyOpen = onShowAlreadyOpenDialog
                )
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
    val context = LocalContext.current
    val ageStr = "${patient.currentAgeYears()} yrs"
    val genderStr = when (patient.gender) {
        PatientGender.MALE -> "Male"
        PatientGender.FEMALE -> "Female"
    }

    AoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PatientAvatar(gender = patient.gender, ageYears = patient.currentAgeYears(), size = 48.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = patient.fullName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Text(
                        text = "$ageStr · $genderStr",
                        fontSize = 13.sp,
                        color = AoTheme.colors.muted
                    )
                }
            }

            HorizontalDivider(color = AoTheme.colors.divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AoButton(
                        text = "Call",
                        onClick = onCallClick,
                        style = AoButtonStyle.Secondary
                    )
                    AoButton(
                        text = "WhatsApp",
                        onClick = onWhatsAppClick,
                        style = AoButtonStyle.Secondary
                    )
                }
                Text(
                    text = "${patient.phone}",
                    fontSize = 13.sp,
                    color = AoTheme.colors.ink,
                    fontWeight = FontWeight.SemiBold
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
    val tabs = mutableListOf(
        "Today",
        "Teeth",
        "Plan"
    )
    if (effectiveRole != ClinicRole.DOCTOR) {
        tabs.add("Finance")
    }
    tabs.add("File")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEachIndexed { idx, title ->
            val realIdx = if (effectiveRole == ClinicRole.DOCTOR && idx >= 3) idx + 1 else idx
            val isSelected = selectedIndex == realIdx

            Box(
                modifier = Modifier
                    .clip(AoTheme.shapes.chip)
                    .background(if (isSelected) AoTheme.colors.primary else AoTheme.colors.surface)
                    .clickable { onTabSelected(realIdx) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) AoTheme.colors.onPrimary else AoTheme.colors.ink
                )
            }
        }
    }
}
