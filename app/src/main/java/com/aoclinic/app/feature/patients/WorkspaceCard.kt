package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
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
import com.aoclinic.app.domain.model.ToothKnowledge
import com.aoclinic.app.domain.model.workspace.ProposedValue
import com.aoclinic.app.domain.model.workspace.WorkspaceContext
import com.aoclinic.app.domain.model.workspace.WorkspaceEngine
import com.aoclinic.app.domain.model.workspace.WorkspaceFieldType
import com.aoclinic.app.domain.model.workspace.WorkspaceState
import com.aoclinic.app.domain.model.workspace.WorkspaceTemplate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceCard(
    template: WorkspaceTemplate,
    ctx: WorkspaceContext,
    state: WorkspaceState,
    isEditable: Boolean,
    onStateChanged: () -> Unit,
    onAddPulpCappingClick: () -> Unit,
    onAddRctClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val confirmed = state.confirmed
    val proposals = remember(template, ctx, confirmed) {
        WorkspaceEngine.proposals(template, ctx, confirmed)
    }

    val missingRequired = remember(template, ctx, confirmed) {
        template.sections.flatMap { it.fields }.any { field ->
            field.required && field.visibleWhen(ctx, confirmed) && field.id !in confirmed
        }
    }

    var isExpanded by remember { mutableStateOf(missingRequired) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    AoCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.workspace_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isExpanded) "Hide" else stringResource(R.string.workspace_edit_details),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.primary,
                        modifier = Modifier.clickable { isExpanded = !isExpanded }
                    )
                    IconButton(onClick = { isExpanded = !isExpanded }) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = AoTheme.colors.primary
                        )
                    }
                }
            }

            // Summary Line
            val summaryItems = remember(confirmed, proposals) {
                val list = mutableListOf<String>()
                for ((k, v) in confirmed) {
                    val strVal = when (v) {
                        is List<*> -> v.joinToString("")
                        else -> v.toString()
                    }
                    list.add("$k: $strVal")
                }
                for ((k, prop) in proposals) {
                    val strVal = when (val pv = prop.value) {
                        is List<*> -> pv.joinToString("")
                        else -> pv.toString()
                    }
                    list.add("$k: $strVal (proposed)")
                }
                list
            }

            if (summaryItems.isNotEmpty()) {
                Text(
                    text = summaryItems.joinToString(" · "),
                    fontSize = 12.sp,
                    color = AoTheme.colors.muted,
                    maxLines = 2
                )
            }

            // Button "Confirm as planned"
            if (isEditable) {
                AoButton(
                    text = stringResource(R.string.workspace_confirm_planned),
                    onClick = { showConfirmDialog = true },
                    enabled = proposals.isNotEmpty(),
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Smart Rules: Extent Mismatch Warning
            @Suppress("UNCHECKED_CAST")
            val confirmedSurfaces = (confirmed["surfaces"] as? List<String>)?.toSet() ?: emptySet()
            val plannedExtent = ctx.planItem?.selections?.get("fill_extent")
            if (confirmedSurfaces.isNotEmpty() && plannedExtent != null) {
                val expectedCount = when (plannedExtent) {
                    "one_surface" -> 1
                    "two_surfaces" -> 2
                    "three_plus" -> 3
                    else -> 0
                }
                val actualCount = confirmedSurfaces.size
                val isMismatch = when (plannedExtent) {
                    "one_surface" -> actualCount != 1
                    "two_surfaces" -> actualCount != 2
                    "three_plus" -> actualCount < 3
                    else -> false
                }
                if (isMismatch) {
                    Text(
                        text = stringResource(R.string.workspace_extent_mismatch, plannedExtent, actualCount),
                        fontSize = 12.sp,
                        color = AoTheme.colors.warning
                    )
                }
            }

            // Smart Rules: Pulp Exposure Hint
            val pulpExp = confirmed["pulpExposure"] as? String
            if (pulpExp == "pinpoint" || pulpExp == "exposed") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.workspace_pulp_hint),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.warning
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AoButton(
                            text = stringResource(R.string.workspace_add_pulp_cap),
                            onClick = onAddPulpCappingClick,
                            style = AoButtonStyle.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                        AoButton(
                            text = stringResource(R.string.workspace_add_rct),
                            onClick = onAddRctClick,
                            style = AoButtonStyle.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Collapsible Details Sections
            if (isExpanded) {
                template.sections.forEach { section ->
                    Text(
                        text = section.title.forLocale(ctx.isArabic),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    section.fields.forEach { field ->
                        if (field.visibleWhen(ctx, confirmed)) {
                            val isConfirmed = field.id in confirmed
                            val proposal = proposals[field.id]
                            val fieldOptions = field.optionsFor(ctx)

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = field.title.forLocale(ctx.isArabic) + if (field.required) " *" else "",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AoTheme.colors.ink
                                        )
                                        if (proposal != null && !isConfirmed) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            AoPill(text = stringResource(R.string.workspace_proposed_tag), tone = AoPillTone.Info)
                                        }
                                    }

                                    if (isConfirmed && isEditable) {
                                        TextButton(onClick = {
                                            state.clearField(field.id)
                                            onStateChanged()
                                        }) {
                                            Text(stringResource(R.string.workspace_clear), fontSize = 11.sp, color = AoTheme.colors.danger)
                                        }
                                    }
                                }

                                // GV Class readout for surfaces
                                if (field.id == "surfaces") {
                                    val fdi = ctx.teeth.firstOrNull() ?: 0
                                    val gvClassResult = ToothKnowledge.classify(fdi, confirmedSurfaces)
                                    if (gvClassResult.classCode != null) {
                                        Text(
                                            text = stringResource(R.string.gv_class, gvClassResult.classCode),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AoTheme.colors.primary
                                        )
                                    }
                                }

                                when (field.type) {
                                    WorkspaceFieldType.CHIPS_SINGLE, WorkspaceFieldType.NUMBER_CHIPS -> {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            fieldOptions.forEach { opt ->
                                                val isSelected = confirmed[field.id]?.toString() == opt.id
                                                val isProposed = proposal?.value?.toString() == opt.id
                                                FilterChip(
                                                    selected = isSelected || (isProposed && !isConfirmed),
                                                    onClick = {
                                                        if (isEditable) {
                                                            state.confirmField(field.id, opt.id)
                                                            onStateChanged()
                                                        }
                                                    },
                                                    enabled = isEditable,
                                                    label = { Text(opt.label.forLocale(ctx.isArabic), fontSize = 12.sp) }
                                                )
                                            }
                                        }
                                    }
                                    WorkspaceFieldType.CHIPS_MULTI -> {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            fieldOptions.forEach { opt ->
                                                val isSurSelected = opt.id in confirmedSurfaces
                                                FilterChip(
                                                    selected = isSurSelected,
                                                    onClick = {
                                                        if (isEditable) {
                                                            val newSurfaces = if (isSurSelected) confirmedSurfaces - opt.id else confirmedSurfaces + opt.id
                                                            state.confirmField(field.id, newSurfaces.toList())
                                                            onStateChanged()
                                                        }
                                                    },
                                                    enabled = isEditable,
                                                    label = { Text(opt.label.forLocale(ctx.isArabic), fontSize = 12.sp) }
                                                )
                                            }
                                        }
                                    }
                                    WorkspaceFieldType.BOOLEAN -> {
                                        val boolVal = confirmed[field.id] as? Boolean ?: false
                                        Switch(
                                            checked = boolVal,
                                            onCheckedChange = { chk ->
                                                if (isEditable) {
                                                    state.confirmField(field.id, chk)
                                                    onStateChanged()
                                                }
                                            },
                                            enabled = isEditable
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirm as planned dialog
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(stringResource(R.string.workspace_confirm_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    proposals.forEach { (fieldId, prop) ->
                        val fieldTitle = template.sections.flatMap { it.fields }.firstOrNull { it.id == fieldId }?.title?.forLocale(ctx.isArabic) ?: fieldId
                        Text(text = "• $fieldTitle: ${prop.value}", fontSize = 13.sp, color = AoTheme.colors.ink)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        proposals.values.forEach { prop ->
                            state.confirmProposal(prop)
                        }
                        showConfirmDialog = false
                        onStateChanged()
                    }
                ) {
                    Text(stringResource(R.string.workspace_confirm_planned), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }
}
