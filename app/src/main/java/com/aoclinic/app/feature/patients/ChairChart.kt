package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.i18n.LocaleManager
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoSegmentedControl
import com.aoclinic.app.core.ui.components.SegmentedOption
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.FindingCatalog
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.ToothDentitionRules
import com.aoclinic.app.domain.model.ToothSelectionState
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

enum class SelectionScopeMode {
    SINGLE, MULTI, FULL_MOUTH
}

@Composable
internal fun ChairChart(
    patient: Patient,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    chartViewModel: com.aoclinic.app.feature.chart.ToothChartViewModel,
    onDiagnose: () -> Unit,
    onPlanFinding: () -> Unit = {},
    themePreferences: com.aoclinic.app.core.ui.theme.ThemePreferences = koinInject(),
    executionViewModel: ExecutionViewModel = koinViewModel(),
    modifier: Modifier = Modifier
) {
    val visuals by chartViewModel.visuals.collectAsState()
    val selectionState by chartViewModel.selectionState.collectAsState()
    val viewMode by chartViewModel.viewMode.collectAsState()
    val keepPrimary by chartViewModel.keepPrimary.collectAsState()
    val overrides by chartViewModel.effectiveOverrides.collectAsState()
    val notation by themePreferences.toothNotation.collectAsState(initial = com.aoclinic.app.domain.model.ToothNotation.PALMER)
    val currentAge = patient.currentAgeYears()
    val rawFindings by chartViewModel.rawFindings.collectAsState()
    val procedures by executionViewModel.procedures.collectAsState()
    val planItems by chartViewModel.planItems.collectAsState()
    val highlightedTeeth by chartViewModel.highlightedTeeth.collectAsState()
    val isArabicChart = remember { LocaleManager.isArabic() }

    var chartScope by remember { mutableStateOf(SelectionScopeMode.SINGLE) }

    LaunchedEffect(patient.id, currentAge, member.clinicId) { chartViewModel.initForPatient(member.clinicId, patient.id, currentAge) }
    LaunchedEffect(highlightedTeeth) {
        if (highlightedTeeth.isNotEmpty()) {
            chartViewModel.onSelectionChange(selectionState.copy(selected = highlightedTeeth))
            chartViewModel.clearHighlight()
        }
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AoSegmentedControl(
            options = listOf(
                SegmentedOption(SelectionScopeMode.SINGLE, if (isArabicChart) "سن واحد" else "Single Tooth"),
                SegmentedOption(SelectionScopeMode.MULTI, if (isArabicChart) "عدة أسنان" else "Multi-Tooth"),
                SegmentedOption(SelectionScopeMode.FULL_MOUTH, if (isArabicChart) "فك كامل / الفم" else "Full Arch / Mouth")
            ),
            selectedOption = chartScope,
            onOptionSelected = { scope ->
                chartScope = scope
                if (scope == SelectionScopeMode.FULL_MOUTH) {
                    val fullState = selectionState.selectFullMouth(ageYears = currentAge)
                    chartViewModel.onSelectionChange(fullState)
                } else if (scope == SelectionScopeMode.SINGLE && selectionState.selected.size > 1) {
                    val first = selectionState.selected.firstOrNull()
                    chartViewModel.onSelectionChange(ToothSelectionState(if (first != null) setOf(first) else emptySet()))
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        val handleSelectionChange: (ToothSelectionState) -> Unit = { newState ->
            if (chartScope == SelectionScopeMode.SINGLE) {
                val diff = newState.selected - selectionState.selected
                val single = if (diff.isNotEmpty()) setOf(diff.first()) else newState.selected.take(1).toSet()
                chartViewModel.onSelectionChange(ToothSelectionState(single))
            } else {
                chartViewModel.onSelectionChange(newState)
            }
        }

        com.aoclinic.app.feature.chart.ToothChart(
            visuals = visuals,
            selection = selectionState,
            onSelectionChange = handleSelectionChange,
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val totalExpected = if (ToothDentitionRules.primaryOnly(currentAge)) 20 else 28
            val isFullMouth = selectionState.selected.size >= totalExpected
            val summaryText = if (selectionState.selected.isEmpty()) {
                if (isArabicChart) "لم يتم اختيار أسنان" else "No teeth selected"
            } else if (isFullMouth) {
                if (isArabicChart) "الفم بالكامل (Full Mouth)" else "Full Mouth"
            } else {
                val formatted = selectionState.selected.sorted().joinToString(", ") { "#$it" }
                if (isArabicChart) "المحدد: $formatted (${selectionState.selected.size} سن)" else "Selected: $formatted (${selectionState.selected.size} teeth)"
            }
            Text(
                text = summaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            AoButton(
                text = stringResource(R.string.chair_diagnose),
                onClick = onDiagnose,
                enabled = selectionState.selected.isNotEmpty()
            )
        }

        if (selectionState.selected.size == 1) {
            ToothHistoryStrip(
                tooth = selectionState.selected.first(),
                findings = rawFindings,
                procedures = procedures,
                notation = notation,
                isArabic = isArabicChart
            )
        }
        selectionState.selected.singleOrNull()?.let { tooth ->
            FindingsCard(
                findings = FindingCatalog.findingsForTooth(rawFindings, tooth),
                planItems = planItems,
                effectiveRole = effectiveRole,
                notation = notation,
                isArabic = isArabicChart,
                onSelectTooth = { chartViewModel.onSelectionChange(ToothSelectionState(setOf(it))) },
                onPlanFinding = { f ->
                    chartViewModel.onSelectionChange(ToothSelectionState(f.teeth.toSet()))
                    onPlanFinding()
                },
                onUpdateNote = { id, note -> chartViewModel.updateNote(member.clinicId, patient.id, id, note, member.uid) },
                onResolveFinding = { id, reason -> chartViewModel.resolveFinding(member.clinicId, patient.id, id, reason, member.uid) },
                onCancelFinding = { id -> chartViewModel.cancelFinding(member.clinicId, patient.id, id, member.uid) },
                onCancelBatchFinding = { findingIds -> chartViewModel.cancelBatchFinding(member.clinicId, patient.id, findingIds, member.uid) },
                onSetPlanDismissed = { findingId, dismissed -> chartViewModel.setPlanDismissed(member.clinicId, patient.id, findingId, dismissed, member.uid) },
                modifier = Modifier.fillMaxWidth(),
                tooth = tooth
            )
        }
    }
}
