package com.aoclinic.app.feature.patients

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.aoclinic.app.R
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.util.Locale

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun ChairFlow(
    patient: Patient,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    chartViewModel: com.aoclinic.app.feature.chart.ToothChartViewModel,
    show: Boolean,
    onDismiss: () -> Unit,
    onShowSnackbarMessage: (String) -> Unit,
    onShowStaleDialog: (Session, Procedure) -> Unit,
    onShowAlreadyOpenDialog: (String?) -> Unit,
    onStartedProcedure: (String?) -> Unit,
    onOpenProcedure: (Procedure) -> Unit,
    executionViewModel: ExecutionViewModel = koinViewModel(),
    priceRepository: com.aoclinic.app.domain.repository.PriceRepository = koinInject(),
    themePreferences: com.aoclinic.app.core.ui.theme.ThemePreferences = koinInject()
) {
    var stage by remember(show) { mutableStateOf(0) }
    var pendingChartStarts by remember { mutableStateOf<List<com.aoclinic.app.domain.model.PlanItemDraft>>(emptyList()) }
    var isStarting by remember { mutableStateOf(false) }
    var suggestedFamilyId by remember(show) { mutableStateOf<String?>(null) }
    var suggestedSelections by remember(show) { mutableStateOf<Map<String, String>>(emptyMap()) }

    if (!show) return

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

    val chartProcedures by executionViewModel.procedures.collectAsState()

    if (stage == 0) {
        val sheetState = rememberModalBottomSheetState()
        AddFindingSheet(
            sheetState = sheetState,
            selection = selectionState,
            selectableTeeth = selectableTeeth,
            notation = notation,
            isArabic = isArabic,
            onDismissRequest = onDismiss,
            onSaveFindings = { requests ->
                chartViewModel.addFindings(member.clinicId, patient.id, requests, member.uid)
                onShowSnackbarMessage(context.getString(R.string.finding_saved))
                val firstReq = requests.firstOrNull()
                val fdi = firstReq?.teeth?.firstOrNull()
                val suggestion = if (firstReq != null && fdi != null) {
                    com.aoclinic.app.domain.model.TreatmentDefaults.suggest(
                        firstReq.typeId,
                        firstReq.severityId,
                        firstReq.surfaces,
                        fdi,
                        rawFindings.any { it.typeId == "existing_rct" && fdi in it.teeth && it.status == com.aoclinic.app.domain.model.FindingStatus.ACTIVE }
                    ).firstOrNull { !it.optional }
                } else null
                suggestedFamilyId = suggestion?.familyId
                suggestedSelections = suggestion?.selections ?: emptyMap()
                stage = 1
            }
        )
    }

    if (stage == 1) {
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
            onDismissRequest = onDismiss,
            onAddItems = {},
            initialFamilyId = suggestedFamilyId,
            initialSelections = suggestedSelections,
            isStartNow = true,
            onStartNow = { drafts ->
                pendingChartStarts = drafts
                stage = 2
            },
            onContinueProcedure = { proc ->
                onDismiss()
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

    if (stage == 2 && pendingChartStarts.isNotEmpty()) {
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
            onDismissRequest = { pendingChartStarts = emptyList(); onDismiss() },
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
                    pendingChartStarts = emptyList()
                    onDismiss()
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
