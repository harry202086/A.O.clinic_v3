package com.aoclinic.app.feature.patients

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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import com.aoclinic.app.domain.model.FindingPlanLink
import com.aoclinic.app.domain.model.FindingPlanStatus
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.FindingStatus
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemStatus
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class FindingFilter {
    ACTIVE,
    RESOLVED,
    ALL
}

@Composable
fun FindingsCard(
    findings: List<Finding>,
    planItems: List<PlanItem> = emptyList(),
    effectiveRole: ClinicRole,
    notation: ToothNotation,
    isArabic: Boolean,
    onSelectTooth: (Int) -> Unit,
    onUpdateNote: (findingId: String, note: String?) -> Unit,
    onResolveFinding: (findingId: String, reason: String?) -> Unit,
    onCancelFinding: (findingId: String) -> Unit,
    modifier: Modifier = Modifier,
    onCancelBatchFinding: (findingIds: List<String>) -> Unit = {},
    onSetPlanDismissed: (findingId: String, dismissed: Boolean) -> Unit = { _, _ -> },
    onPlanFinding: (Finding) -> Unit = {},
    tooth: Int? = null
) {
    var currentFilter by remember { mutableStateOf(FindingFilter.ACTIVE) }

    var editingNoteFinding by remember { mutableStateOf<Finding?>(null) }
    var resolvingFinding by remember { mutableStateOf<Finding?>(null) }
    var cancellingFinding by remember { mutableStateOf<Finding?>(null) }
    var cancellingBatchList by remember { mutableStateOf<List<Finding>?>(null) }

    val filteredFindings = remember(findings, currentFilter) {
        when (currentFilter) {
            FindingFilter.ACTIVE -> findings.filter { it.status == FindingStatus.ACTIVE }
            FindingFilter.RESOLVED -> findings.filter { it.status == FindingStatus.RESOLVED }
            FindingFilter.ALL -> findings
        }
    }

    val canManage = effectiveRole == ClinicRole.OWNER

    // Identify batch creation groups (2 or more active findings sharing recordedBy, typeId, recordedAt)
    val batchGroups = remember(findings, canManage) {
        if (!canManage) emptyList()
        else {
            findings.filter { it.status == FindingStatus.ACTIVE }
                .groupBy { Triple(it.recordedBy, it.typeId, it.recordedAt) }
                .values
                .filter { it.size >= 2 }
        }
    }

    AoCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (tooth != null) stringResource(R.string.diagnosis_title) + " " + tooth else stringResource(R.string.diagnosis_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = currentFilter == FindingFilter.ACTIVE,
                    onClick = { currentFilter = FindingFilter.ACTIVE },
                    label = { Text(stringResource(R.string.finding_filter_active), fontSize = 13.sp) }
                )
                FilterChip(
                    selected = currentFilter == FindingFilter.RESOLVED,
                    onClick = { currentFilter = FindingFilter.RESOLVED },
                    label = { Text(stringResource(R.string.finding_filter_resolved), fontSize = 13.sp) }
                )
                FilterChip(
                    selected = currentFilter == FindingFilter.ALL,
                    onClick = { currentFilter = FindingFilter.ALL },
                    label = { Text(stringResource(R.string.finding_filter_all), fontSize = 13.sp) }
                )
            }

            // Batch cancel buttons if applicable
            if (batchGroups.isNotEmpty()) {
                batchGroups.forEach { group ->
                    val type = FindingCatalog.getType(group.first().typeId)
                    val typeName = type?.name?.forLocale(isArabic) ?: group.first().typeId
                    AoButton(
                        text = stringResource(R.string.finding_cancel_batch, group.size) + " ($typeName)",
                        onClick = { cancellingBatchList = group },
                        style = AoButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (filteredFindings.isEmpty()) {
                Text(
                    text = stringResource(R.string.findings_empty),
                    fontSize = 13.sp,
                    color = AoTheme.colors.muted,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                // Group findings by tooth / general
                val toothFindings = filteredFindings.filter { it.scope == FindingScope.TOOTH }
                val generalFindings = filteredFindings.filter { it.scope != FindingScope.TOOTH }

                // Group tooth findings by FDI
                val toothGroups = toothFindings.flatMap { f -> f.teeth.map { fdi -> fdi to f } }
                    .groupBy({ it.first }, { it.second })
                    .toSortedMap()

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    toothGroups.forEach { (fdi, list) ->
                        val toothLabel = if (notation == ToothNotation.PALMER) {
                            val label = ToothNumbering.palmerLabel(fdi)
                            val qName = when (label.quadrant) {
                                1 -> stringResource(R.string.quadrant_ur)
                                2 -> stringResource(R.string.quadrant_ul)
                                3 -> stringResource(R.string.quadrant_ll)
                                4 -> stringResource(R.string.quadrant_lr)
                                else -> ""
                            }
                            "$qName: ${label.number}"
                        } else {
                            ToothNumbering.display(fdi, notation)
                        }

                        Text(
                            text = toothLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.primary,
                            modifier = Modifier.clickable { onSelectTooth(fdi) }
                        )

                        list.forEach { finding ->
                            FindingRow(
                                finding = finding,
                                planItems = planItems,
                                isArabic = isArabic,
                                canManage = canManage,
                                onSelect = { if (finding.status == FindingStatus.ACTIVE) onPlanFinding(finding) else onSelectTooth(fdi) },
                                onPlan = { onPlanFinding(finding) },
                                onEditNote = { editingNoteFinding = finding },
                                onResolve = { resolvingFinding = finding },
                                onCancel = { cancellingFinding = finding },
                                onSetPlanDismissed = onSetPlanDismissed
                            )
                        }
                    }

                    if (generalFindings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.finding_general),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.primary
                        )
                        generalFindings.forEach { finding ->
                            val scopeLabel = when (finding.scope) {
                                FindingScope.FULL_MOUTH -> stringResource(R.string.selection_scope_full)
                                FindingScope.ARCH -> if (finding.arch == "UPPER") stringResource(R.string.selection_scope_arch_upper) else stringResource(R.string.selection_scope_arch_lower)
                                FindingScope.QUADRANT -> stringResource(R.string.selection_scope_quadrant, finding.quadrant ?: 1)
                                else -> ""
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (scopeLabel.isNotBlank()) {
                                    Text(text = scopeLabel, fontSize = 11.sp, color = AoTheme.colors.muted)
                                }
                                FindingRow(
                                    finding = finding,
                                    planItems = planItems,
                                    isArabic = isArabic,
                                    canManage = canManage,
                                    onSelect = {},
                                    onEditNote = { editingNoteFinding = finding },
                                    onResolve = { resolvingFinding = finding },
                                    onCancel = { cancellingFinding = finding },
                                    onSetPlanDismissed = onSetPlanDismissed
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Note Dialog
    editingNoteFinding?.let { finding ->
        var noteText by remember { mutableStateOf(finding.note ?: "") }
        AlertDialog(
            onDismissRequest = { editingNoteFinding = null },
            title = { Text(stringResource(R.string.finding_edit_note)) },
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
                        onUpdateNote(finding.id, noteText.takeIf { it.isNotBlank() })
                        editingNoteFinding = null
                    }
                ) {
                    Text(stringResource(R.string.patient_updated))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteFinding = null }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Resolve Dialog
    resolvingFinding?.let { finding ->
        var reasonText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { resolvingFinding = null },
            title = { Text(stringResource(R.string.finding_mark_resolved)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = stringResource(R.string.finding_resolve_reason), fontSize = 13.sp)
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { if (it.length <= 500) reasonText = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResolveFinding(finding.id, reasonText.takeIf { it.isNotBlank() })
                        resolvingFinding = null
                    }
                ) {
                    Text(stringResource(R.string.patient_updated))
                }
            },
            dismissButton = {
                TextButton(onClick = { resolvingFinding = null }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Cancel Dialog
    cancellingFinding?.let { finding ->
        AlertDialog(
            onDismissRequest = { cancellingFinding = null },
            title = { Text(stringResource(R.string.finding_cancel_confirm_title)) },
            text = { Text(stringResource(R.string.finding_cancel_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCancelFinding(finding.id)
                        cancellingFinding = null
                    }
                ) {
                    Text(stringResource(R.string.finding_cancel), color = AoTheme.colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { cancellingFinding = null }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // Batch Cancel Dialog
    cancellingBatchList?.let { group ->
        AlertDialog(
            onDismissRequest = { cancellingBatchList = null },
            title = { Text(stringResource(R.string.finding_cancel_batch_confirm, group.size)) },
            text = { Text(stringResource(R.string.finding_cancel_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCancelBatchFinding(group.map { it.id })
                        cancellingBatchList = null
                    }
                ) {
                    Text(stringResource(R.string.finding_cancel), color = AoTheme.colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { cancellingBatchList = null }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }
}

@Composable
private fun FindingRow(
    finding: Finding,
    planItems: List<PlanItem>,
    isArabic: Boolean,
    canManage: Boolean,
    onSelect: () -> Unit,
    onEditNote: () -> Unit,
    onResolve: () -> Unit,
    onCancel: () -> Unit,
    onSetPlanDismissed: (findingId: String, dismissed: Boolean) -> Unit,
    onPlan: () -> Unit = {}
) {
    val type = remember(finding.typeId) { FindingCatalog.getType(finding.typeId) }
    val typeName = type?.name?.forLocale(isArabic) ?: finding.typeId

    val planLink = remember(finding, planItems) { FindingPlanLink.statusFor(finding, planItems) }

    val severityOpt = remember(type, finding.severityId) {
        type?.severitySet?.options?.firstOrNull { it.id == finding.severityId }
    }
    val severityText = severityOpt?.name?.forLocale(isArabic)

    val incisalStr = stringResource(R.string.surface_incisal)
    val occlusalStr = stringResource(R.string.surface_occlusal_only)
    val mesialStr = stringResource(R.string.surface_mesial)
    val distalStr = stringResource(R.string.surface_distal)
    val buccalStr = stringResource(R.string.surface_buccal)
    val lingualStr = stringResource(R.string.surface_lingual)

    val surfacesText = remember(finding.surfaces, finding.teeth) {
        if (finding.surfaces.isEmpty()) null
        else {
            val fdi = finding.teeth.firstOrNull() ?: 11
            finding.surfaces.map { code ->
                when (com.aoclinic.app.domain.model.ToothKnowledge.surfaceDisplayKey(fdi, code)) {
                    "surface_incisal" -> incisalStr
                    "surface_occlusal_only" -> occlusalStr
                    "surface_mesial" -> mesialStr
                    "surface_distal" -> distalStr
                    "surface_buccal" -> buccalStr
                    "surface_lingual" -> lingualStr
                    else -> code
                }
            }.joinToString(", ")
        }
    }

    val detailsText = listOfNotNull(severityText, surfacesText).joinToString(" · ")
    val dateText = remember(finding.examDate) {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(finding.examDate))
    }

    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = typeName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.ink)
                Spacer(modifier = Modifier.width(8.dp))
                // Status Pill with icon + text
                when (finding.status) {
                    FindingStatus.ACTIVE -> AoPill(
                        text = stringResource(R.string.finding_status_active),
                        tone = AoPillTone.Warning
                    )
                    FindingStatus.RESOLVED -> AoPill(
                        text = stringResource(R.string.finding_status_resolved),
                        tone = AoPillTone.Success
                    )
                    FindingStatus.CANCELLED -> AoPill(
                        text = stringResource(R.string.finding_status_cancelled),
                        tone = AoPillTone.Neutral
                    )
                }
                when (planLink.status) {
                    FindingPlanStatus.IN_PLAN -> {
                        val statusRes = when (planLink.bestItemStatus) {
                            PlanItemStatus.PROPOSED -> R.string.plan_status_proposed
                            PlanItemStatus.ACCEPTED -> R.string.plan_status_accepted
                            PlanItemStatus.DECLINED -> R.string.plan_status_declined
                            PlanItemStatus.DEFERRED -> R.string.plan_status_deferred
                            PlanItemStatus.IN_PROGRESS -> R.string.plan_status_in_progress
                            PlanItemStatus.COMPLETED -> R.string.plan_status_completed
                            else -> R.string.plan_status_proposed
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        AoPill(
                            text = stringResource(R.string.finding_plan_in, stringResource(statusRes)),
                            tone = AoPillTone.Info
                        )
                    }
                    FindingPlanStatus.DISMISSED -> {
                        Spacer(modifier = Modifier.width(4.dp))
                        AoPill(
                            text = stringResource(R.string.plan_suggestion_not_needed),
                            tone = AoPillTone.Neutral
                        )
                    }
                    FindingPlanStatus.NONE -> {}
                }
            }

            if (detailsText.isNotBlank()) {
                Text(text = detailsText, fontSize = 12.sp, color = AoTheme.colors.muted)
            }

            if (!finding.note.isNullOrBlank()) {
                Text(text = finding.note, fontSize = 12.sp, color = AoTheme.colors.ink.copy(alpha = 0.8f))
            }

            Text(text = dateText, fontSize = 11.sp, color = AoTheme.colors.muted)
        }

        if (canManage) {
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = null, tint = AoTheme.colors.ink)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.finding_edit_note)) },
                        onClick = { menuExpanded = false; onEditNote() }
                    )
                    if (finding.planDismissed || planLink.status == FindingPlanStatus.DISMISSED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.finding_plan_again)) },
                            onClick = { menuExpanded = false; onSetPlanDismissed(finding.id, false) }
                        )
                    }
                    if (finding.status == FindingStatus.ACTIVE) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.finding_mark_resolved)) },
                            onClick = { menuExpanded = false; onResolve() }
                        )
                    }
                    if (finding.status != FindingStatus.CANCELLED) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.finding_cancel), color = AoTheme.colors.danger) },
                            onClick = { menuExpanded = false; onCancel() }
                        )
                    }
                }
            }
        }
    }
}
