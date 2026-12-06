package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.*
import androidx.compose.material3.FilterChip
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
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.SessionRepository
import org.koin.compose.koinInject

fun canOpenWorkspace(role: ClinicRole): Boolean = role == ClinicRole.OWNER

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceNotes(
    row: TreatmentRow,
    isArabic: Boolean,
    role: ClinicRole,
    findings: List<Finding>,
    complaint: String,
    notes: List<TreatmentNote>,
    onAddDiagnosis: (Int, String) -> Unit,
    onSaveComplaint: (String) -> Unit,
    onSaveNote: (String) -> Unit
) {
    val tooth = row.treatment.teeth.firstOrNull() ?: 0
    var complaintText by remember(complaint) { mutableStateOf(complaint) }
    var noteText by remember { mutableStateOf("") }
    val canWrite = TreatmentRules.canWriteNote(role)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.diagnosis_title), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FindingCatalog.diagnoses().forEach { t ->
                        val isSel = t.id in FindingCatalog.activeDiagnosisIds(findings, tooth)
                        FilterChip(
                            selected = isSel,
                            onClick = { onAddDiagnosis(tooth, t.id) },
                            label = { Text(t.name.forLocale(isArabic), fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ws_chief_complaint), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                AoTextField(
                    label = stringResource(R.string.ws_chief_complaint),
                    value = complaintText,
                    onValueChange = { complaintText = it },
                    singleLine = false
                )
                AoButton(
                    text = stringResource(R.string.ws_save_complaint),
                    onClick = { onSaveComplaint(complaintText.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                    style = AoButtonStyle.Secondary,
                    enabled = complaintText.isNotBlank() && canWrite
                )
            }
        }

        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ws_note_label), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                AoTextField(
                    label = stringResource(R.string.ws_note_label),
                    value = noteText,
                    onValueChange = { noteText = it },
                    singleLine = false
                )
                AoButton(
                    text = stringResource(R.string.ws_save_note),
                    onClick = {
                        onSaveNote(noteText.trim())
                        noteText = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = AoButtonStyle.Secondary,
                    enabled = noteText.isNotBlank() && canWrite
                )
            }
        }

        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.tx_notes), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                if (notes.isEmpty()) {
                    Text(stringResource(R.string.tx_no_notes), fontSize = 13.sp, color = AoTheme.colors.muted)
                } else {
                    notes.forEach { Text(it.text, fontSize = 13.sp, color = AoTheme.colors.ink) }
                }
            }
        }
    }
}

@Composable
fun WorkspaceCommonSections(
    row: TreatmentRow, isArabic: Boolean, section: WorkspaceSection,
    onPrice: () -> Unit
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
    findings: List<Finding> = emptyList(),
    complaint: String = "",
    onAddDiagnosis: (Int, String) -> Unit = { _, _ -> },
    onSaveComplaint: (String) -> Unit = {},
    onSaveNote: (String) -> Unit = {},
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
                    WorkspaceSection.CANALS -> WorkspaceCanals(row.treatment, clinicId, patientId, uid, sessions, sessionRepo, treatmentRepo = koinInject(), onDirty = { dirty = true })
                    WorkspaceSection.SESSIONS -> WorkspaceSessions(row, clinicId, patientId, uid, sessions, sessionRepo)
                    WorkspaceSection.HISTORY -> WorkspaceHistory(row, allTreatments, sessions, notation)
                    WorkspaceSection.NOTES -> WorkspaceNotes(row, isArabic, role, findings, complaint, notes, onAddDiagnosis, onSaveComplaint, onSaveNote)
                    else -> WorkspaceCommonSections(row, isArabic, section, onPrice)
                }
            }
        }
    }
}
