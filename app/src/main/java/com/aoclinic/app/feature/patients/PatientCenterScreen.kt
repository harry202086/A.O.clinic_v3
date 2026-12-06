package com.aoclinic.app.feature.patients

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.i18n.LocaleManager
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.NewFinding
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.QuickDiagnosis
import com.aoclinic.app.domain.model.ToothSelectionState
import com.aoclinic.app.domain.model.Treatment
import com.aoclinic.app.domain.model.TreatmentStatus
import com.aoclinic.app.domain.model.toLedgerEntry
import com.aoclinic.app.domain.repository.PostOutcome
import com.aoclinic.app.domain.repository.TxSyncEvent
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun MedicalAlertsStrip(patient: Patient) {
    val notes = patient.notes?.trim() ?: ""
    if (notes.isNotBlank()) {
        val prefix = stringResource(R.string.medical_alert_prefix)
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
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
                    text = "$prefix $notes",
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

    var showVariantPicker by remember { mutableStateOf(false) }
    var showPaymentSheet by remember { mutableStateOf(false) }
    val selectionState by chartViewModel.selectionState.collectAsState()
    var selectedQuickTypeId by remember(selectionState.selected) { mutableStateOf<String?>(null) }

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
        Column(
            modifier = Modifier.fillMaxSize()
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
                    Text("Patient not found", color = AoTheme.colors.ink)
                }
            } else {
                val currentPatient = patient
                val notation by themePreferences.toothNotation.collectAsState(initial = com.aoclinic.app.domain.model.ToothNotation.PALMER)
                val isArabic = LocaleManager.isArabic()
                val treatments by treatmentRepo.treatments.collectAsState()

                // 1. Top Connected Header
                PatientHeader(
                    patient = currentPatient,
                    onBackClick = onNavigateBack
                )

                // 2. Tabs Row
                PatientTabRow(
                    selectedIndex = state.selectedTab,
                    effectiveRole = effectiveRole,
                    onTabSelected = { viewModel.selectTab(it) }
                )

                // 3. Medical Alerts Strip
                MedicalAlertsStrip(patient = currentPatient)

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val patientsCache by viewModel.patientsCache.collectAsState()
                    val allNotes by treatmentRepo.notes.collectAsState()
                    val todayComplaint = remember(allNotes, effectiveRole) { if (effectiveRole == ClinicRole.OWNER) com.aoclinic.app.domain.model.ComplaintNotes.today(allNotes, System.currentTimeMillis()) else null }
                    val findings by chartViewModel.rawFindings.collectAsState()
                    val addDiag: (Int, String) -> Unit = { tooth, typeId ->
                        chartViewModel.addFindings(
                            member.clinicId, currentPatient.id,
                            listOf(NewFinding(FindingScope.TOOTH, listOf(tooth), typeId = typeId)),
                            member.uid
                        )
                    }

                    when (state.selectedTab) {
                        0 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ChairChart(
                                    patient = currentPatient,
                                    member = member,
                                    effectiveRole = effectiveRole,
                                    chartViewModel = chartViewModel,
                                    treatments = treatments,
                                    onDiagnose = { showVariantPicker = true },
                                    onPlanFinding = { showVariantPicker = true }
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
                                onPaymentClick = { },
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

        // Root Box overlay for ToothSelectionSheet above everything else
        if (selectionState.selected.isNotEmpty() && patient != null) {
            val notation by themePreferences.toothNotation.collectAsState(initial = com.aoclinic.app.domain.model.ToothNotation.PALMER)
            val isArabic = LocaleManager.isArabic()
            ToothSelectionSheet(
                selectedTeeth = selectionState.selected,
                selectedTypeId = selectedQuickTypeId,
                onSelectType = { selectedQuickTypeId = it },
                onSave = {
                    val typeId = selectedQuickTypeId
                    if (typeId != null) {
                        val newFindings = QuickDiagnosis.toNewFindings(selectionState.selected, typeId, System.currentTimeMillis())
                        chartViewModel.addFindings(member.clinicId, patient.id, newFindings, member.uid)
                        selectedQuickTypeId = null
                        chartViewModel.onSelectionChange(ToothSelectionState(emptySet()))
                        onShowSnackbarMessage(context.getString(R.string.finding_saved))
                    }
                },
                onChooseProcedure = { showVariantPicker = true },
                onClose = { chartViewModel.onSelectionChange(ToothSelectionState(emptySet())) },
                isArabic = isArabic,
                notation = notation,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(2f)
            )
        }
    }

    if (showVariantPicker && patient != null) {
        val sheetState = rememberModalBottomSheetState()
        val priceRows by koinInject<com.aoclinic.app.domain.repository.PriceRepository>().rows.collectAsState(initial = emptyMap())
        com.aoclinic.app.feature.patients.workspace.ProcedureVariantPickerSheet(
            sheetState = sheetState,
            selectedTeeth = chartViewModel.selectionState.collectAsState().value.selected.toList(),
            priceRows = priceRows,
            isArabic = LocaleManager.isArabic(),
            onDismissRequest = { showVariantPicker = false },
            onOpenWorkspace = { family, selections, price ->
                showVariantPicker = false
                val treatmentId = java.util.UUID.randomUUID().toString()
                val newTreatment = Treatment(
                    id = treatmentId,
                    patientId = patient.id,
                    familyId = family.id,
                    scope = FindingScope.TOOTH,
                    teeth = chartViewModel.selectionState.value.selected.toList(),
                    selections = selections,
                    listAmount = price,
                    finalAmount = price,
                    status = TreatmentStatus.PLANNED,
                    doctorId = member.uid,
                    createdAt = System.currentTimeMillis(),
                    createdBy = member.uid
                )
                treatmentRepo.add(member.clinicId, newTreatment)
            }
        )
    }

    if (showPaymentSheet && patient != null) {
        val sheetState = rememberModalBottomSheetState()
        ReceivePaymentSheet(
            sheetState = sheetState,
            isArabic = LocaleManager.isArabic(),
            onDismissRequest = { showPaymentSheet = false },
            onSavePayment = { nonce, amount, method, note ->
                val out = viewModel.postPayment(
                    clinicId = member.clinicId,
                    patientId = patient.id,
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
