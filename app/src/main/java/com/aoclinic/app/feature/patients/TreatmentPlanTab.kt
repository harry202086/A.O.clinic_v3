package com.aoclinic.app.feature.patients

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.Finding
import com.aoclinic.app.domain.model.FindingCatalog
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.PlanBuilder
import com.aoclinic.app.domain.model.PlanContext
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.PlanItemStatus
import com.aoclinic.app.domain.model.PlanRules
import com.aoclinic.app.domain.model.PlanSuggestions
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureKey
import com.aoclinic.app.domain.model.StartGate
import com.aoclinic.app.domain.model.StartGateCheck
import com.aoclinic.app.domain.model.PlanTotals
import com.aoclinic.app.domain.model.PriceCatalog
import com.aoclinic.app.domain.model.PriceResolution
import com.aoclinic.app.domain.model.PriceResolver
import com.aoclinic.app.domain.model.PriceRow
import com.aoclinic.app.domain.model.RuleFlag
import com.aoclinic.app.domain.model.RuleLevel
import com.aoclinic.app.domain.model.SuggestedOption
import com.aoclinic.app.domain.model.Suggestion
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering

@Composable
fun TreatmentPlanTab(
    items: List<PlanItem>,
    procedures: List<Procedure> = emptyList(),
    findings: List<Finding> = emptyList(),
    priceRows: Map<String, PriceRow> = emptyMap(),
    planContext: PlanContext,
    patientAgeYears: Int,
    effectiveRole: ClinicRole,
    notation: ToothNotation,
    isArabic: Boolean,
    onNavigateToTeethTabWithHighlight: (Set<Int>) -> Unit,
    onSetStatus: (itemId: String, status: PlanItemStatus, reason: String?) -> Unit,
    onSetStatusBatch: (itemIds: List<String>, status: PlanItemStatus, reason: String?) -> Unit,
    onSetManualPrice: (itemId: String, amount: Double, reason: String) -> Unit,
    onUpdateNote: (itemId: String, note: String?) -> Unit,
    onAddDrafts: (List<PlanItemDraft>) -> Unit = {},
    onSetPlanDismissedBatch: (findingIds: List<String>, dismissed: Boolean) -> Unit = { _, _ -> },
    onShowSnackbarMessage: (String) -> Unit = {},
    onStartProcedureFromPlan: (PlanItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val canManage = effectiveRole == ClinicRole.OWNER || effectiveRole == ClinicRole.DOCTOR
    val totals = remember(items) { PlanTotals.totals(items) }

    var selectedItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isSelectMode by remember { mutableStateOf(false) }

    var editingPriceItem by remember { mutableStateOf<PlanItem?>(null) }
    var editingNoteItem by remember { mutableStateOf<PlanItem?>(null) }
    var confirmBatchAction by remember { mutableStateOf<PlanItemStatus?>(null) }
    var confirmAcceptAll by remember { mutableStateOf(false) }

    var filterNeedsAttention by remember { mutableStateOf(false) }

    val attentionItemsCount = remember(items, planContext, patientAgeYears) {
        items.count { item ->
            (item.status == PlanItemStatus.PROPOSED || item.status == PlanItemStatus.ACCEPTED) &&
                    PlanRules.flags(item.familyId, item.selections, item.teeth, item.scope, patientAgeYears, Triple(item.priceAmount, null, null), planContext).any { it.level == RuleLevel.WARN }
        }
    }

    val displayItems = remember(items, filterNeedsAttention, planContext, patientAgeYears) {
        if (!filterNeedsAttention) items
        else items.filter { item ->
            (item.status == PlanItemStatus.PROPOSED || item.status == PlanItemStatus.ACCEPTED) &&
                    PlanRules.flags(item.familyId, item.selections, item.teeth, item.scope, patientAgeYears, Triple(item.priceAmount, null, null), planContext).any { it.level == RuleLevel.WARN }
        }
    }

    val proposedItems = remember(displayItems) { displayItems.filter { it.status == PlanItemStatus.PROPOSED } }
    val acceptedItems = remember(displayItems) { displayItems.filter { it.status in listOf(PlanItemStatus.ACCEPTED, PlanItemStatus.IN_PROGRESS, PlanItemStatus.COMPLETED) } }
    val deferredItems = remember(displayItems) { displayItems.filter { it.status == PlanItemStatus.DEFERRED } }
    val declinedItems = remember(displayItems) { displayItems.filter { it.status == PlanItemStatus.DECLINED } }
    val cancelledItems = remember(displayItems) { displayItems.filter { it.status == PlanItemStatus.CANCELLED } }

    var showCancelledSection by remember { mutableStateOf(false) }

    var pendingAcceptItemIds by remember { mutableStateOf<List<String>?>(null) }
    var pendingAcceptWarnings by remember { mutableStateOf<List<RuleFlag>>(emptyList()) }

    Column(
        modifier = modifier
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Suggestions Card (OWNER and DOCTOR only)
        if (canManage) {
            SuggestionsCard(
                findings = findings,
                items = items,
                procedures = procedures,
                planContext = planContext,
                patientAgeYears = patientAgeYears,
                isArabic = isArabic,
                notation = notation,
                priceRows = priceRows,
                onAddDrafts = onAddDrafts,
                onSetPlanDismissedBatch = onSetPlanDismissedBatch,
                onShowSnackbarMessage = onShowSnackbarMessage
            )
        }

        // Totals Card
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.tab_treatment_plan),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TotalColumn(label = stringResource(R.string.plan_total_proposed), amount = totals.proposedTotal)
                    TotalColumn(label = stringResource(R.string.plan_total_accepted), amount = totals.acceptedTotal)
                    TotalColumn(label = stringResource(R.string.plan_total_deferred), amount = totals.deferredTotal)
                    TotalColumn(label = stringResource(R.string.plan_total_declined), amount = totals.declinedTotal)
                }

                if (attentionItemsCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { filterNeedsAttention = !filterNeedsAttention },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.plan_attention_count, attentionItemsCount),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.warning
                        )
                        FilterChip(
                            selected = filterNeedsAttention,
                            onClick = { filterNeedsAttention = !filterNeedsAttention },
                            label = { Text(stringResource(R.string.plan_filter_attention), fontSize = 12.sp) }
                        )
                    }
                }

                if (totals.missingPriceCount > 0) {
                    AoPill(
                        text = stringResource(R.string.plan_items_without_price, totals.missingPriceCount),
                        tone = AoPillTone.Warning
                    )
                }

                if (canManage && items.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AoButton(
                            text = if (isSelectMode) "Exit Select" else stringResource(R.string.plan_select_mode),
                            onClick = {
                                isSelectMode = !isSelectMode
                                if (!isSelectMode) selectedItemIds = emptySet()
                            },
                            style = AoButtonStyle.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                        if (proposedItems.any { it.priceAmount != null }) {
                            AoButton(
                                text = stringResource(R.string.plan_accept_all),
                                onClick = { confirmAcceptAll = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (displayItems.isEmpty()) {
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.plan_empty),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Text(
                        text = stringResource(R.string.plan_empty_hint),
                        fontSize = 13.sp,
                        color = AoTheme.colors.muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val handleAcceptRequest = { targetIds: List<String> ->
                val itemsToAccept = items.filter { it.id in targetIds }
                val allWarnings = itemsToAccept.flatMap { itItem ->
                    PlanRules.flags(
                        familyId = itItem.familyId,
                        selections = itItem.selections,
                        teeth = itItem.teeth,
                        scope = itItem.scope,
                        ageYears = patientAgeYears,
                        priceInfo = Triple(itItem.priceAmount, null, null),
                        ctx = planContext
                    ).filter { it.level == RuleLevel.WARN }
                }

                if (allWarnings.isNotEmpty()) {
                    pendingAcceptItemIds = targetIds
                    pendingAcceptWarnings = allWarnings
                } else {
                    if (targetIds.size == 1) {
                        onSetStatus(targetIds.first(), PlanItemStatus.ACCEPTED, null)
                    } else {
                        onSetStatusBatch(targetIds, PlanItemStatus.ACCEPTED, null)
                    }
                }
            }

            val handleStartRequest = { targetItem: PlanItem ->
                val allWarnings = PlanRules.flags(
                    familyId = targetItem.familyId,
                    selections = targetItem.selections,
                    teeth = targetItem.teeth,
                    scope = targetItem.scope,
                    ageYears = patientAgeYears,
                    priceInfo = Triple(targetItem.priceAmount, null, null),
                    ctx = planContext
                ).filter { it.level == RuleLevel.WARN }

                if (allWarnings.isNotEmpty()) {
                    pendingAcceptItemIds = listOf(targetItem.id)
                    pendingAcceptWarnings = allWarnings
                } else {
                    onStartProcedureFromPlan(targetItem)
                }
            }

            // Sections
            PlanSection(title = stringResource(R.string.plan_total_proposed), list = proposedItems, findings = findings, planContext = planContext, patientAgeYears = patientAgeYears, isArabic = isArabic, notation = notation, canManage = canManage, showPrices = effectiveRole != ClinicRole.DOCTOR, isSelectMode = isSelectMode, selectedItemIds = selectedItemIds, onToggleSelect = { id -> selectedItemIds = if (id in selectedItemIds) selectedItemIds - id else selectedItemIds + id }, onSelectTooth = onNavigateToTeethTabWithHighlight, onEditPrice = { editingPriceItem = it }, onEditNote = { editingNoteItem = it }, onSetStatus = onSetStatus, onRequestAccept = handleAcceptRequest, onRequestStart = handleStartRequest)

            PlanSection(title = stringResource(R.string.plan_total_accepted), list = acceptedItems, findings = findings, planContext = planContext, patientAgeYears = patientAgeYears, isArabic = isArabic, notation = notation, canManage = canManage, showPrices = effectiveRole != ClinicRole.DOCTOR, isSelectMode = isSelectMode, selectedItemIds = selectedItemIds, onToggleSelect = { id -> selectedItemIds = if (id in selectedItemIds) selectedItemIds - id else selectedItemIds + id }, onSelectTooth = onNavigateToTeethTabWithHighlight, onEditPrice = { editingPriceItem = it }, onEditNote = { editingNoteItem = it }, onSetStatus = onSetStatus, onRequestAccept = handleAcceptRequest, onRequestStart = handleStartRequest)

            PlanSection(title = stringResource(R.string.plan_total_deferred), list = deferredItems, findings = findings, planContext = planContext, patientAgeYears = patientAgeYears, isArabic = isArabic, notation = notation, canManage = canManage, showPrices = effectiveRole != ClinicRole.DOCTOR, isSelectMode = isSelectMode, selectedItemIds = selectedItemIds, onToggleSelect = { id -> selectedItemIds = if (id in selectedItemIds) selectedItemIds - id else selectedItemIds + id }, onSelectTooth = onNavigateToTeethTabWithHighlight, onEditPrice = { editingPriceItem = it }, onEditNote = { editingNoteItem = it }, onSetStatus = onSetStatus, onRequestAccept = handleAcceptRequest, onRequestStart = handleStartRequest)

            PlanSection(title = stringResource(R.string.plan_total_declined), list = declinedItems, findings = findings, planContext = planContext, patientAgeYears = patientAgeYears, isArabic = isArabic, notation = notation, canManage = canManage, showPrices = effectiveRole != ClinicRole.DOCTOR, isSelectMode = isSelectMode, selectedItemIds = selectedItemIds, onToggleSelect = { id -> selectedItemIds = if (id in selectedItemIds) selectedItemIds - id else selectedItemIds + id }, onSelectTooth = onNavigateToTeethTabWithHighlight, onEditPrice = { editingPriceItem = it }, onEditNote = { editingNoteItem = it }, onSetStatus = onSetStatus, onRequestAccept = handleAcceptRequest, onRequestStart = handleStartRequest)

            if (cancelledItems.isNotEmpty()) {
                TextButton(onClick = { showCancelledSection = !showCancelledSection }) {
                    Text(text = stringResource(R.string.plan_section_cancelled) + " (${cancelledItems.size})", fontSize = 13.sp, color = AoTheme.colors.muted)
                }
                AnimatedVisibility(visible = showCancelledSection) {
                    PlanSection(title = stringResource(R.string.plan_section_cancelled), list = cancelledItems, findings = findings, planContext = planContext, patientAgeYears = patientAgeYears, isArabic = isArabic, notation = notation, canManage = canManage, showPrices = effectiveRole != ClinicRole.DOCTOR, isSelectMode = false, selectedItemIds = emptySet(), onToggleSelect = {}, onSelectTooth = {}, onEditPrice = {}, onEditNote = {}, onSetStatus = { _, _, _ -> }, onRequestAccept = handleAcceptRequest, onRequestStart = handleStartRequest)
                }
            }
        }
    }

    if (isSelectMode && selectedItemIds.isNotEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "${selectedItemIds.size} selected", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.weight(1f))
                    AoButton(text = stringResource(R.string.plan_action_accept), onClick = {
                        val itemsToAccept = items.filter { it.id in selectedItemIds }
                        val allWarnings = itemsToAccept.flatMap { itItem ->
                            PlanRules.flags(
                                familyId = itItem.familyId,
                                selections = itItem.selections,
                                teeth = itItem.teeth,
                                scope = itItem.scope,
                                ageYears = patientAgeYears,
                                priceInfo = Triple(itItem.priceAmount, null, null),
                                ctx = planContext
                            ).filter { it.level == RuleLevel.WARN }
                        }
                        if (allWarnings.isNotEmpty()) {
                            pendingAcceptItemIds = selectedItemIds.toList()
                            pendingAcceptWarnings = allWarnings
                        } else {
                            onSetStatusBatch(selectedItemIds.toList(), PlanItemStatus.ACCEPTED, null)
                        }
                    }, style = AoButtonStyle.Secondary)
                    AoButton(text = stringResource(R.string.plan_action_defer), onClick = { confirmBatchAction = PlanItemStatus.DEFERRED }, style = AoButtonStyle.Secondary)
                    AoButton(text = stringResource(R.string.plan_action_decline), onClick = { confirmBatchAction = PlanItemStatus.DECLINED }, style = AoButtonStyle.Danger)
                }
            }
        }
    }

    // Confirm Accept with Warnings Dialog
    if (pendingAcceptItemIds != null) {
        AlertDialog(
            onDismissRequest = { pendingAcceptItemIds = null },
            title = { Text(stringResource(R.string.plan_accept_with_warnings)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pendingAcceptWarnings.distinctBy { it.code }.forEach { flag ->
                        Text(text = "• ${getFlagText(flag)}", fontSize = 13.sp, color = AoTheme.colors.ink)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ids = pendingAcceptItemIds!!
                        if (ids.size == 1) {
                            onSetStatus(ids.first(), PlanItemStatus.ACCEPTED, null)
                        } else {
                            onSetStatusBatch(ids, PlanItemStatus.ACCEPTED, null)
                        }
                        pendingAcceptItemIds = null
                    }
                ) {
                    Text(stringResource(R.string.plan_accept_anyway), fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAcceptItemIds = null }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Edit Price Dialog
    editingPriceItem?.let { item ->
        var amountText by remember { mutableStateOf(item.priceAmount?.toString() ?: "") }
        var reasonText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { editingPriceItem = null },
            title = { Text(stringResource(R.string.plan_action_edit_price)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        placeholder = { Text(stringResource(R.string.plan_manual_price)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it },
                        placeholder = { Text(stringResource(R.string.plan_price_reason)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amt = amountText.toDoubleOrNull()
                        if (amt != null && reasonText.isNotBlank()) {
                            onSetManualPrice(item.id, amt, reasonText)
                            editingPriceItem = null
                        }
                    }
                ) {
                    Text(stringResource(R.string.patient_updated))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPriceItem = null }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Edit Note Dialog
    editingNoteItem?.let { item ->
        var noteText by remember { mutableStateOf(item.note ?: "") }
        AlertDialog(
            onDismissRequest = { editingNoteItem = null },
            title = { Text(stringResource(R.string.plan_action_edit_note)) },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 500) noteText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateNote(item.id, noteText.takeIf { it.isNotBlank() })
                        editingNoteItem = null
                    }
                ) {
                    Text(stringResource(R.string.patient_updated))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteItem = null }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Confirm Batch Action
    confirmBatchAction?.let { batchStatus ->
        AlertDialog(
            onDismissRequest = { confirmBatchAction = null },
            title = { Text(stringResource(R.string.plan_confirm_batch, selectedItemIds.size)) },
            text = { Text(stringResource(R.string.plan_confirm_batch, selectedItemIds.size)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetStatusBatch(selectedItemIds.toList(), batchStatus, null)
                        confirmBatchAction = null
                        isSelectMode = false
                        selectedItemIds = emptySet()
                    }
                ) {
                    Text(stringResource(R.string.patient_updated), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBatchAction = null }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Confirm Accept All Proposed
    if (confirmAcceptAll) {
        AlertDialog(
            onDismissRequest = { confirmAcceptAll = false },
            title = { Text(stringResource(R.string.plan_accept_all)) },
            text = { Text("Accept all proposed items that have a price?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val validIds = proposedItems.filter { it.priceAmount != null }.map { it.id }
                        if (validIds.isNotEmpty()) {
                            val itemsToAccept = items.filter { it.id in validIds }
                            val allWarnings = itemsToAccept.flatMap { itItem ->
                                PlanRules.flags(
                                    familyId = itItem.familyId,
                                    selections = itItem.selections,
                                    teeth = itItem.teeth,
                                    scope = itItem.scope,
                                    ageYears = patientAgeYears,
                                    priceInfo = Triple(itItem.priceAmount, null, null),
                                    ctx = planContext
                                ).filter { it.level == RuleLevel.WARN }
                            }
                            if (allWarnings.isNotEmpty()) {
                                pendingAcceptItemIds = validIds
                                pendingAcceptWarnings = allWarnings
                            } else {
                                onSetStatusBatch(validIds, PlanItemStatus.ACCEPTED, null)
                            }
                        }
                        confirmAcceptAll = false
                    }
                ) {
                    Text(stringResource(R.string.patient_updated), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAcceptAll = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }
}

@Composable
private fun SuggestionsCard(
    findings: List<Finding>,
    items: List<PlanItem>,
    procedures: List<Procedure>,
    planContext: PlanContext,
    patientAgeYears: Int,
    isArabic: Boolean,
    notation: ToothNotation,
    priceRows: Map<String, PriceRow>,
    onAddDrafts: (List<PlanItemDraft>) -> Unit,
    onSetPlanDismissedBatch: (findingIds: List<String>, dismissed: Boolean) -> Unit,
    onShowSnackbarMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val suggestions = remember(findings, items, patientAgeYears, planContext) {
        PlanSuggestions.compute(findings, items, patientAgeYears, planContext)
    }

    if (suggestions.isEmpty()) return

    var isShowMoreExpanded by remember { mutableStateOf(false) }
    var confirmAddAllReady by remember { mutableStateOf(false) }

    val selectedOptions = remember { mutableStateMapOf<String, SuggestedOption>() }
    val dimensionSelections = remember { mutableStateMapOf<String, MutableMap<String, String>>() }
    val manualPrices = remember { mutableStateMapOf<String, String>() }
    val addAnywayMap = remember { mutableStateMapOf<String, Boolean>() }

    val readySuggestions = remember(suggestions, items, priceRows, isArabic, planContext, patientAgeYears) {
        suggestions.filter { sug ->
            val opt = sug.primary
            val family = PriceCatalog.familyById(opt.familyId) ?: return@filter false
            val missingDims = family.dimensionIds.filter { !it.startsWith("tooth") && !opt.selections.containsKey(it) }
            if (missingDims.isNotEmpty()) return@filter false

            val res = PriceResolver.resolve(family, opt.selections, priceRows, opt.teeth, opt.unitsCount ?: 1, isArabic)
            if (res !is PriceResolution.Priced || res.amount == null) return@filter false

            val flags = PlanRules.flags(opt.familyId, opt.selections, opt.teeth, opt.scope, patientAgeYears, Triple(res.amount, null, null), planContext)
            if (flags.any { it.level == RuleLevel.WARN }) return@filter false

            val isDuplicate = items.any { existing ->
                existing.status != PlanItemStatus.CANCELLED &&
                        existing.familyId == opt.familyId &&
                        (if (opt.teeth.isNotEmpty()) existing.teeth.toSet() == opt.teeth.toSet() else existing.scope == opt.scope)
            }
            !isDuplicate
        }
    }

    val dismissedMsg = stringResource(R.string.plan_suggestion_not_needed)
    val addedMsg = stringResource(R.string.plan_suggestion_added, readySuggestions.size)

    AoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.plan_suggestions_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Text(
                        text = stringResource(R.string.plan_suggestions_hint),
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )
                }
                AoPill(
                    text = stringResource(R.string.plan_suggestions_count, suggestions.size),
                    tone = AoPillTone.Info
                )
            }

            if (readySuggestions.isNotEmpty()) {
                AoButton(
                    text = stringResource(R.string.plan_suggestion_add_all),
                    onClick = { confirmAddAllReady = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val visibleSuggestions = if (isShowMoreExpanded) suggestions else suggestions.take(3)
            visibleSuggestions.forEach { sug ->
                SuggestionRow(
                    suggestion = sug,
                    items = items,
                    planContext = planContext,
                    patientAgeYears = patientAgeYears,
                    isArabic = isArabic,
                    notation = notation,
                    priceRows = priceRows,
                    selectedOption = selectedOptions[sug.key] ?: sug.primary,
                    userSelections = dimensionSelections.getOrPut(sug.key) { mutableMapOf() },
                    manualPriceStr = manualPrices[sug.key] ?: "",
                    addAnyway = addAnywayMap[sug.key] ?: false,
                    onSelectOption = { selectedOptions[sug.key] = it },
                    onUpdateDimensionSelection = { dimId, valId ->
                        dimensionSelections.getOrPut(sug.key) { mutableMapOf() }[dimId] = valId
                    },
                    onUpdateManualPrice = { manualPrices[sug.key] = it },
                    onToggleAddAnyway = { addAnywayMap[sug.key] = it },
                    onAdd = { drafts ->
                        onAddDrafts(drafts)
                    },
                    onDismiss = {
                        onSetPlanDismissedBatch(sug.findingIds, true)
                        onShowSnackbarMessage(dismissedMsg)
                    }
                )
            }

            if (suggestions.size > 3) {
                TextButton(
                    onClick = { isShowMoreExpanded = !isShowMoreExpanded },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = if (isShowMoreExpanded) "Show less" else stringResource(R.string.plan_suggestion_show_more),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.primary
                    )
                }
            }
        }
    }

    if (confirmAddAllReady) {
        AlertDialog(
            onDismissRequest = { confirmAddAllReady = false },
            title = { Text(stringResource(R.string.plan_suggestion_add_all)) },
            text = { Text(stringResource(R.string.plan_suggestion_add_all_confirm, readySuggestions.size)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val allDrafts = readySuggestions.flatMap { sug ->
                            val family = PriceCatalog.familyById(sug.primary.familyId) ?: return@flatMap emptyList()
                            PlanBuilder.buildDrafts(
                                family = family,
                                teeth = sug.primary.teeth,
                                selections = sug.primary.selections,
                                rows = priceRows,
                                isArabic = isArabic,
                                ctx = planContext,
                                findingIds = sug.findingIds
                            )
                        }
                        val seenKeys = mutableSetOf<ProcedureKey>()
                        val startableDrafts = allDrafts.filter { draft ->
                            val key = ProcedureKey.fromPlanItemDraft(draft)
                            seenKeys.add(key) && StartGate.check(procedures, emptySet(), key) is StartGateCheck.Allowed
                        }
                        val skipped = allDrafts.size - startableDrafts.size
                        if (startableDrafts.isNotEmpty()) {
                            onAddDrafts(startableDrafts)
                            onShowSnackbarMessage(if (skipped > 0) context.getString(R.string.skipped_count, skipped) else addedMsg)
                        } else if (skipped > 0) {
                            onShowSnackbarMessage(context.getString(R.string.skipped_count, skipped))
                        }
                        confirmAddAllReady = false
                    }
                ) {
                    Text(stringResource(R.string.plan_suggestion_add), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAddAllReady = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }
}

@Composable
private fun SuggestionRow(
    suggestion: Suggestion,
    items: List<PlanItem>,
    planContext: PlanContext,
    patientAgeYears: Int,
    isArabic: Boolean,
    notation: ToothNotation,
    priceRows: Map<String, PriceRow>,
    selectedOption: SuggestedOption,
    userSelections: Map<String, String>,
    manualPriceStr: String,
    addAnyway: Boolean,
    onSelectOption: (SuggestedOption) -> Unit,
    onUpdateDimensionSelection: (String, String) -> Unit,
    onUpdateManualPrice: (String) -> Unit,
    onToggleAddAnyway: (Boolean) -> Unit,
    onAdd: (List<PlanItemDraft>) -> Unit,
    onDismiss: () -> Unit
) {
    val type = remember(suggestion.findingTypeId) { FindingCatalog.getType(suggestion.findingTypeId) }
    val typeName = type?.name?.forLocale(isArabic) ?: suggestion.findingTypeId

    val toothText = if (suggestion.toothLabelTeeth.isNotEmpty()) {
        suggestion.toothLabelTeeth.joinToString(", ") { ToothNumbering.display(it, notation) }
    } else ""

    val detailText = listOfNotNull(toothText.takeIf { it.isNotBlank() }, typeName, suggestion.severityOrSurfacesText).joinToString(" · ")
    val titleStr = stringResource(R.string.plan_suggestion_for, detailText)

    val family = remember(selectedOption.familyId) { PriceCatalog.familyById(selectedOption.familyId) }
    val familyName = family?.name?.forLocale(isArabic) ?: selectedOption.familyId

    val combinedSelections = selectedOption.selections + userSelections
    val missingDims = family?.dimensionIds?.filter { !it.startsWith("tooth") && !combinedSelections.containsKey(it) }.orEmpty()

    val manualPriceAmt = manualPriceStr.toDoubleOrNull()
    val priceRes = if (family != null) PriceResolver.resolve(family, combinedSelections, priceRows, selectedOption.teeth, selectedOption.unitsCount ?: 1, isArabic) else null
    val calculatedPrice = if (priceRes is PriceResolution.Priced) priceRes.amount else null
    val effectivePrice = manualPriceAmt ?: calculatedPrice

    val flags = if (family != null) {
        val listPriceFmt = calculatedPrice?.let { "${it.toInt()} EGP" }
        val pInfo = Triple(manualPriceAmt, calculatedPrice, listPriceFmt)
        PlanRules.flags(selectedOption.familyId, combinedSelections, selectedOption.teeth, selectedOption.scope, patientAgeYears, pInfo, planContext)
    } else emptyList()

    val existingDuplicate = items.firstOrNull { existing ->
        existing.status != PlanItemStatus.CANCELLED &&
                existing.familyId == selectedOption.familyId &&
                (if (selectedOption.teeth.isNotEmpty()) existing.teeth.toSet() == selectedOption.teeth.toSet() else existing.scope == selectedOption.scope)
    }

    val isReadyToAdd = missingDims.isEmpty() && effectivePrice != null && (existingDuplicate == null || addAnyway)

    AoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = titleStr,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.primary
            )

            // Primary Radio
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectOption(suggestion.primary) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selectedOption == suggestion.primary,
                    onClick = { onSelectOption(suggestion.primary) }
                )
                Spacer(modifier = Modifier.width(6.dp))
                val primFam = PriceCatalog.familyById(suggestion.primary.familyId)
                Text(
                    text = primFam?.name?.forLocale(isArabic) ?: suggestion.primary.familyId,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AoTheme.colors.ink
                )
            }

            // Alternatives Radio
            if (suggestion.alternatives.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.plan_suggestion_alternatives),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.muted
                )
                suggestion.alternatives.forEach { alt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectOption(alt) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedOption == alt,
                            onClick = { onSelectOption(alt) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val altFam = PriceCatalog.familyById(alt.familyId)
                        Text(
                            text = altFam?.name?.forLocale(isArabic) ?: alt.familyId,
                            fontSize = 13.sp,
                            color = AoTheme.colors.ink
                        )
                    }
                }
            }

            // Missing Dimension Chips
            missingDims.forEach { dimId ->
                val dim = PriceCatalog.dimensionById(dimId)
                if (dim != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.plan_suggestion_choose, dim.label.forLocale(isArabic)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            dim.values.forEach { v ->
                                val isSel = combinedSelections[dimId] == v.id
                                FilterChip(
                                    selected = isSel,
                                    onClick = { onUpdateDimensionSelection(dimId, v.id) },
                                    label = { Text(v.label.forLocale(isArabic), fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }
            }

            // Rule Flags
            if (flags.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    flags.forEach { flag ->
                        val tone = if (flag.level == RuleLevel.WARN) AoPillTone.Warning else AoPillTone.Info
                        val icon = if (flag.level == RuleLevel.WARN) Icons.Default.Warning else Icons.Default.Info
                        AoPill(text = getFlagText(flag), tone = tone, icon = icon)
                    }
                }
            }

            // Existing Duplicate warning
            if (existingDuplicate != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AoPill(
                        text = stringResource(R.string.plan_dup_in_plan, existingDuplicate.status.name),
                        tone = AoPillTone.Warning
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onToggleAddAnyway(!addAnyway) }
                    ) {
                        Checkbox(checked = addAnyway, onCheckedChange = { onToggleAddAnyway(it) })
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(R.string.plan_add_anyway), fontSize = 12.sp, color = AoTheme.colors.ink)
                    }
                }
            }

            // Price & Manual Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = familyName, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                val priceText = if (effectivePrice != null) "${effectivePrice.toInt()} EGP" else stringResource(R.string.plan_no_price)
                Text(text = priceText, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)
            }

            if (effectivePrice == null) {
                OutlinedTextField(
                    value = manualPriceStr,
                    onValueChange = onUpdateManualPrice,
                    placeholder = { Text(stringResource(R.string.plan_manual_price)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AoButton(
                    text = stringResource(R.string.plan_suggestion_add),
                    onClick = {
                        if (family != null) {
                            val drafts = PlanBuilder.buildDrafts(
                                family = family,
                                teeth = selectedOption.teeth,
                                selections = combinedSelections,
                                rows = priceRows,
                                isArabic = isArabic,
                                ctx = planContext,
                                findingIds = suggestion.findingIds
                            ).map { d ->
                                if (manualPriceAmt != null) d.copy(manualPrice = manualPriceAmt, manualPriceReason = "Manual price") else d
                            }
                            onAdd(drafts)
                        }
                    },
                    enabled = isReadyToAdd,
                    modifier = Modifier.weight(1f)
                )
                AoButton(
                    text = stringResource(R.string.plan_suggestion_not_needed),
                    onClick = onDismiss,
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TotalColumn(label: String, amount: Double) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 11.sp, color = AoTheme.colors.muted)
        Text(text = "${amount.toInt()} EGP", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
    }
}

@Composable
private fun PlanSection(
    title: String,
    list: List<PlanItem>,
    findings: List<Finding>,
    planContext: PlanContext,
    patientAgeYears: Int,
    isArabic: Boolean,
    notation: ToothNotation,
    canManage: Boolean,
    showPrices: Boolean,
    isSelectMode: Boolean,
    selectedItemIds: Set<String>,
    onToggleSelect: (String) -> Unit,
    onSelectTooth: (Set<Int>) -> Unit,
    onEditPrice: (PlanItem) -> Unit,
    onEditNote: (PlanItem) -> Unit,
    onSetStatus: (itemId: String, status: PlanItemStatus, reason: String?) -> Unit,
    onRequestAccept: (List<String>) -> Unit,
    onRequestStart: (PlanItem) -> Unit
) {
    if (list.isEmpty()) return

    val sum = list.filter { it.priceAmount != null }.sumOf { it.priceAmount!! }

    AoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "$title (${list.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                if (showPrices) Text(text = "${sum.toInt()} EGP", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { item ->
                    PlanItemRow(
                        item = item,
                        findings = findings,
                        planContext = planContext,
                        patientAgeYears = patientAgeYears,
                        isArabic = isArabic,
                        notation = notation,
                        canManage = canManage,
                        showPrices = showPrices,
                        isSelectMode = isSelectMode,
                        isSelected = item.id in selectedItemIds,
                        onToggleSelect = { onToggleSelect(item.id) },
                        onSelectTooth = { onSelectTooth(item.teeth.toSet()) },
                        onEditPrice = { onEditPrice(item) },
                        onEditNote = { onEditNote(item) },
                        onSetStatus = { status, reason -> onSetStatus(item.id, status, reason) },
                        onRequestAccept = { onRequestAccept(listOf(item.id)) },
                        onRequestStart = { onRequestStart(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanItemRow(
    item: PlanItem,
    findings: List<Finding>,
    planContext: PlanContext,
    patientAgeYears: Int,
    isArabic: Boolean,
    notation: ToothNotation,
    canManage: Boolean,
    showPrices: Boolean,
    isSelectMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onSelectTooth: () -> Unit,
    onEditPrice: () -> Unit,
    onEditNote: () -> Unit,
    onSetStatus: (PlanItemStatus, String?) -> Unit,
    onRequestAccept: () -> Unit,
    onRequestStart: () -> Unit
) {
    val family = remember(item.familyId) { PriceCatalog.familyById(item.familyId) }
    val familyName = family?.name?.forLocale(isArabic) ?: item.familyId

    val fullMouthStr = stringResource(R.string.selection_scope_full)
    val upperArchStr = stringResource(R.string.selection_scope_arch_upper)
    val lowerArchStr = stringResource(R.string.selection_scope_arch_lower)
    val quadrantStr = if (item.quadrant != null) stringResource(R.string.selection_scope_quadrant, item.quadrant) else ""

    val toothLabel = if (item.teeth.isEmpty()) {
        when (item.scope) {
            FindingScope.FULL_MOUTH -> fullMouthStr
            FindingScope.ARCH -> if (item.arch == "UPPER") upperArchStr else lowerArchStr
            FindingScope.QUADRANT -> quadrantStr
            else -> ""
        }
    } else {
        item.teeth.joinToString(", ") { ToothNumbering.display(it, notation) }
    }

    val flags = remember(item, planContext, patientAgeYears) {
        PlanRules.flags(
            familyId = item.familyId,
            selections = item.selections,
            teeth = item.teeth,
            scope = item.scope,
            ageYears = patientAgeYears,
            priceInfo = Triple(item.priceAmount, null, null),
            ctx = planContext
        )
    }

    var showAllFlagsDialog by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (isSelectMode) onToggleSelect() else if (item.teeth.isNotEmpty()) onSelectTooth()
            }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelectMode) {
            Checkbox(checked = isSelected, onCheckedChange = { onToggleSelect() })
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "$toothLabel · $familyName", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.ink)
                Spacer(modifier = Modifier.width(8.dp))
                val (statusRes, tone) = when (item.status) {
                    PlanItemStatus.PROPOSED -> R.string.plan_status_proposed to AoPillTone.Warning
                    PlanItemStatus.ACCEPTED -> R.string.plan_status_accepted to AoPillTone.Success
                    PlanItemStatus.DECLINED -> R.string.plan_status_declined to AoPillTone.Neutral
                    PlanItemStatus.DEFERRED -> R.string.plan_status_deferred to AoPillTone.Info
                    PlanItemStatus.IN_PROGRESS -> R.string.plan_status_in_progress to AoPillTone.Info
                    PlanItemStatus.COMPLETED -> R.string.plan_status_completed to AoPillTone.Success
                    PlanItemStatus.CANCELLED -> R.string.plan_status_cancelled to AoPillTone.Neutral
                }
                AoPill(text = stringResource(statusRes), tone = tone)
            }

            if (item.findingIds.isNotEmpty()) {
                val firstFinding = findings.firstOrNull { it.id == item.findingIds.first() }
                if (firstFinding != null) {
                    val fTypeName = FindingCatalog.getType(firstFinding.typeId)?.name?.forLocale(isArabic) ?: firstFinding.typeId
                    val fToothLabel = if (firstFinding.teeth.isNotEmpty()) {
                        firstFinding.teeth.joinToString(", ") { ToothNumbering.display(it, notation) }
                    } else ""
                    val extraCount = if (item.findingIds.size > 1) " (+${item.findingIds.size - 1})" else ""
                    val fromStr = stringResource(R.string.plan_from_finding, "$fTypeName $fToothLabel$extraCount".trim())
                    Text(
                        text = fromStr,
                        fontSize = 11.sp,
                        color = AoTheme.colors.primary,
                        modifier = Modifier.clickable { onSelectTooth() }
                    )
                }
            }

            if (showPrices) {
                val priceText = if (item.priceAmount != null) "${item.priceAmount.toInt()} EGP" else stringResource(R.string.plan_no_price)
                Text(text = priceText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)
            }

            if (item.note != null) {
                Text(text = item.note, fontSize = 11.sp, color = AoTheme.colors.muted)
            }

            if (flags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val warnFlag = flags.firstOrNull { it.level == RuleLevel.WARN }
                    val displayFlag = warnFlag ?: flags.first()
                    val tone = if (displayFlag.level == RuleLevel.WARN) AoPillTone.Warning else AoPillTone.Info
                    val icon = if (displayFlag.level == RuleLevel.WARN) Icons.Default.Warning else Icons.Default.Info

                    AoPill(text = getFlagText(displayFlag), tone = tone, icon = icon)

                    if (flags.size > 1) {
                        Text(
                            text = "+${flags.size - 1}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.muted,
                            modifier = Modifier.clickable { showAllFlagsDialog = true }
                        )
                    }
                }
            }
        }

        if (canManage && !isSelectMode) {
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = null, tint = AoTheme.colors.ink)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (item.status == PlanItemStatus.ACCEPTED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.plan_action_start)) },
                            onClick = { menuExpanded = false; onRequestStart() },
                            enabled = item.priceAmount != null
                        )
                    } else if (item.status == PlanItemStatus.PROPOSED || item.status == PlanItemStatus.DEFERRED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.plan_action_accept_start)) },
                            onClick = { menuExpanded = false; onRequestStart() },
                            enabled = item.priceAmount != null
                        )
                    }

                    if (item.status == PlanItemStatus.PROPOSED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.plan_action_accept)) },
                            onClick = { menuExpanded = false; onRequestAccept() }
                        )
                    }
                    if (item.status != PlanItemStatus.DEFERRED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.plan_action_defer)) },
                            onClick = { menuExpanded = false; onSetStatus(PlanItemStatus.DEFERRED, null) }
                        )
                    }
                    if (item.status != PlanItemStatus.DECLINED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.plan_action_decline)) },
                            onClick = { menuExpanded = false; onSetStatus(PlanItemStatus.DECLINED, null) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.plan_action_edit_price)) },
                        onClick = { menuExpanded = false; onEditPrice() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.plan_action_edit_note)) },
                        onClick = { menuExpanded = false; onEditNote() }
                    )
                    if (item.status != PlanItemStatus.CANCELLED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.plan_action_cancel), color = AoTheme.colors.danger) },
                            onClick = { menuExpanded = false; onSetStatus(PlanItemStatus.CANCELLED, null) }
                        )
                    }
                }
            }
        }
    }

    if (showAllFlagsDialog) {
        AlertDialog(
            onDismissRequest = { showAllFlagsDialog = false },
            title = { Text("Clinical Warnings & Hints") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    flags.forEach { flag ->
                        val tone = if (flag.level == RuleLevel.WARN) AoPillTone.Warning else AoPillTone.Info
                        val icon = if (flag.level == RuleLevel.WARN) Icons.Default.Warning else Icons.Default.Info
                        AoPill(text = getFlagText(flag), tone = tone, icon = icon)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllFlagsDialog = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }
}
