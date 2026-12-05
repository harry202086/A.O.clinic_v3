package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.Patient
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.util.Locale

@Composable
internal fun ChairChart(
    patient: Patient,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    chartViewModel: com.aoclinic.app.feature.chart.ToothChartViewModel,
    onDiagnose: () -> Unit,
    onPlanFinding: () -> Unit = {},
    onOpenTooth: (Int) -> Unit = {},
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
    val isArabicChart = remember { Locale.getDefault().language == "ar" }

    LaunchedEffect(patient.id, currentAge, member.clinicId) { chartViewModel.initForPatient(member.clinicId, patient.id, currentAge) }
    LaunchedEffect(highlightedTeeth) {
        if (highlightedTeeth.isNotEmpty()) {
            chartViewModel.onSelectionChange(selectionState.copy(selected = highlightedTeeth))
            chartViewModel.clearHighlight()
        }
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (selectionState.selected.isEmpty()) stringResource(R.string.chair_tap_tooth) else stringResource(R.string.chair_selected, selectionState.selected.size),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AoButton(
                    text = stringResource(R.string.tooth_file_title),
                    onClick = { onOpenTooth(selectionState.selected.first()) },
                    enabled = selectionState.selected.size == 1
                )
                AoButton(
                    text = stringResource(R.string.chair_diagnose),
                    onClick = onDiagnose,
                    enabled = selectionState.selected.isNotEmpty()
                )
            }
        }
        com.aoclinic.app.feature.chart.ToothChart(visuals = visuals, selection = selectionState, onSelectionChange = chartViewModel::onSelectionChange, notation = notation, ageYears = currentAge, view = viewMode, onViewChange = chartViewModel::onViewChange, keepPrimary = keepPrimary, onKeepPrimaryChange = chartViewModel::onKeepPrimaryChange, overrides = overrides, onOverridesChange = chartViewModel::onOverridesChange, modifier = Modifier.fillMaxWidth())
        if (selectionState.selected.size == 1) {
            ToothHistoryStrip(
                tooth = selectionState.selected.first(),
                findings = rawFindings,
                procedures = procedures,
                notation = notation,
                isArabic = isArabicChart
            )
        }
        FindingsCard(
            findings = rawFindings,
            planItems = planItems,
            effectiveRole = effectiveRole,
            notation = notation,
            isArabic = isArabicChart,
            onSelectTooth = { chartViewModel.onSelectionChange(selectionState.copy(selected = setOf(it))) },
            onPlanFinding = { f ->
                chartViewModel.onSelectionChange(selectionState.copy(selected = f.teeth.toSet()))
                onPlanFinding()
            },
            onUpdateNote = { id, note -> chartViewModel.updateNote(member.clinicId, patient.id, id, note, member.uid) },
            onResolveFinding = { id, reason -> chartViewModel.resolveFinding(member.clinicId, patient.id, id, reason, member.uid) },
            onCancelFinding = { id -> chartViewModel.cancelFinding(member.clinicId, patient.id, id, member.uid) },
            onCancelBatchFinding = { findingIds -> chartViewModel.cancelBatchFinding(member.clinicId, patient.id, findingIds, member.uid) },
            onSetPlanDismissed = { findingId, dismissed -> chartViewModel.setPlanDismissed(member.clinicId, patient.id, findingId, dismissed, member.uid) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
