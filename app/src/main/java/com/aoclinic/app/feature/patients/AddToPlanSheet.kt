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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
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
import com.aoclinic.app.domain.model.ApplicabilityResult
import com.aoclinic.app.domain.model.DraftState
import com.aoclinic.app.domain.model.FamilyKind
import com.aoclinic.app.domain.model.FamilyRules
import com.aoclinic.app.domain.model.Finding
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.PlanBuilder
import com.aoclinic.app.domain.model.PlanContext
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.PlanItemStatus
import com.aoclinic.app.domain.model.PlanRules
import com.aoclinic.app.domain.model.PriceCatalog
import com.aoclinic.app.domain.model.PriceFamily
import com.aoclinic.app.domain.model.PriceRow
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureKey
import com.aoclinic.app.domain.model.RuleFlag
import com.aoclinic.app.domain.model.RuleLevel
import com.aoclinic.app.domain.model.SelectableTeeth
import com.aoclinic.app.domain.model.StartGate
import com.aoclinic.app.domain.model.StartGateCheck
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
    findings: List<Finding> = emptyList(),
    procedures: List<Procedure> = emptyList(),
    patientAgeYears: Int = 18,
    notation: ToothNotation,
    isArabic: Boolean,
    priceRows: Map<String, PriceRow>,
    onDismissRequest: () -> Unit,
    onAddItems: (List<PlanItemDraft>) -> Unit,
    isStartNow: Boolean = false,
    onStartNow: (List<PlanItemDraft>) -> Unit = {},
    onAddOnly: ((List<PlanItemDraft>) -> Unit)? = null,
    onContinueProcedure: (Procedure) -> Unit = {},
    initialFamilyId: String? = null,
    initialSelections: Map<String, String> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectionText = remember(selection.selected, selectableTeeth, notation, isArabic) {
        ToothSelectionFormatter.formatSelection(selection.selected, selectableTeeth.all, notation, context)
    }

    val planContext = remember(patientAgeYears, findings, existingPlanItems, selectableTeeth) {
        PlanContext.build(patientAgeYears, findings, existingPlanItems, emptySet())
    }

    val isMixedDentition = remember(selection.selected) {
        val hasPerm = selection.selected.any { it < 50 }
        val hasPrim = selection.selected.any { it >= 50 }
        hasPerm && hasPrim
    }

    val selectedTeethPlanItemCount = remember(selection.selected, existingPlanItems) {
        existingPlanItems.filter { it.status != PlanItemStatus.CANCELLED && it.teeth.any { t -> t in selection.selected } }.size
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFamily by remember { mutableStateOf<PriceFamily?>(initialFamilyId?.let { PriceCatalog.familyById(it) }) }
    var selections by remember { mutableStateOf<Map<String, String>>(if (initialFamilyId != null) initialSelections else emptyMap()) }
    var manualPrices by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var manualReasons by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }

    val families = remember { PriceCatalog.FAMILIES }
    val filteredFamilies = remember(searchQuery, selection.selected, planContext, isArabic) {
        families.filter { fam ->
            val name = fam.name.forLocale(isArabic)
            val nameEn = fam.name.en
            val matchesSearch = searchQuery.isBlank() || name.contains(searchQuery, ignoreCase = true) || nameEn.contains(searchQuery, ignoreCase = true)
            if (!matchesSearch) return@filter false

            val def = FamilyRules.get(fam.id)
            when (def.kind) {
                FamilyKind.GENERAL -> true
                FamilyKind.ARCH, FamilyKind.TOOTH, FamilyKind.TOOTH_ADDON -> {
                    val app = PlanRules.applicability(fam.id, selection.selected.sorted(), planContext)
                    app.applicable.isNotEmpty()
                }
            }
        }
    }

    val applicabilityResult = remember(selectedFamily, selection.selected, selections, planContext) {
        if (selectedFamily == null) ApplicabilityResult(emptyList(), emptyList())
        else PlanRules.applicability(selectedFamily!!.id, selection.selected.sorted(), planContext, selections = selections)
    }

    val drafts = remember(selectedFamily, applicabilityResult.applicable, selections, priceRows, isArabic, planContext) {
        if (selectedFamily == null) emptyList()
        else {
            val famDef = FamilyRules.get(selectedFamily!!.id)
            val teethForDrafts = when (famDef.kind) {
                FamilyKind.ARCH, FamilyKind.GENERAL -> selection.selected.sorted()
                FamilyKind.TOOTH, FamilyKind.TOOTH_ADDON -> applicabilityResult.applicable
            }
            PlanBuilder.buildDrafts(
                family = selectedFamily!!,
                teeth = teethForDrafts,
                selections = selections,
                rows = priceRows,
                isArabic = isArabic,
                ctx = planContext
            )
        }
    }

    val draftFlags = remember(drafts, selections, planContext, priceRows, manualPrices, patientAgeYears) {
        drafts.mapIndexed { idx, draft ->
            val listPrice = draft.priceAmount
            val manPrice = manualPrices[idx]?.toDoubleOrNull()
            val listPriceFmt = if (listPrice != null) "${listPrice.toInt()} ${if (isArabic) "ج.م" else "EGP"}" else null
            val pInfo = Triple(manPrice, listPrice, listPriceFmt)

            PlanRules.flags(
                familyId = draft.familyId,
                selections = selections,
                teeth = draft.teeth,
                scope = draft.scope,
                ageYears = patientAgeYears,
                priceInfo = pInfo,
                ctx = planContext
            )
        }
    }

    val draftGates = remember(drafts, procedures, isStartNow) {
        drafts.map { draft ->
            if (isStartNow) {
                val key = ProcedureKey.fromPlanItemDraft(draft)
                StartGate.check(procedures, emptySet(), key)
            } else StartGateCheck.Allowed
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
    val startableIndices = remember(drafts, includedDrafts, draftGates) {
        drafts.indices.filter { idx ->
            val isInc = includedDrafts[idx] ?: true
            if (!isInc) return@filter false
            draftGates[idx] !is StartGateCheck.AlreadyOpen
        }
    }
    val includedIndices = drafts.indices.filter { includedDrafts[it] == true }

    val allPricesPresent = if (isStartNow) {
        startableIndices.all { idx ->
            val draft = drafts[idx]
            val manualAmt = manualPrices[idx]?.toDoubleOrNull()
            (manualAmt != null || draft.priceAmount != null)
        }
    } else true

    val isReadyToSave = selectedFamily != null && drafts.isNotEmpty() && !hasUnresolved && (if (isStartNow) startableIndices.isNotEmpty() else includedIndices.isNotEmpty()) && allPricesPresent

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

            if (isMixedDentition) {
                Text(
                    text = stringResource(R.string.plan_mixed_dentition_hint),
                    fontSize = 12.sp,
                    color = AoTheme.colors.muted
                )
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

                if (applicabilityResult.notApplicable.isNotEmpty()) {
                    var isNotAppExpanded by remember { mutableStateOf(false) }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isNotAppExpanded = !isNotAppExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.plan_not_applicable) + " (${applicabilityResult.notApplicable.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AoTheme.colors.muted
                            )
                            Icon(
                                imageVector = if (isNotAppExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = AoTheme.colors.muted
                            )
                        }
                        if (isNotAppExpanded) {
                            applicabilityResult.notApplicable.forEach { (fdi, reasonCode) ->
                                val reasonRes = when (reasonCode) {
                                    "WRONG_DENTITION_PRIMARY" -> R.string.plan_reason_wrong_dentition_primary
                                    "WRONG_DENTITION_PERMANENT" -> R.string.plan_reason_wrong_dentition_permanent
                                    "TOOTH_ABSENT" -> R.string.plan_reason_tooth_absent
                                    "TOOTH_IS_IMPLANT" -> R.string.plan_reason_tooth_is_implant
                                    "NO_PERMANENT_TEETH" -> R.string.plan_reason_no_permanent_teeth
                                    "VALUE_NOT_ALLOWED" -> R.string.plan_reason_value_not_allowed
                                    else -> R.string.plan_not_applicable
                                }
                                val toothStr = if (fdi > 0) "${ToothNumbering.display(fdi, notation)}: " else ""
                                Text(
                                    text = "$toothStr${stringResource(reasonRes)}",
                                    fontSize = 11.sp,
                                    color = AoTheme.colors.muted
                                )
                            }
                        }
                    }
                }

                val activeDims = fam.dimensionIds.filter { !it.startsWith("tooth") }
                activeDims.forEach { dimId ->
                    val dim = PriceCatalog.dimensionById(dimId)
                    if (dim != null) {
                        val availableTeeth = selection.selected.ifEmpty { setOf(11) }
                        val allowedValues = dim.values.filter { v ->
                            availableTeeth.any { fdi ->
                                com.aoclinic.app.domain.model.DimensionRules.allowed(fam.id, dimId, v.id, fdi) != com.aoclinic.app.domain.model.DimensionVerdict.IMPOSSIBLE
                            }
                        }

                        if (allowedValues.isNotEmpty()) {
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
                                    allowedValues.forEach { v ->
                                        val isSel = selections[dimId] == v.id
                                        val isUnusual = availableTeeth.any { fdi ->
                                            com.aoclinic.app.domain.model.DimensionRules.allowed(fam.id, dimId, v.id, fdi) == com.aoclinic.app.domain.model.DimensionVerdict.UNUSUAL
                                        }
                                        FilterChip(
                                            selected = isSel,
                                            onClick = {
                                                selections = selections.toMutableMap().apply { put(dimId, v.id) }
                                            },
                                            label = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(v.label.forLocale(isArabic), fontSize = 13.sp)
                                                    if (isUnusual) {
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Icon(
                                                            imageVector = Icons.Default.Warning,
                                                            contentDescription = null,
                                                            tint = AoTheme.colors.warning
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (fam.id == "complete_denture") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = if (isArabic) "القوس" else "Arch", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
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
                    Text(text = if (isArabic) "اختر الأسنان أو الإعدادات." else "Please select teeth or configuration.", fontSize = 12.sp, color = AoTheme.colors.muted)
                } else {
                    var totalSum = 0.0

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        drafts.forEachIndexed { idx, draft ->
                            val manualAmt = manualPrices[idx]?.toDoubleOrNull()
                            val effectivePrice = manualAmt ?: draft.priceAmount
                            val isInc = includedDrafts[idx] ?: true
                            val gate = draftGates[idx]
                            val isAlreadyOpen = gate is StartGateCheck.AlreadyOpen

                            if (isInc && effectivePrice != null && !isAlreadyOpen) {
                                totalSum += effectivePrice
                            }

                            val label = when {
                                draft.teeth.isNotEmpty() -> draft.teeth.joinToString(", ") { ToothNumbering.display(it, notation) }
                                draft.arch != null -> draft.arch
                                else -> fam.name.forLocale(isArabic)
                            }

                            val existing = draftDuplicates[idx]
                            val flags = draftFlags[idx]

                            AoCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isAlreadyOpen && gate is StartGateCheck.AlreadyOpen) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AoPill(
                                                text = stringResource(R.string.start_tag_already_open),
                                                tone = AoPillTone.Info
                                            )
                                            val openProcId = gate.existingProcedureId
                                            val openProc = remember(openProcId, procedures) {
                                                procedures.firstOrNull { it.id == openProcId }
                                            }
                                            if (openProc != null) {
                                                TextButton(
                                                    onClick = {
                                                        onDismissRequest()
                                                        onContinueProcedure(openProc)
                                                    }
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.procedure_continue_existing),
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AoTheme.colors.primary
                                                    )
                                                }
                                            }
                                        }
                                    } else if (existing != null) {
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

                                    if (flags.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            flags.forEach { flag ->
                                                val flagText = getFlagText(flag)
                                                val tone = if (flag.level == RuleLevel.WARN) AoPillTone.Warning else AoPillTone.Info
                                                val icon = if (flag.level == RuleLevel.WARN) Icons.Default.Warning else Icons.Default.Info

                                                AoPill(
                                                    text = flagText,
                                                    tone = tone,
                                                    icon = icon
                                                )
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
                                            "${effectivePrice.toInt()} ${if (isArabic) "ج.م" else "EGP"}"
                                        } else {
                                            stringResource(R.string.plan_no_price)
                                        }
                                        Text(text = priceText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.primary)
                                    }

                                    if (!isAlreadyOpen && (draft.draftState == DraftState.NO_PRICE || draft.draftState == DraftState.NEEDS_SELECTION || manualAmt == null)) {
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
                        Text(text = if (isArabic) "الإجمالي:" else "Total Preview:", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                        Text(text = "${totalSum.toInt()} ${if (isArabic) "ج.م" else "EGP"}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)
                    }
                }

                // Confirm Add Button
                AoButton(
                    text = stringResource(if (isStartNow) R.string.start_now_confirm else R.string.plan_add_confirm),
                    onClick = {
                        val validIndices = if (isStartNow) startableIndices else includedIndices
                        val finalDrafts = validIndices.map { idx ->
                            val draft = drafts[idx]
                            val manAmt = manualPrices[idx]?.toDoubleOrNull()
                            val manReason = manualReasons[idx]
                            draft.copy(
                                manualPrice = manAmt,
                                manualPriceReason = manReason ?: if (manAmt != null) "Manual price" else null
                            )
                        }
                        if (isStartNow) {
                            onStartNow(finalDrafts)
                        } else {
                            onAddItems(finalDrafts)
                        }
                    },
                    enabled = isReadyToSave,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isStartNow && onAddOnly != null) {
                    AoButton(
                        text = com.aoclinic.app.domain.model.Bilingual("Add to plan only", "إضافة للخطة فقط").forLocale(isArabic),
                        onClick = {
                            onAddOnly(includedIndices.map { i ->
                                val m = manualPrices[i]?.toDoubleOrNull()
                                drafts[i].copy(manualPrice = m, manualPriceReason = manualReasons[i] ?: m?.let { "Manual price" })
                            })
                        },
                        enabled = selectedFamily != null && !hasUnresolved && includedIndices.isNotEmpty() && allPricesPresent,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun getFlagText(flag: RuleFlag): String {
    val stringRes: Int? = when (flag.code) {
        "already_rct" -> R.string.flag_already_rct
        "retreat_without_rct" -> R.string.flag_retreat_without_rct
        "addon_without_base" -> R.string.flag_addon_without_base
        "vpt_not_suitable" -> R.string.flag_vpt_not_suitable
        "vpt_on_rct" -> R.string.flag_vpt_on_rct
        "pedo_pulpotomy_necrotic" -> R.string.flag_pedo_pulpotomy_necrotic
        "immature_only" -> R.string.flag_immature_only
        "denture_young" -> R.string.flag_denture_young
        "apico_without_lesion" -> R.string.flag_apico_without_lesion
        "impacted_without_finding" -> R.string.flag_impacted_without_finding
        "filling_on_crown" -> R.string.flag_filling_on_crown
        "crown_needs_rct" -> R.string.flag_crown_needs_rct
        "crown_needs_caries_tx" -> R.string.flag_crown_needs_caries_tx
        "post_without_rct" -> R.string.flag_post_without_rct
        "veneer_posterior" -> R.string.flag_veneer_posterior
        "procedure_on_unerupted" -> R.string.flag_procedure_on_unerupted
        "procedure_on_retained_root" -> R.string.flag_procedure_on_retained_root
        "bridge_no_pontic" -> R.string.flag_bridge_no_pontic
        "bridge_not_contiguous" -> R.string.flag_bridge_not_contiguous
        "partial_teeth_present" -> R.string.flag_partial_teeth_present
        "complete_denture_many_teeth" -> R.string.flag_complete_denture_many_teeth
        "conflict_extraction" -> R.string.flag_conflict_extraction
        "tooth_now_absent" -> R.string.flag_tooth_now_absent
        "finding_resolved" -> R.string.flag_finding_resolved
        "price_zero" -> R.string.flag_price_zero
        "price_far_from_list" -> R.string.flag_price_far_from_list
        "sequence_rct_first" -> R.string.flag_sequence_rct_first
        "extraction_replacement_hint" -> R.string.flag_extraction_replacement_hint
        "dimension_unusual" -> R.string.flag_dimension_unusual
        "endocrown_without_rct" -> R.string.flag_endocrown_without_rct
        else -> null
    }
    return if (stringRes != null) {
        if (flag.args.isNotEmpty()) stringResource(stringRes, *flag.args.toTypedArray())
        else stringResource(stringRes)
    } else flag.code
}
