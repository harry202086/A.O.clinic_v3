package com.aoclinic.app.feature.patients

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemStatus
import com.aoclinic.app.domain.model.PlanTotals
import com.aoclinic.app.domain.model.PriceCatalog
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering

@Composable
fun TreatmentPlanTab(
    items: List<PlanItem>,
    effectiveRole: ClinicRole,
    notation: ToothNotation,
    isArabic: Boolean,
    onNavigateToTeethTabWithHighlight: (Set<Int>) -> Unit,
    onSetStatus: (itemId: String, status: PlanItemStatus, reason: String?) -> Unit,
    onSetStatusBatch: (itemIds: List<String>, status: PlanItemStatus, reason: String?) -> Unit,
    onSetManualPrice: (itemId: String, amount: Double, reason: String) -> Unit,
    onUpdateNote: (itemId: String, note: String?) -> Unit,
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

    val proposedItems = remember(items) { items.filter { it.status == PlanItemStatus.PROPOSED } }
    val acceptedItems = remember(items) { items.filter { it.status in listOf(PlanItemStatus.ACCEPTED, PlanItemStatus.IN_PROGRESS, PlanItemStatus.COMPLETED) } }
    val deferredItems = remember(items) { items.filter { it.status == PlanItemStatus.DEFERRED } }
    val declinedItems = remember(items) { items.filter { it.status == PlanItemStatus.DECLINED } }
    val cancelledItems = remember(items) { items.filter { it.status == PlanItemStatus.CANCELLED } }

    var showCancelledSection by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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

        if (items.isEmpty()) {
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
            // Sections
            PlanSection(title = stringResource(R.string.plan_total_proposed), list = proposedItems, isArabic = isArabic, notation = notation, canManage = canManage, isSelectMode = isSelectMode, selectedItemIds = selectedItemIds, onToggleSelect = { id -> selectedItemIds = if (id in selectedItemIds) selectedItemIds - id else selectedItemIds + id }, onSelectTooth = onNavigateToTeethTabWithHighlight, onEditPrice = { editingPriceItem = it }, onEditNote = { editingNoteItem = it }, onSetStatus = onSetStatus)

            PlanSection(title = stringResource(R.string.plan_total_accepted), list = acceptedItems, isArabic = isArabic, notation = notation, canManage = canManage, isSelectMode = isSelectMode, selectedItemIds = selectedItemIds, onToggleSelect = { id -> selectedItemIds = if (id in selectedItemIds) selectedItemIds - id else selectedItemIds + id }, onSelectTooth = onNavigateToTeethTabWithHighlight, onEditPrice = { editingPriceItem = it }, onEditNote = { editingNoteItem = it }, onSetStatus = onSetStatus)

            PlanSection(title = stringResource(R.string.plan_total_deferred), list = deferredItems, isArabic = isArabic, notation = notation, canManage = canManage, isSelectMode = isSelectMode, selectedItemIds = selectedItemIds, onToggleSelect = { id -> selectedItemIds = if (id in selectedItemIds) selectedItemIds - id else selectedItemIds + id }, onSelectTooth = onNavigateToTeethTabWithHighlight, onEditPrice = { editingPriceItem = it }, onEditNote = { editingNoteItem = it }, onSetStatus = onSetStatus)

            PlanSection(title = stringResource(R.string.plan_total_declined), list = declinedItems, isArabic = isArabic, notation = notation, canManage = canManage, isSelectMode = isSelectMode, selectedItemIds = selectedItemIds, onToggleSelect = { id -> selectedItemIds = if (id in selectedItemIds) selectedItemIds - id else selectedItemIds + id }, onSelectTooth = onNavigateToTeethTabWithHighlight, onEditPrice = { editingPriceItem = it }, onEditNote = { editingNoteItem = it }, onSetStatus = onSetStatus)

            if (cancelledItems.isNotEmpty()) {
                TextButton(onClick = { showCancelledSection = !showCancelledSection }) {
                    Text(text = stringResource(R.string.plan_section_cancelled) + " (${cancelledItems.size})", fontSize = 13.sp, color = AoTheme.colors.muted)
                }
                AnimatedVisibility(visible = showCancelledSection) {
                    PlanSection(title = stringResource(R.string.plan_section_cancelled), list = cancelledItems, isArabic = isArabic, notation = notation, canManage = canManage, isSelectMode = false, selectedItemIds = emptySet(), onToggleSelect = {}, onSelectTooth = {}, onEditPrice = {}, onEditNote = {}, onSetStatus = { _, _, _ -> })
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
                    AoButton(text = stringResource(R.string.plan_action_accept), onClick = { confirmBatchAction = PlanItemStatus.ACCEPTED }, style = AoButtonStyle.Secondary)
                    AoButton(text = stringResource(R.string.plan_action_defer), onClick = { confirmBatchAction = PlanItemStatus.DEFERRED }, style = AoButtonStyle.Secondary)
                    AoButton(text = stringResource(R.string.plan_action_decline), onClick = { confirmBatchAction = PlanItemStatus.DECLINED }, style = AoButtonStyle.Danger)
                }
            }
        }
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
                            onSetStatusBatch(validIds, PlanItemStatus.ACCEPTED, null)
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
    isArabic: Boolean,
    notation: ToothNotation,
    canManage: Boolean,
    isSelectMode: Boolean,
    selectedItemIds: Set<String>,
    onToggleSelect: (String) -> Unit,
    onSelectTooth: (Set<Int>) -> Unit,
    onEditPrice: (PlanItem) -> Unit,
    onEditNote: (PlanItem) -> Unit,
    onSetStatus: (itemId: String, status: PlanItemStatus, reason: String?) -> Unit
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
                Text(text = "${sum.toInt()} EGP", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { item ->
                    PlanItemRow(
                        item = item,
                        isArabic = isArabic,
                        notation = notation,
                        canManage = canManage,
                        isSelectMode = isSelectMode,
                        isSelected = item.id in selectedItemIds,
                        onToggleSelect = { onToggleSelect(item.id) },
                        onSelectTooth = { onSelectTooth(item.teeth.toSet()) },
                        onEditPrice = { onEditPrice(item) },
                        onEditNote = { onEditNote(item) },
                        onSetStatus = { status, reason -> onSetStatus(item.id, status, reason) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanItemRow(
    item: PlanItem,
    isArabic: Boolean,
    notation: ToothNotation,
    canManage: Boolean,
    isSelectMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onSelectTooth: () -> Unit,
    onEditPrice: () -> Unit,
    onEditNote: () -> Unit,
    onSetStatus: (PlanItemStatus, String?) -> Unit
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

            val priceText = if (item.priceAmount != null) "${item.priceAmount.toInt()} EGP" else stringResource(R.string.plan_no_price)
            Text(text = priceText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)

            if (!item.note.isNullOrBlank()) {
                Text(text = item.note, fontSize = 11.sp, color = AoTheme.colors.muted)
            }
        }

        if (canManage && !isSelectMode) {
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = null, tint = AoTheme.colors.ink)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (item.status != PlanItemStatus.ACCEPTED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.plan_action_accept)) },
                            onClick = {
                                menuExpanded = false
                                if (item.priceAmount != null) {
                                    onSetStatus(PlanItemStatus.ACCEPTED, null)
                                }
                            }
                        )
                    }
                    if (item.status != PlanItemStatus.DECLINED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.plan_action_decline)) },
                            onClick = { menuExpanded = false; onSetStatus(PlanItemStatus.DECLINED, null) }
                        )
                    }
                    if (item.status != PlanItemStatus.DEFERRED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.plan_action_defer)) },
                            onClick = { menuExpanded = false; onSetStatus(PlanItemStatus.DEFERRED, null) }
                        )
                    }
                    if (item.status != PlanItemStatus.PROPOSED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.plan_action_propose)) },
                            onClick = { menuExpanded = false; onSetStatus(PlanItemStatus.PROPOSED, null) }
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
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.plan_action_cancel), color = AoTheme.colors.danger) },
                        onClick = { menuExpanded = false; onSetStatus(PlanItemStatus.CANCELLED, null) }
                    )
                }
            }
        }
    }
}
