package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.aoclinic.app.R
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import java.util.Locale
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun TreatmentPlanTabContent(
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
