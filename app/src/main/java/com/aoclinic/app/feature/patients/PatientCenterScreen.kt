package com.aoclinic.app.feature.patients

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.toLedgerEntry
import com.aoclinic.app.domain.repository.PostOutcome
import com.aoclinic.app.domain.repository.TxSyncEvent
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import com.aoclinic.app.core.i18n.LocaleManager

@Composable
fun MedicalAlertsStrip(patient: Patient) {
    val notes = patient.notes?.trim() ?: ""
    if (notes.isNotBlank()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFFEF2F2),
            border = BorderStroke(1.dp, Color(0xFFFCA5A5))
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Medical Alert: $notes",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF991B1B)
                )
            }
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
    val ledgerRepository: com.aoclinic.app.domain.repository.LedgerRepository = koinInject()
    val treatmentRepo: com.aoclinic.app.domain.repository.TreatmentRepository = koinInject()
    val sessionsRepo: com.aoclinic.app.domain.repository.SessionRepository = koinInject()
    val themePreferences: com.aoclinic.app.core.ui.theme.ThemePreferences = koinInject()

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

    LaunchedEffect(effectiveRole) {
        viewModel.selectTab(defaultTabFor(effectiveRole))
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
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AoTheme.colors.primary)
            }
        } else if (patient == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.error_unknown),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    AoButton(
                        text = stringResource(R.string.patient_cancel),
                        onClick = onNavigateBack,
                        style = AoButtonStyle.Secondary
                    )
                }
            }
        } else {
            val currentPatient = patient!!
            val isArabic = remember { LocaleManager.isArabic() }
            var showPaymentSheet by remember { mutableStateOf(false) }
            var receiptEntry by remember { mutableStateOf<com.aoclinic.app.domain.model.LedgerEntry?>(null) }
            val notation by themePreferences.toothNotation.collectAsState(initial = com.aoclinic.app.domain.model.ToothNotation.PALMER)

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
                            try {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${currentPatient.phone}"))
                                context.startActivity(intent)
                            } catch (_: android.content.ActivityNotFoundException) {
                                onShowSnackbarMessage(context.getString(R.string.error_unknown))
                            } catch (_: Exception) {
                                onShowSnackbarMessage(context.getString(R.string.error_unknown))
                            }
                        },
                        onWhatsAppClick = {
                            try {
                                val cleanPhone = currentPatient.phone.replace("+", "").replace(" ", "")
                                val formattedPhone = if (cleanPhone.startsWith("0")) "2" + cleanPhone else if (cleanPhone.startsWith("20")) cleanPhone else "20$cleanPhone"
                                val whatsappUrl = "https://wa.me/$formattedPhone"
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))
                                context.startActivity(intent)
                            } catch (_: android.content.ActivityNotFoundException) {
                                onShowSnackbarMessage(context.getString(R.string.error_unknown))
                            } catch (_: Exception) {
                                onShowSnackbarMessage(context.getString(R.string.error_unknown))
                            }
                        }
                    )

                    // Scrollable Tab Row (Always visible across all 5 tabs)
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

                    // Medical Alerts Strip
                    MedicalAlertsStrip(patient = currentPatient)

                    val patientsCache by viewModel.patientsCache.collectAsState()
                    val allNotes by treatmentRepo.notes.collectAsState()
                    val todayComplaint = remember(allNotes, effectiveRole) { if (effectiveRole == ClinicRole.OWNER) com.aoclinic.app.domain.model.ComplaintNotes.today(allNotes, System.currentTimeMillis()) else null }
                    val findings by chartViewModel.rawFindings.collectAsState()
                    val addDiag: (Int, String) -> Unit = { tooth, typeId ->
                        chartViewModel.addFindings(
                            member.clinicId, currentPatient.id,
                            listOf(com.aoclinic.app.domain.model.NewFinding(com.aoclinic.app.domain.model.FindingScope.TOOTH, listOf(tooth), typeId = typeId)),
                            member.uid
                        )
                    }

                    run {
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
                                        onRejected = { onShowSnackbarMessage(formatSyncRejectMessage(context, it)) },
                                        repo = treatmentRepo,
                                        sessionsRepo = sessionsRepo,
                                        view = TreatmentView.TODAY,
                                        notation = notation,
                                        findings = findings,
                                        complaint = todayComplaint ?: "",
                                        onAddDiagnosis = addDiag
                                    )
                                    TodayTab(
                                        complaint = todayComplaint,
                                        storedBalance = currentPatient.balance,
                                        effectiveRole = effectiveRole,
                                        isArabic = isArabic,
                                        onReceivePaymentClick = { showPaymentSheet = true },
                                        onStartFromPlanClick = { viewModel.selectTab(2) }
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
                                        currentComplaint = todayComplaint,
                                        onSaveComplaint = { text -> com.aoclinic.app.domain.model.ComplaintNotes.create(currentPatient.id, text, member.uid, effectiveRole, java.util.UUID.randomUUID().toString(), System.currentTimeMillis())?.let { treatmentRepo.addNote(member.clinicId, it) } },
                                        lastComplaintChips = lastComplaintChips,
                                        onComplaintChipsUsed = { lastComplaintChips = it }
                                    )
                                }
                            }
                            1 -> {
                                TreatmentsPanel(
                                    member.clinicId, currentPatient.id, effectiveRole, member.uid, isArabic,
                                    onRejected = { onShowSnackbarMessage(formatSyncRejectMessage(context, it)) },
                                    repo = treatmentRepo,
                                    sessionsRepo = sessionsRepo,
                                    showEmpty = true,
                                    view = TreatmentView.HISTORY,
                                    notation = notation,
                                    findings = findings,
                                    complaint = todayComplaint ?: "",
                                    onAddDiagnosis = addDiag
                                )
                            }
                            2 -> {
                                TreatmentsPanel(
                                    member.clinicId, currentPatient.id, effectiveRole, member.uid, isArabic,
                                    onRejected = { onShowSnackbarMessage(formatSyncRejectMessage(context, it)) },
                                    repo = treatmentRepo,
                                    sessionsRepo = sessionsRepo,
                                    showEmpty = true,
                                    view = TreatmentView.PLAN,
                                    notation = notation,
                                    findings = findings,
                                    complaint = todayComplaint ?: "",
                                    onAddDiagnosis = addDiag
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
                                    member = member,
                                    effectiveRole = effectiveRole,
                                    state = state,
                                    viewModel = viewModel,
                                    onNavigateToPatient = onNavigateToPatient,
                                    ledgerEntries = mergedEntries,
                                    notation = notation,
                                    onShowSnackbarMessage = onShowSnackbarMessage,
                                    onShowComingSoon = onShowComingSoon
                                )
                            }
                        }
                    }
                }
            }

            if (showPaymentSheet) {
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
        }
    }
}
