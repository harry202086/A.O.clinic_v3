package com.aoclinic.app.feature.patients

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.*
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*
import java.text.SimpleDateFormat
import java.util.*

enum class WorkspaceSection { DETAILS, CANALS, SESSIONS, HISTORY, NOTES, PRICE }

enum class WorkspaceTab { CLINICAL, PROGRESS, MONEY, NOTES }

@StringRes
fun WorkspaceTab.labelRes(): Int = when (this) {
    WorkspaceTab.CLINICAL -> R.string.ws_tab_clinical
    WorkspaceTab.PROGRESS -> R.string.ws_tab_progress
    WorkspaceTab.MONEY -> R.string.ws_tab_money
    WorkspaceTab.NOTES -> R.string.ws_tab_notes
}

fun workspaceTabs(role: ClinicRole): List<WorkspaceTab> =
    listOf(WorkspaceTab.CLINICAL) + (if (role == ClinicRole.OWNER) listOf(WorkspaceTab.PROGRESS, WorkspaceTab.MONEY) else emptyList()) + listOf(WorkspaceTab.NOTES)

fun sectionsOf(tab: WorkspaceTab, familyId: String): List<WorkspaceSection> = when (tab) {
    WorkspaceTab.CLINICAL -> listOf(WorkspaceSection.DETAILS) + (if (EndoCanals.applies(familyId)) listOf(WorkspaceSection.CANALS) else emptyList())
    WorkspaceTab.PROGRESS -> listOf(WorkspaceSection.SESSIONS, WorkspaceSection.HISTORY)
    WorkspaceTab.MONEY -> listOf(WorkspaceSection.PRICE)
    WorkspaceTab.NOTES -> listOf(WorkspaceSection.NOTES)
}

@Composable
fun WorkspaceContent(
    row: TreatmentRow, isArabic: Boolean, role: ClinicRole, notation: ToothNotation,
    onClose: () -> Unit, dirty: Boolean = false, onPrice: () -> Unit = {},
    content: @Composable (WorkspaceSection) -> Unit
) {
    val t = row.treatment
    var current by remember(t.id) { mutableStateOf(WorkspaceTab.CLINICAL) }
    var askDiscard by remember(t.id) { mutableStateOf(false) }
    val tone = when (t.status) {
        TreatmentStatus.IN_PROGRESS -> AoPillTone.Info
        TreatmentStatus.DONE -> AoPillTone.Success
        TreatmentStatus.CANCELLED -> AoPillTone.Warning
        else -> AoPillTone.Neutral
    }
    val teethStr = t.teeth.joinToString(", ") { ToothNumbering.display(it, notation) }
    val dateStr = remember(t.createdAt) { SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(t.createdAt)) }

    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(TreatmentLabels.family(t.familyId), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                Text("$teethStr · $dateStr", fontSize = 12.sp, color = AoTheme.colors.muted)
            }
            Column(horizontalAlignment = Alignment.End) {
                AoPill(TreatmentLabels.status(t.status), tone = tone)
                Text(
                    text = (row.amount ?: t.listAmount ?: 0L).toString() + " " + stringResource(R.string.tx_egp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink,
                    modifier = Modifier.clickable { onPrice() }
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(AoTheme.colors.primary.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(stringResource(if (dirty) R.string.ws_unsaved else R.string.ws_saved), fontSize = 12.sp, color = AoTheme.colors.primary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            workspaceTabs(role).forEach { tab ->
                AoButton(stringResource(tab.labelRes()), { current = tab }, Modifier.weight(1f), if (current == tab) AoButtonStyle.Primary else AoButtonStyle.Secondary)
            }
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            sectionsOf(current, t.familyId).forEach { content(it) }
        }
        AoButton(stringResource(R.string.tx_close), { if (dirty) askDiscard = true else onClose() }, Modifier.fillMaxWidth(), AoButtonStyle.Text)
        if (askDiscard) DiscardConfirm(onDiscard = onClose, onKeep = { askDiscard = false })
    }
}

@Composable
fun DiscardConfirm(onDiscard: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.tx_discard_title), fontWeight = FontWeight.Bold) },
        confirmButton = { AoButton(stringResource(R.string.tx_discard_yes), onDiscard, style = AoButtonStyle.Danger) },
        dismissButton = { AoButton(stringResource(R.string.tx_discard_keep), onKeep, style = AoButtonStyle.Text) }
    )
}
