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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.chart.ToothSelectionFormatter
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.DraftState
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.PlanBuilder
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.PlanItemStatus
import com.aoclinic.app.domain.model.PriceCatalog
import com.aoclinic.app.domain.model.PriceFamily
import com.aoclinic.app.domain.model.PriceRow
import com.aoclinic.app.domain.model.SelectableTeeth
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering
import com.aoclinic.app.domain.model.ToothSelectionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlanSheet(
    sheetState: SheetState,
    selection: ToothSelectionState,
    selectableTeeth: SelectableTeeth,
    existingPlanItems: List<PlanItem>,
    notation: ToothNotation,
    isArabic: Boolean,
    priceRows: Map<String, PriceRow>,
    onDismissRequest: () -> Unit,
    onAddItems: (List<PlanItemDraft>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectionText = remember(selection.selected, selectableTeeth, notation, isArabic) {
        ToothSelectionFormatter.formatSelection(selection.selected, selectableTeeth.all, notation, context)
    }

    val selectedTeethPlanItemCount = remember(selection.selected, existingPlanItems) {
        existingPlanItems.filter { it.status != PlanItemStatus.CANCELLED && it.teeth.any { t -> t in selection.selected } }.size
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFamily by remember { mutableStateOf<PriceFamily?>(null) }
    var selections by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var manualPrices by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var manualReasons by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }

    val families = remember { PriceCatalog.FAMILIES }
    val filteredFamilies = remember(searchQuery, isArabic) {
        families.filter { fam ->
            val name = fam.name.forLocale(isArabic)
            val nameEn = fam.name.en
            searchQuery.isBlank() || name.contains(searchQuery, ignoreCase = true) || nameEn.contains(searchQuery, ignoreCase = true)
        }
    }

    val drafts = remember(selectedFamily, selection.selected, selections, priceRows, isArabic) {
        if (selectedFamily == null) emptyList()
        else {
            PlanBuilder.buildDrafts(
                family = selectedFamily!!,
                teeth = selection.selected.sorted(),
                selections = selections,
                rows = priceRows,
                isArabic = isArabic
            )
        }
    }

    val draftDuplicates = remember(drafts, existingPlanItems) {
        drafts.map { draft ->
            existingPlanItems.firstOrNull { existing ->
                if (existing.status == PlanItemStatus.CANCELLED) return@firstOrNull false
                if (draft.familyId != existing.familyId) return@firstOrNull false

                if (draft.teeth.isNotEmpty()) {
                    draft.teeth.toSet() == existing.teeth.toSet()
                } else if (draft.arch != null) {
                    existing.scope == FindingScope.ARCH && draft.arch == existing.arch
                } else if (draft.scope == FindingScope.FULL_MOUTH) {
                    existing.scope == FindingScope.FULL_MOUTH
                } else if (draft.quadrant != null) {
                    existing.scope == FindingScope.QUADRANT && draft.quadrant == existing.quadrant
                } else false
            }
        }
    }

    var includedDrafts by remember(drafts, draftDuplicates) {
        mutableStateOf(
            drafts.indices.associateWith { idx ->
                val existing = draftDuplicates[idx]
                if (existing != null && existing.status != PlanItemStatus.DECLINED) {
                    false
                } else {
                    true
                }
            }
        )
    }

    val hasUnresolved = drafts.any { it.draftState == DraftState.NEEDS_SELECTION }
    val includedIndices = drafts.indices.filter { includedDrafts[it] == true }
    val isReadyToSave = selectedFamily != null && drafts.isNotEmpty() && !hasUnresolved && includedIndices.isNotEmpty()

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
                        text = stringResource(R.string.plan_pick_procedure),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Text(
                        text = selectionText,
                        fontSize = 13.sp,
                        color = AoTheme.colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onDismissRequest) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = AoTheme.colors.ink)
                }
            }

            if (selectedTeethPlanItemCount > 0) {
                AoPill(
                    text = stringResource(R.string.plan_existing_hint, selectedTeethPlanItemCount),
                    tone = AoPillTone.Warning
                )
            }

            if (selectedFamily == null) {
                // Step 1: Search & Family selection
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.plan_search_hint)) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredFamilies.forEach { family ->
                        AoCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedFamily = family
                                    selections = emptyMap()
                                    manualPrices = emptyMap()
                                    manualReasons = emptyMap()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = family.name.forLocale(isArabic),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AoTheme.colors.ink
                                )
                                AoPill(text = family.groupId, tone = AoPillTone.Info)
                            }
                        }
                    }
                }
            } else {
                // Step 2: Configure family dimensions & preview drafts
                val fam = selectedFamily!!

                AoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = fam.name.forLocale(isArabic),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        TextButton(onClick = { selectedFamily = null }) {
                            Text(
                                text = stringResource(R.string.finding_change_type),
                                color = AoTheme.colors.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val activeDims = fam.dimensionIds.filter { !it.startsWith("tooth") }
                activeDims.forEach { dimId ->
                    val dim = PriceCatalog.dimensionById(dimId)
                    if (dim != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = dim.label.forLocale(isArabic),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AoTheme.colors.ink
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                dim.values.forEach { v ->
                                    val isSel = selections[dimId] == v.id
                                    FilterChip(
                                        selected = isSel,
                                        onClick = {
                                            selections = selections.toMutableMap().apply { put(dimId, v.id) }
                                        },
                                        label = { Text(v.label.forLocale(isArabic), fontSize = 13.sp) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (fam.id == "complete_denture") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "Arch", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val currentArch = selections["arch"] ?: "upper"
                            FilterChip(
                                selected = currentArch.contains("upper"),
                                onClick = {
                                    selections = selections.toMutableMap().apply { put("arch", "upper") }
                                },
                                label = { Text(stringResource(R.string.selection_upper_arch), fontSize = 13.sp) }
                            )
                            FilterChip(
                                selected = currentArch.contains("lower"),
                                onClick = {
                                    selections = selections.toMutableMap().apply { put("arch", "lower") }
                                },
                                label = { Text(stringResource(R.string.selection_lower_arch), fontSize = 13.sp) }
                            )
                        }
                    }
                }

                if (fam.id == "partial_denture") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = stringResource(R.string.plan_missing_teeth_count), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                        val missingCount = selections["missing_count"] ?: selection.selected.size.toString()
                        OutlinedTextField(
                            value = missingCount,
                            onValueChange = { newVal ->
                                if (newVal.all { it.isDigit() }) {
                                    selections = selections.toMutableMap().apply { put("missing_count", newVal) }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Preview Drafts
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.plan_preview),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )

                if (drafts.isEmpty()) {
                    Text(text = "Please select teeth or configuration.", fontSize = 12.sp, color = AoTheme.colors.muted)
                } else {
                    var totalSum = 0.0

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        drafts.forEachIndexed { idx, draft ->
                            val manualAmt = manualPrices[idx]?.toDoubleOrNull()
                            val effectivePrice = manualAmt ?: draft.priceAmount
                            val isInc = includedDrafts[idx] ?: true
                            if (isInc && effectivePrice != null) totalSum += effectivePrice

                            val label = when {
                                draft.teeth.isNotEmpty() -> draft.teeth.joinToString(", ") { ToothNumbering.display(it, notation) }
                                draft.arch != null -> draft.arch
                                else -> fam.name.forLocale(isArabic)
                            }

                            val existing = draftDuplicates[idx]

                            AoCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (existing != null) {
                                        val (statusRes, _) = when (existing.status) {
                                            PlanItemStatus.PROPOSED -> R.string.plan_status_proposed to AoPillTone.Warning
                                            PlanItemStatus.ACCEPTED -> R.string.plan_status_accepted to AoPillTone.Success
                                            PlanItemStatus.DECLINED -> R.string.plan_status_declined to AoPillTone.Neutral
                                            PlanItemStatus.DEFERRED -> R.string.plan_status_deferred to AoPillTone.Info
                                            PlanItemStatus.IN_PROGRESS -> R.string.plan_status_in_progress to AoPillTone.Info
                                            PlanItemStatus.COMPLETED -> R.string.plan_status_completed to AoPillTone.Success
                                            PlanItemStatus.CANCELLED -> R.string.plan_status_cancelled to AoPillTone.Neutral
                                        }
                                        val tagText = when (existing.status) {
                                            PlanItemStatus.PROPOSED, PlanItemStatus.ACCEPTED, PlanItemStatus.DEFERRED, PlanItemStatus.IN_PROGRESS ->
                                                stringResource(R.string.plan_dup_in_plan, stringResource(statusRes))
                                            PlanItemStatus.COMPLETED -> stringResource(R.string.plan_dup_done)
                                            PlanItemStatus.DECLINED -> stringResource(R.string.plan_dup_declined)
                                            PlanItemStatus.CANCELLED -> null
                                        }

                                        if (tagText != null) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                AoPill(
                                                    text = tagText,
                                                    tone = if (existing.status == PlanItemStatus.DECLINED) AoPillTone.Info else AoPillTone.Warning
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.clickable {
                                                        includedDrafts = includedDrafts.toMutableMap().apply { put(idx, !isInc) }
                                                    }
                                                ) {
                                                    Checkbox(
                                                        checked = isInc,
                                                        onCheckedChange = { chk ->
                                                            includedDrafts = includedDrafts.toMutableMap().apply { put(idx, chk) }
                                                        }
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = stringResource(R.string.plan_add_anyway),
                                                        fontSize = 12.sp,
                                                        color = AoTheme.colors.ink
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                                        val priceText = if (effectivePrice != null) {
                                            "${effectivePrice.toInt()} EGP"
                                        } else {
                                            stringResource(R.string.plan_no_price)
                                        }
                                        Text(text = priceText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.primary)
                                    }

                                    if (draft.draftState == DraftState.NO_PRICE || draft.draftState == DraftState.NEEDS_SELECTION || manualAmt == null) {
                                        OutlinedTextField(
                                            value = manualPrices[idx] ?: "",
                                            onValueChange = { v ->
                                                manualPrices = manualPrices.toMutableMap().apply { put(idx, v) }
                                            },
                                            placeholder = { Text(stringResource(R.string.plan_manual_price)) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Total Preview:", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                        Text(text = "${totalSum.toInt()} EGP", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)
                    }
                }

                // Confirm Add Button
                AoButton(
                    text = stringResource(R.string.plan_add_confirm),
                    onClick = {
                        val finalDrafts = includedIndices.map { idx ->
                            val draft = drafts[idx]
                            val manAmt = manualPrices[idx]?.toDoubleOrNull()
                            val manReason = manualReasons[idx]
                            draft.copy(
                                manualPrice = manAmt,
                                manualPriceReason = manReason ?: if (manAmt != null) "Manual price" else null
                            )
                        }
                        onAddItems(finalDrafts)
                    },
                    enabled = isReadyToSave,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
