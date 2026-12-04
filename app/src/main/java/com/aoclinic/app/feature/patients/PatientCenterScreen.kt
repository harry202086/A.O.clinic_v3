package com.aoclinic.app.feature.patients

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.Visit
import com.aoclinic.app.domain.model.toLedgerEntry
import com.aoclinic.app.domain.repository.PostOutcome
import com.aoclinic.app.domain.repository.TxSyncEvent
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.util.Locale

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
    var showChairFlow by remember { mutableStateOf(false) }
    var planStart by remember { mutableStateOf(false) }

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
    LaunchedEffect(Unit) {
        viewModel.txSyncEvents.collect { event ->
            if (event is TxSyncEvent.Rejected) {
                onShowSnackbarMessage(context.getString(R.string.payment_not_saved))
            }
        }
    }

    LaunchedEffect(patientId) {
        viewModel.initPatientId(patientId)
    }

    val patient = state.patient
    val ledgerEntries by viewModel.ledgerEntries.collectAsState()
    val txEntries by viewModel.txEntries.collectAsState()
    val mergedEntries = remember(ledgerEntries, txEntries) {
        (ledgerEntries + txEntries.mapNotNull { it.toLedgerEntry() }).sortedByDescending { it.createdAt }
    }
    LaunchedEffect(patient?.id, member.clinicId, effectiveRole) {
        if (patient != null) {
            viewModel.observeLedger(member.clinicId, effectiveRole, patient.id)
            viewModel.observeTransactions(member.clinicId, effectiveRole, patient.id)
        } else {
            viewModel.stopLedgerObservation()
            viewModel.stopTransactionObservation()
        }
    }
    DisposableEffect(viewModel) {
        onDispose {
            viewModel.stopLedgerObservation()
            viewModel.stopTransactionObservation()
        }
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
            val isArabic = remember { Locale.getDefault().language == "ar" }
            var showHandoverSheet by remember { mutableStateOf(false) }
            var showPaymentSheet by remember { mutableStateOf(false) }
            var receiptEntry by remember { mutableStateOf<com.aoclinic.app.domain.model.LedgerEntry?>(null) }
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
                            if (index in 0..4) {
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

                    var selectedProcedure by remember { mutableStateOf<Procedure?>(null) }
                    LaunchedEffect(procedures, pendingProcedureId) {
                        pendingProcedureId?.let { id ->
                            procedures.firstOrNull { it.id == id }?.let { selectedProcedure = it; pendingProcedureId = null }
                        }
                    }
                    var selectedVisit by remember { mutableStateOf<Visit?>(null) }

                    LaunchedEffect(currentPatient.id, member.clinicId) {
                        executionViewModel.initForPatient(member.clinicId, currentPatient.id)
                        if (effectiveRole == ClinicRole.OWNER) {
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
                            onEditDoneSession = { sess, note ->
                                executionViewModel.editDoneSession(member.clinicId, currentPatient.id, sess, note, sess.complications, sess.data, member.uid)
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
                                executionViewModel.cancelProcedure(member.clinicId, currentPatient.id, proc, reason, member.uid, effectiveRole, notation, isArabic)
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
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ChairChart(
                                        patient = currentPatient,
                                        member = member,
                                        effectiveRole = effectiveRole,
                                        chartViewModel = chartViewModel,
                                        onDiagnose = { planStart = false; showChairFlow = true },
                                        onPlanFinding = { planStart = true; showChairFlow = true }
                                    )
                                    TreatmentsPanel(
                                        member.clinicId, currentPatient.id, effectiveRole, member.uid, isArabic,
                                        onRejected = { onShowSnackbarMessage(formatSyncRejectMessage(context, it)) }
                                    )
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
                                    onStartFromPlanClick = { viewModel.selectTab(2) },
                                    onHandoverClick = { showHandoverSheet = true }
                                )
                                    var lastComplaintChips by remember(currentPatient.id) { mutableStateOf<Set<String>>(emptySet()) }
                                    ChairFlow(
                                        patient = currentPatient,
                                        member = member,
                                        effectiveRole = effectiveRole,
                                        chartViewModel = chartViewModel,
                                        show = showChairFlow,
                                        startAtPlan = planStart,
                                        onDismiss = { showChairFlow = false },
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
                                        currentComplaint = todayState.todayVisit?.chiefComplaint,
                                        onSaveComplaint = { text -> executionViewModel.saveComplaint(member.clinicId, currentPatient.id, text, member.uid, effectiveRole) },
                                        lastComplaintChips = lastComplaintChips,
                                        onComplaintChipsUsed = { lastComplaintChips = it }
                                    )
                                }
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
                                        viewModel.selectTab(0)
                                    },
                                    onNavigateToVisitTab = { viewModel.selectTab(0) }
                                )
                            }
                            3 -> {
                                FinanceTab(
                                    ledgerEntries = mergedEntries,
                                    storedBalance = currentPatient.balance,
                                    effectiveRole = effectiveRole,
                                    isArabic = isArabic,
                                    onReceivePaymentClick = { showPaymentSheet = true },
                                    onPaymentClick = { receiptEntry = it },
                                    onRecalculateBalance = { viewModel.recalculateBalance(member.clinicId, currentPatient.id, member.uid, effectiveRole) }
                                )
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

            if (showPaymentSheet && currentPatient != null) {
                val sheetState = rememberModalBottomSheetState()
                ReceivePaymentSheet(
                    sheetState = sheetState,
                    isArabic = isArabic,
                    onDismissRequest = { showPaymentSheet = false },
                    onSavePayment = { nonce, amount, method, note ->
                        val out = viewModel.postPayment(
                            clinicId = member.clinicId,
                            patientId = currentPatient.id,
                            nonce = nonce,
                            amount = amount,
                            method = method,
                            note = note,
                            byUid = member.uid,
                            role = effectiveRole
                        )
                        if (out is PostOutcome.Duplicate) {
                            onShowSnackbarMessage(context.getString(R.string.payment_already_recorded))
                        }
                        showPaymentSheet = false
                    }
                )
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
