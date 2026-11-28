package com.aoclinic.app.feature.patients

import java.util.Locale

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.chart.ToothSelectionFormatter
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
internal fun TeethTabContent(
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

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AoButton(
                            text = stringResource(R.string.add_finding),
                            onClick = { showAddFindingSheet = true }
                        )
                        AoButton(
                            text = stringResource(R.string.plan_add),
                            onClick = { showAddToPlanSheet = true },
                            style = AoButtonStyle.Secondary
                        )
                        if (effectiveRole == ClinicRole.OWNER || effectiveRole == ClinicRole.DOCTOR) {
                            AoButton(
                                text = stringResource(R.string.start_procedure),
                                onClick = { showStartFromChartSheet = true },
                                style = AoButtonStyle.Secondary
                            )
                        }
                    }

                    val detectedScope = remember(selectionState.selected) {
                        com.aoclinic.app.domain.model.ToothScopeDetector.detect(selectionState.selected, emptyMap())
                    }

                    val matchingPlanItems = planItems.filter { item ->
                        item.status in setOf(com.aoclinic.app.domain.model.PlanItemStatus.PROPOSED, com.aoclinic.app.domain.model.PlanItemStatus.ACCEPTED, com.aoclinic.app.domain.model.PlanItemStatus.DEFERRED) &&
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
                                    text = stringResource(R.string.plan_open),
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
