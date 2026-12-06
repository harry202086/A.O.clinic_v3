package com.aoclinic.app.feature.patients

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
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
import com.aoclinic.app.domain.model.*
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

enum class SelectionScopeMode {
    SINGLE, MULTI, FULL_MOUTH
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChairChart(
    patient: Patient,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    chartViewModel: com.aoclinic.app.feature.chart.ToothChartViewModel,
    treatments: List<Treatment> = emptyList(),
    onDiagnose: () -> Unit,
    onPlanFinding: () -> Unit = {},
    onShowSnackbarMessage: (String) -> Unit = {},
    themePreferences: com.aoclinic.app.core.ui.theme.ThemePreferences = koinInject(),
    executionViewModel: ExecutionViewModel = koinViewModel(),
    modifier: Modifier = Modifier
) {
    val visuals by chartViewModel.visuals.collectAsState()
    val selectionState by chartViewModel.selectionState.collectAsState()
    val viewMode by chartViewModel.viewMode.collectAsState()
    val keepPrimary by chartViewModel.keepPrimary.collectAsState()
    val overrides by chartViewModel.effectiveOverrides.collectAsState()
    val notation by themePreferences.toothNotation.collectAsState(initial = ToothNotation.PALMER)
    val currentAge = patient.currentAgeYears()
    val rawFindings by chartViewModel.rawFindings.collectAsState()
    val planItems by chartViewModel.planItems.collectAsState()
    val isArabicChart = remember { LocaleManager.isArabic() }
    val context = LocalContext.current

    var chartScope by remember { mutableStateOf(SelectionScopeMode.SINGLE) }
    var selectedQuickTypeId by remember(selectionState.selected) { mutableStateOf<String?>(null) }

    LaunchedEffect(patient.id, currentAge, member.clinicId) { chartViewModel.initForPatient(member.clinicId, patient.id, currentAge) }

    Box(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AoSegmentedControl(
                options = listOf(
                    SegmentedOption(SelectionScopeMode.SINGLE, stringResource(R.string.scope_single_tooth)),
                    SegmentedOption(SelectionScopeMode.MULTI, stringResource(R.string.scope_multi_tooth)),
                    SegmentedOption(SelectionScopeMode.FULL_MOUTH, stringResource(R.string.scope_full_mouth))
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
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.Start,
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
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (selectionState.selected.size == 1) {
                ToothHistoryStrip(
                    tooth = selectionState.selected.first(),
                    findings = rawFindings,
                    treatments = treatments,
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

        // Bottom anchored Surface overlay when selection is not empty
        if (selectionState.selected.isNotEmpty()) {
            val titleStr = if (selectionState.selected.size == 1) {
                val tooth = selectionState.selected.first()
                val toothLabelLong = ToothLabel.long(tooth, isArabicChart)
                stringResource(R.string.chair_selected_tooth, toothLabelLong)
            } else {
                stringResource(R.string.chair_selected_teeth, selectionState.selected.size)
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                tonalElevation = 12.dp,
                shadowElevation = 12.dp,
                color = AoTheme.colors.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Drag Handle
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(AoTheme.colors.muted.copy(alpha = 0.4f))
                            .align(Alignment.CenterHorizontally)
                    )

                    // Title & X Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = titleStr,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        IconButton(
                            onClick = { chartViewModel.onSelectionChange(selectionState.copy(selected = emptySet())) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Clear Selection", tint = AoTheme.colors.muted)
                        }
                    }

                    // 3 Diagnosis Sections
                    FindingCatalog.DIAGNOSIS_GROUPS.forEach { (group, typeIds) ->
                        val groupLabel = when (group) {
                            ClinicalGroup.PULPAL -> stringResource(R.string.group_pulpal)
                            ClinicalGroup.APICAL -> stringResource(R.string.group_apical)
                            ClinicalGroup.OTHER -> stringResource(R.string.group_other)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = groupLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AoTheme.colors.muted
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                typeIds.forEach { typeId ->
                                    val fType = FindingCatalog.getType(typeId)
                                    val label = fType?.name?.forLocale(isArabicChart) ?: typeId
                                    val isSelected = selectedQuickTypeId == typeId
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedQuickTypeId = if (isSelected) null else typeId },
                                        label = { Text(label, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Pinned Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AoButton(
                            text = stringResource(R.string.chair_save_diagnosis),
                            onClick = {
                                val typeId = selectedQuickTypeId
                                if (typeId != null) {
                                    val newFindings = QuickDiagnosis.toNewFindings(selectionState.selected, typeId, System.currentTimeMillis())
                                    chartViewModel.addFindings(member.clinicId, patient.id, newFindings, member.uid)
                                    selectedQuickTypeId = null
                                    chartViewModel.onSelectionChange(selectionState.copy(selected = emptySet()))
                                    onShowSnackbarMessage(context.getString(R.string.finding_saved))
                                }
                            },
                            enabled = selectedQuickTypeId != null,
                            modifier = Modifier.weight(1f)
                        )
                        AoButton(
                            text = stringResource(R.string.chair_choose_procedure),
                            onClick = onDiagnose,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
