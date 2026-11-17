package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Checkbox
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
import com.aoclinic.app.domain.model.FindingKind
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.FindingType
import com.aoclinic.app.domain.model.NewFinding
import com.aoclinic.app.domain.model.SelectableTeeth
import com.aoclinic.app.domain.model.SelectionScope
import com.aoclinic.app.domain.model.ToothKnowledge
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothScopeDetector
import com.aoclinic.app.domain.model.ToothSelectionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FindingTypeDetailState(
    val severityId: String? = null,
    val surfaces: Set<String> = emptySet(),
    val note: String = "",
    val applyAsGeneral: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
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
    var selectedTypeIds by remember { mutableStateOf(setOf<String>()) }
    var detailsMap by remember { mutableStateOf(mapOf<String, FindingTypeDetailState>()) }
    var examDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val pulpTypes = setOf("pulpitis_reversible", "pulpitis_irreversible", "pulp_necrosis")
    val missingTypes = setOf("missing", "extracted")

    val isMissingSelected = selectedTypeIds.any { it in missingTypes }
    val isOtherTypeSelected = selectedTypeIds.any { it !in missingTypes }

    val selectedTypesList = remember(selectedTypeIds) {
        selectedTypeIds.mapNotNull { FindingCatalog.getType(it) }
    }

    val isAllValid = selectedTypesList.isNotEmpty() && selectedTypesList.all { type ->
        val detail = detailsMap[type.id] ?: FindingTypeDetailState()
        !type.noteRequired || detail.note.isNotBlank()
    } && examDate <= System.currentTimeMillis()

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

            // Search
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

            val observations = filteredTypes.filter { it.kind == FindingKind.OBSERVATION }
            val diagnoses = filteredTypes.filter { it.kind == FindingKind.DIAGNOSIS }
            val existing = filteredTypes.filter { it.kind == FindingKind.EXISTING }

            // Function to toggle selection
            val onToggleType = { type: FindingType ->
                val typeId = type.id
                val isSelected = typeId in selectedTypeIds

                if (isSelected) {
                    selectedTypeIds = selectedTypeIds - typeId
                    detailsMap = detailsMap - typeId
                } else {
                    var newSet = selectedTypeIds

                    // Mutual exclusions
                    if (typeId in missingTypes) {
                        newSet = setOf(typeId)
                        detailsMap = emptyMap()
                    } else if (isMissingSelected) {
                        newSet = selectedTypeIds - missingTypes + typeId
                    } else {
                        if (typeId in pulpTypes) {
                            newSet = (newSet - pulpTypes) + typeId
                        } else {
                            newSet = newSet + typeId
                        }
                    }

                    selectedTypeIds = newSet
                    if (typeId !in detailsMap) {
                        detailsMap = detailsMap + (typeId to FindingTypeDetailState(
                            severityId = type.severitySet?.options?.firstOrNull()?.id
                        ))
                    }
                }
            }

            if (isMissingSelected || isOtherTypeSelected) {
                if (isMissingSelected) {
                    Text(
                        text = stringResource(R.string.finding_excluded_hint),
                        fontSize = 12.sp,
                        color = AoTheme.colors.warning
                    )
                }
            }

            // Group 1: Findings
            if (observations.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.finding_group_observations),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    observations.forEach { type ->
                        val isSel = type.id in selectedTypeIds
                        val isDisabled = (isMissingSelected && type.id !in missingTypes) || (isOtherTypeSelected && type.id in missingTypes)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable(enabled = !isDisabled) { onToggleType(type) }
                        ) {
                            Checkbox(
                                checked = isSel,
                                onCheckedChange = { onToggleType(type) },
                                enabled = !isDisabled
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = type.name.forLocale(isArabic),
                                fontSize = 14.sp,
                                color = if (isDisabled) AoTheme.colors.muted.copy(alpha = 0.5f) else AoTheme.colors.ink
                            )
                        }
                    }
                }
            }

            // Group 2: Diagnoses
            if (diagnoses.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.finding_group_diagnoses),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    diagnoses.forEach { type ->
                        val isSel = type.id in selectedTypeIds
                        val isDisabled = isMissingSelected

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable(enabled = !isDisabled) { onToggleType(type) }
                        ) {
                            Checkbox(
                                checked = isSel,
                                onCheckedChange = { onToggleType(type) },
                                enabled = !isDisabled
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = type.name.forLocale(isArabic),
                                fontSize = 14.sp,
                                color = if (isDisabled) AoTheme.colors.muted.copy(alpha = 0.5f) else AoTheme.colors.ink
                            )
                        }
                    }
                }
            }

            // Group 3: Existing
            if (existing.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.finding_group_existing),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    existing.forEach { type ->
                        val isSel = type.id in selectedTypeIds
                        val isDisabled = isMissingSelected

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable(enabled = !isDisabled) { onToggleType(type) }
                        ) {
                            Checkbox(
                                checked = isSel,
                                onCheckedChange = { onToggleType(type) },
                                enabled = !isDisabled
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = type.name.forLocale(isArabic),
                                fontSize = 14.sp,
                                color = if (isDisabled) AoTheme.colors.muted.copy(alpha = 0.5f) else AoTheme.colors.ink
                            )
                        }
                    }
                }
            }

            // Selected Types Detail Cards
            if (selectedTypesList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Selected details (${selectedTypesList.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )

                selectedTypesList.forEach { type ->
                    val detail = detailsMap[type.id] ?: FindingTypeDetailState()

                    AoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = type.name.forLocale(isArabic),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AoTheme.colors.ink
                                )
                                IconButton(onClick = { onToggleType(type) }) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = AoTheme.colors.danger)
                                }
                            }

                            // Severity
                            type.severitySet?.let { severitySet ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    severitySet.options.forEach { opt ->
                                        FilterChip(
                                            selected = detail.severityId == opt.id,
                                            onClick = {
                                                detailsMap = detailsMap + (type.id to detail.copy(severityId = opt.id))
                                            },
                                            label = { Text(opt.name.forLocale(isArabic), fontSize = 12.sp) }
                                        )
                                    }
                                }
                            }

                            // Surfaces
                            if (type.allowsSurfaces) {
                                val selectedTeeth = selection.selected
                                val occlusalLabel = when {
                                    selectedTeeth.isNotEmpty() && selectedTeeth.all { ToothKnowledge.isAnterior(it) } ->
                                        stringResource(R.string.surface_incisal)
                                    selectedTeeth.isNotEmpty() && selectedTeeth.all { ToothKnowledge.isPosterior(it) } ->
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
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    surfaceList.forEach { (code, label) ->
                                        val isSurSel = code in detail.surfaces
                                        FilterChip(
                                            selected = isSurSel,
                                            onClick = {
                                                val newSurfaces = if (isSurSel) detail.surfaces - code else detail.surfaces + code
                                                detailsMap = detailsMap + (type.id to detail.copy(surfaces = newSurfaces))
                                            },
                                            label = { Text(label, fontSize = 12.sp) }
                                        )
                                    }
                                }

                                if (type.id in setOf("caries", "secondary_caries", "defective_restoration", "existing_filling") && selectedTeeth.size == 1) {
                                    val fdi = selectedTeeth.first()
                                    val gvClassResult = remember(fdi, detail.surfaces) {
                                        ToothKnowledge.classify(fdi, detail.surfaces)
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

                            // Note
                            OutlinedTextField(
                                value = detail.note,
                                onValueChange = { newNote ->
                                    if (newNote.length <= 500) {
                                        detailsMap = detailsMap + (type.id to detail.copy(note = newNote))
                                    }
                                },
                                placeholder = {
                                    Text(if (type.noteRequired) stringResource(R.string.finding_note_required) else "Note (optional)")
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Exam Date Picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .padding(vertical = 4.dp),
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

            // Sticky Save Button
            AoButton(
                text = stringResource(R.string.finding_save_n, selectedTypesList.size),
                onClick = {
                    val requests = mutableListOf<NewFinding>()
                    selectedTypesList.forEach { type ->
                        val detail = detailsMap[type.id] ?: FindingTypeDetailState()
                        val surfacesList = detail.surfaces.toList()

                        if (scope != FindingScope.TOOTH && detail.applyAsGeneral) {
                            requests.add(
                                NewFinding(
                                    scope = scope,
                                    teeth = emptyList(),
                                    quadrant = targetQuadrant,
                                    arch = targetArch,
                                    typeId = type.id,
                                    surfaces = surfacesList,
                                    severityId = detail.severityId,
                                    note = detail.note.takeIf { it.isNotBlank() },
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
                                        severityId = detail.severityId,
                                        note = detail.note.takeIf { it.isNotBlank() },
                                        examDate = examDate
                                    )
                                )
                            }
                        }
                    }
                    onSaveFindings(requests)
                },
                enabled = isAllValid,
                modifier = Modifier.fillMaxWidth()
            )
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
