package com.aoclinic.app.feature.patients

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.ui.res.stringResource
import com.aoclinic.app.R
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.core.ui.components.*
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*

enum class WorkspaceSection { DETAILS, CANALS, SESSIONS, HISTORY, NOTES, PRICE }

fun workspaceSections(role: ClinicRole, familyId: String): List<WorkspaceSection> {
    val rest = if (role == ClinicRole.OWNER) listOf(WorkspaceSection.NOTES, WorkspaceSection.PRICE) else listOf(WorkspaceSection.NOTES)
    val canals = if (EndoCanals.applies(familyId)) listOf(WorkspaceSection.CANALS) else emptyList()
    val sessionsAndHistory = if (role == ClinicRole.OWNER) listOf(WorkspaceSection.SESSIONS, WorkspaceSection.HISTORY) else emptyList()
    return listOf(WorkspaceSection.DETAILS) + canals + sessionsAndHistory + rest
}

@StringRes
fun WorkspaceSection.labelRes(): Int = when (this) {
    WorkspaceSection.DETAILS -> R.string.tx_details
    WorkspaceSection.CANALS -> R.string.tx_canals
    WorkspaceSection.SESSIONS -> R.string.tx_sessions
    WorkspaceSection.HISTORY -> R.string.file_history
    WorkspaceSection.NOTES -> R.string.tx_notes
    WorkspaceSection.PRICE -> R.string.tx_price
}

@Composable
fun WorkspaceContent(
    row: TreatmentRow, isArabic: Boolean, role: ClinicRole, notation: ToothNotation,
    onClose: () -> Unit, dirty: Boolean = false,
    content: @Composable (WorkspaceSection) -> Unit
) {
    val t = row.treatment
    var section by remember(t.id) { mutableStateOf(WorkspaceSection.DETAILS) }
    var askDiscard by remember(t.id) { mutableStateOf(false) }
    val tone = when (t.status) {
        TreatmentStatus.IN_PROGRESS -> AoPillTone.Info
        TreatmentStatus.DONE -> AoPillTone.Success
        TreatmentStatus.CANCELLED -> AoPillTone.Warning
        else -> AoPillTone.Neutral
    }
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(TreatmentLabels.family(t.familyId), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                Text(t.teeth.joinToString(", ") { ToothNumbering.display(it, notation) }, fontSize = 12.sp, color = AoTheme.colors.muted)
            }
            AoPill(TreatmentLabels.status(t.status), tone = tone)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            workspaceSections(role, t.familyId).forEach { s ->
                AoButton(stringResource(s.labelRes()), { section = s }, Modifier.weight(1f), if (section == s) AoButtonStyle.Primary else AoButtonStyle.Secondary)
            }
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { content(section) }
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
