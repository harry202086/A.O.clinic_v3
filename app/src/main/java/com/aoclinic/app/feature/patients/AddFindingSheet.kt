package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.chart.ToothSelectionFormatter
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.FindingCatalog
import com.aoclinic.app.domain.model.FindingGroup
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.FindingType
import com.aoclinic.app.domain.model.NewFinding
import com.aoclinic.app.domain.model.SelectionScope
import com.aoclinic.app.domain.model.SelectableTeeth
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothScopeDetector
import com.aoclinic.app.domain.model.ToothSelectionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddFindingSheet(
    sheetState: SheetState,
    selection: ToothSelectionState,
    selectableTeeth: SelectableTeeth,
    notation: ToothNotation,
    isArabic: Boolean,
    onDismissRequest: () -> Unit,
    onSaveFindings: (List<NewFinding>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val detectedScopeResult = remember(selection.selected, selectableTeeth) {
        ToothScopeDetector.detect(selection.selected, selectableTeeth.byRow)
    }

    val (scope, targetQuadrant, targetArch) = when (detectedScopeResult) {
        is SelectionScope.FullMouth -> Triple(FindingScope.FULL_MOUTH, null, null)
        is SelectionScope.Arch -> Triple(FindingScope.ARCH, null, if (detectedScopeResult.isUpper) "UPPER" else "LOWER")
        is SelectionScope.Quadrant -> Triple(FindingScope.QUADRANT, detectedScopeResult.q, null)
        is SelectionScope.Teeth -> Triple(FindingScope.TOOTH, null, null)
    }

    val scopeNameText = when (detectedScopeResult) {
        is SelectionScope.FullMouth -> stringResource(R.string.selection_scope_full)
        is SelectionScope.Arch -> if (detectedScopeResult.isUpper) stringResource(R.string.selection_scope_arch_upper) else stringResource(R.string.selection_scope_arch_lower)
        is SelectionScope.Quadrant -> stringResource(R.string.selection_scope_quadrant, detectedScopeResult.q)
        is SelectionScope.Teeth -> ToothSelectionFormatter.formatSelection(selection.selected, selectableTeeth.all, notation, context)
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<FindingType?>(null) }
    var selectedSeverity by remember { mutableStateOf<String?>(null) }
    var selectedSurfaces by remember { mutableStateOf<Set<String>>(emptySet()) }
    var examDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var note by remember { mutableStateOf("") }
    var applyAsGeneral by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }

    val isGroupScope = scope != FindingScope.TOOTH
    val allowsGroupScope = selectedType != null && (selectedType!!.allowedScopes.contains(scope) || selectedType!!.allowedScopes.size > 1)
    val showGroupOptions = isGroupScope && allowsGroupScope
    val showPerToothHint = isGroupScope && selectedType != null && !allowsGroupScope

    val isNoteValid = if (selectedType?.noteRequired == true) note.isNotBlank() else true
    val isSaveValid = selectedType != null && isNoteValid && examDate <= System.currentTimeMillis()

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier.imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.finding_pick_type),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Text(
                        text = stringResource(R.string.finding_scope_label, scopeNameText),
                        fontSize = 13.sp,
                        color = AoTheme.colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onDismissRequest) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = AoTheme.colors.ink)
                }
            }

            if (selectedType == null) {
                // Step A: Search & Type Selection
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.finding_search_hint)) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val filteredTypes = remember(searchQuery, isArabic) {
                    FindingCatalog.TYPES.filter { type ->
                        val name = type.name.forLocale(isArabic)
                        val nameEn = type.name.en
                        searchQuery.isBlank() || name.contains(searchQuery, ignoreCase = true) || nameEn.contains(searchQuery, ignoreCase = true)
                    }
                }

                val observations = filteredTypes.filter { it.kind == com.aoclinic.app.domain.model.FindingKind.OBSERVATION }
                val diagnoses = filteredTypes.filter { it.kind == com.aoclinic.app.domain.model.FindingKind.DIAGNOSIS }
                val existing = filteredTypes.filter { it.kind == com.aoclinic.app.domain.model.FindingKind.EXISTING }

                if (observations.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.finding_group_observations),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        observations.forEach { type ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    selectedType = type
                                    selectedSeverity = type.severitySet?.options?.firstOrNull()?.id
                                    selectedSurfaces = emptySet()
                                },
                                label = { Text(type.name.forLocale(isArabic), fontSize = 13.sp) }
                            )
                        }
                    }
                }

                if (diagnoses.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.finding_group_diagnoses),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        diagnoses.forEach { type ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    selectedType = type
                                    selectedSeverity = type.severitySet?.options?.firstOrNull()?.id
                                    selectedSurfaces = emptySet()
                                },
                                label = { Text(type.name.forLocale(isArabic), fontSize = 13.sp) }
                            )
                        }
                    }
                }

                if (existing.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.finding_group_existing),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        existing.forEach { type ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    selectedType = type
                                    selectedSeverity = type.severitySet?.options?.firstOrNull()?.id
                                    selectedSurfaces = emptySet()
                                },
                                label = { Text(type.name.forLocale(isArabic), fontSize = 13.sp) }
                            )
                        }
                    }
                }
            } else {
                // Step B: Selected Type Details
                val type = selectedType!!

                AoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = type.name.forLocale(isArabic),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AoTheme.colors.ink
                            )
                            val groupStr = if (type.group == FindingGroup.CONDITION) {
                                stringResource(R.string.finding_group_conditions)
                            } else stringResource(R.string.finding_group_existing)
                            Text(text = groupStr, fontSize = 12.sp, color = AoTheme.colors.muted)
                        }
                        TextButton(onClick = { selectedType = null }) {
                            Text(
                                text = stringResource(R.string.finding_change_type),
                                color = AoTheme.colors.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Severity options if any
                type.severitySet?.let { severitySet ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.finding_severity),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            severitySet.options.forEach { opt ->
                                FilterChip(
                                    selected = selectedSeverity == opt.id,
                                    onClick = { selectedSeverity = opt.id },
                                    label = { Text(opt.name.forLocale(isArabic), fontSize = 13.sp) }
                                )
                            }
                        }
                    }
                }

                // Surfaces if allowed
                if (type.allowsSurfaces) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.finding_surfaces),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        val selectedTeeth = selection.selected
                        val occlusalLabel = when {
                            selectedTeeth.isNotEmpty() && selectedTeeth.all { com.aoclinic.app.domain.model.ToothKnowledge.isAnterior(it) } ->
                                stringResource(R.string.surface_incisal)
                            selectedTeeth.isNotEmpty() && selectedTeeth.all { com.aoclinic.app.domain.model.ToothKnowledge.isPosterior(it) } ->
                                stringResource(R.string.surface_occlusal_only)
                            else -> stringResource(R.string.surface_occlusal)
                        }

                        val surfaceList = listOf(
                            "M" to stringResource(R.string.surface_mesial),
                            "D" to stringResource(R.string.surface_distal),
                            "O" to occlusalLabel,
                            "B" to stringResource(R.string.surface_buccal),
                            "L" to stringResource(R.string.surface_lingual)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            surfaceList.forEach { (code, label) ->
                                val isSel = code in selectedSurfaces
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        selectedSurfaces = if (isSel) selectedSurfaces - code else selectedSurfaces + code
                                    },
                                    label = { Text(label, fontSize = 13.sp) }
                                )
                            }
                        }

                        if (type.id in setOf("caries", "secondary_caries", "defective_restoration", "existing_filling") && selectedTeeth.size == 1) {
                            val fdi = selectedTeeth.first()
                            val gvClassResult = remember(fdi, selectedSurfaces) {
                                com.aoclinic.app.domain.model.ToothKnowledge.classify(fdi, selectedSurfaces)
                            }
                            if (gvClassResult.classCode != null) {
                                Text(
                                    text = stringResource(R.string.gv_class, gvClassResult.classCode),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AoTheme.colors.primary
                                )
                            }
                        }
                    }
                }

                // Group Scope options or hint
                if (showGroupOptions) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { applyAsGeneral = true }
                        ) {
                            RadioButton(selected = applyAsGeneral, onClick = { applyAsGeneral = true })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.finding_apply_general), fontSize = 14.sp, color = AoTheme.colors.ink)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { applyAsGeneral = false }
                        ) {
                            RadioButton(selected = !applyAsGeneral, onClick = { applyAsGeneral = false })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.finding_apply_each), fontSize = 14.sp, color = AoTheme.colors.ink)
                        }
                    }
                } else if (showPerToothHint) {
                    Text(
                        text = stringResource(R.string.finding_per_tooth_hint),
                        fontSize = 12.sp,
                        color = AoTheme.colors.warning
                    )
                }

                // Exam Date Picker
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.finding_exam_date),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    val dateFormatted = remember(examDate) {
                        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(examDate))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = dateFormatted, fontSize = 14.sp, color = AoTheme.colors.primary, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(imageVector = Icons.Default.DateRange, contentDescription = null, tint = AoTheme.colors.primary)
                    }
                }

                // Note Field
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.finding_note) + if (type.noteRequired) " *" else "",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 500) note = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        placeholder = {
                            if (type.noteRequired) {
                                Text(stringResource(R.string.finding_note_required))
                            }
                        }
                    )
                    Text(
                        text = "${note.length}/500",
                        fontSize = 11.sp,
                        color = AoTheme.colors.muted,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                }

                // Save Button
                AoButton(
                    text = stringResource(R.string.finding_save),
                    onClick = {
                        val requests = mutableListOf<NewFinding>()
                        val surfacesList = selectedSurfaces.toList()

                        if (isGroupScope && allowsGroupScope && applyAsGeneral) {
                            requests.add(
                                NewFinding(
                                    scope = scope,
                                    teeth = emptyList(), // General findings omit teeth list
                                    quadrant = targetQuadrant,
                                    arch = targetArch,
                                    typeId = type.id,
                                    surfaces = surfacesList,
                                    severityId = selectedSeverity,
                                    note = note.takeIf { it.isNotBlank() },
                                    examDate = examDate
                                )
                            )
                        } else {
                            selection.selected.forEach { fdi ->
                                requests.add(
                                    NewFinding(
                                        scope = FindingScope.TOOTH,
                                        teeth = listOf(fdi),
                                        typeId = type.id,
                                        surfaces = surfacesList,
                                        severityId = selectedSeverity,
                                        note = note.takeIf { it.isNotBlank() },
                                        examDate = examDate
                                    )
                                )
                            }
                        }
                        onSaveFindings(requests)
                    },
                    enabled = isSaveValid,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = examDate,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= System.currentTimeMillis()
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { examDate = it }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.patient_updated))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
