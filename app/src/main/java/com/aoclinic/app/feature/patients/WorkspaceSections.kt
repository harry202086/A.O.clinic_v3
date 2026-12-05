package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.SessionRepository

fun canOpenWorkspace(role: ClinicRole): Boolean = role == ClinicRole.OWNER

@Composable
fun WorkspaceCommonSections(
    row: TreatmentRow, isArabic: Boolean, section: WorkspaceSection,
    notes: List<TreatmentNote>, onPrice: () -> Unit
) {
    val t = row.treatment
    when (section) {
        WorkspaceSection.DETAILS -> {
            AoCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.tx_details), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                    Text(TreatmentLabels.specialty(t), fontSize = 13.sp, color = AoTheme.colors.ink)
                    Text(TreatmentLabels.selections(t), fontSize = 13.sp, color = AoTheme.colors.muted)
                }
            }
        }
        WorkspaceSection.NOTES -> {
            AoCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.tx_details), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                    if (notes.isEmpty()) Text(stringResource(R.string.tx_no_notes), fontSize = 13.sp, color = AoTheme.colors.muted)
                    notes.forEach { Text(it.text, fontSize = 13.sp, color = AoTheme.colors.ink) }
                }
            }
        }
        WorkspaceSection.PRICE -> {
            Text((row.amount ?: t.listAmount ?: 0L).toString() + " " + stringResource(R.string.tx_egp), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
            if (row.canOverride) AoButton(stringResource(R.string.tx_change_price), onPrice, Modifier.fillMaxWidth(), AoButtonStyle.Secondary)
        }
        else -> {}
    }
}

@Composable
fun WorkspaceSheet(
    row: TreatmentRow, clinicId: String, patientId: String, uid: String, isArabic: Boolean,
    role: ClinicRole, notation: ToothNotation, notes: List<TreatmentNote>,
    sessions: List<TreatmentSession>, allTreatments: List<Treatment>, sessionRepo: SessionRepository,
    onPrice: () -> Unit, onDismiss: () -> Unit
) {
    var dirty by remember(row.treatment.id) { mutableStateOf(false) }
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = AoTheme.colors.surface) {
            WorkspaceContent(row, isArabic, role, notation, onDismiss, dirty, onPrice = onPrice) { section ->
                when (section) {
                    WorkspaceSection.CANALS -> WorkspaceCanals(row.treatment, clinicId, patientId, uid, sessions, sessionRepo, onDirty = { dirty = true })
                    WorkspaceSection.SESSIONS -> WorkspaceSessions(row, clinicId, patientId, uid, sessions, sessionRepo)
                    WorkspaceSection.HISTORY -> WorkspaceHistory(row, allTreatments, sessions, notation)
                    else -> WorkspaceCommonSections(row, isArabic, section, notes, onPrice)
                }
            }
        }
    }
}
