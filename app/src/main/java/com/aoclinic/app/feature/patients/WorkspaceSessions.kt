package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.SessionRepository
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WorkspaceSessions(
    row: TreatmentRow,
    clinicId: String,
    patientId: String,
    uid: String,
    sessions: List<TreatmentSession>,
    sessionRepo: SessionRepository
) {
    val t = row.treatment
    val treatmentSessions = remember(sessions, t.id) {
        sessions.filter { it.treatmentId == t.id }.sortedByDescending { it.sessionNo }
    }
    val nextNo = remember(treatmentSessions) {
        (treatmentSessions.maxOfOrNull { it.sessionNo } ?: 0) + 1
    }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<TreatmentSession?>(null) }
    var deletingSession by remember { mutableStateOf<TreatmentSession?>(null) }
    val dateFormat = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.tx_sessions), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
            AoButton(stringResource(R.string.session_new), { editingSession = null; showAddSheet = true })
        }
        if (treatmentSessions.isEmpty()) {
            Text(stringResource(R.string.session_none), fontSize = 13.sp, color = AoTheme.colors.muted)
        } else {
            treatmentSessions.forEach { s ->
                com.aoclinic.app.core.ui.components.AoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.session_n, s.sessionNo),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AoTheme.colors.primary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                AoButton(stringResource(R.string.session_edit), { editingSession = s; showAddSheet = true }, style = AoButtonStyle.Text)
                                AoButton(stringResource(R.string.session_delete), { deletingSession = s }, style = AoButtonStyle.Text)
                            }
                        }
                        val dateStr = dateFormat.format(Date(s.sessionDate))
                        Text(text = "${stringResource(R.string.session_date)}: $dateStr", fontSize = 12.sp, color = AoTheme.colors.muted)
                        Text(text = "${stringResource(R.string.session_done)}: ${s.done}", fontSize = 13.sp, color = AoTheme.colors.ink)
                        if (!s.anesthesia.isNullOrBlank()) {
                            Text(text = "${stringResource(R.string.session_anesthesia)}: ${s.anesthesia}", fontSize = 12.sp, color = AoTheme.colors.muted)
                        }
                        if (!s.material.isNullOrBlank()) {
                            Text(text = "${stringResource(R.string.session_material)}: ${s.material}", fontSize = 12.sp, color = AoTheme.colors.muted)
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddSessionSheet(
            clinicId = clinicId,
            patientId = patientId,
            uid = uid,
            treatment = t,
            nextNo = nextNo,
            sessions = sessions,
            sessionRepo = sessionRepo,
            editing = editingSession,
            onDone = { showAddSheet = false; editingSession = null },
            onClose = { showAddSheet = false; editingSession = null }
        )
    }

    deletingSession?.let { ds ->
        AlertDialog(
            onDismissRequest = { deletingSession = null },
            title = { Text(stringResource(R.string.session_delete_confirm), fontWeight = FontWeight.Bold) },
            confirmButton = {
                AoButton(stringResource(R.string.session_delete), {
                    sessionRepo.delete(clinicId, patientId, ds.id)
                    deletingSession = null
                }, style = AoButtonStyle.Danger)
            },
            dismissButton = {
                AoButton(stringResource(R.string.tx_cancel), { deletingSession = null }, style = AoButtonStyle.Text)
            }
        )
    }
}

@Composable
fun WorkspaceHistory(
    row: TreatmentRow,
    allTreatments: List<Treatment>,
    sessions: List<TreatmentSession>,
    notation: ToothNotation
) {
    val t = row.treatment
    val toothSet = t.teeth.toSet()
    val related = remember(allTreatments, t.id, toothSet) {
        allTreatments.filter { it.id != t.id && it.teeth.any { tooth -> tooth in toothSet } }
            .sortedByDescending { it.doneAt ?: it.startedAt ?: it.createdAt }
    }
    val dateFormat = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.file_history), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
        if (related.isEmpty()) {
            Text(stringResource(R.string.history_none), fontSize = 13.sp, color = AoTheme.colors.muted)
        } else {
            related.forEach { rel ->
                val relSessions = sessions.filter { it.treatmentId == rel.id }.sortedByDescending { it.sessionNo }
                com.aoclinic.app.core.ui.components.AoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = TreatmentLabels.family(rel.familyId),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        val dateVal = rel.doneAt ?: rel.startedAt ?: rel.createdAt
                        val dateStr = dateFormat.format(Date(dateVal))
                        Text(text = "$dateStr • ${TreatmentLabels.status(rel.status)}", fontSize = 12.sp, color = AoTheme.colors.muted)
                        if (relSessions.isNotEmpty()) {
                            Text(text = "${stringResource(R.string.tx_sessions)}: ${relSessions.size}", fontSize = 12.sp, color = AoTheme.colors.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddSessionSheet(
    clinicId: String,
    patientId: String,
    uid: String,
    treatment: Treatment,
    nextNo: Int,
    sessions: List<TreatmentSession>,
    sessionRepo: SessionRepository,
    editing: TreatmentSession? = null,
    onDone: () -> Unit,
    onClose: () -> Unit
) {
    val dateRequester = remember { FocusRequester() }
    val doneRequester = remember { FocusRequester() }
    val anesthesiaRequester = remember { FocusRequester() }
    val materialRequester = remember { FocusRequester() }
    val canalRequester = remember { FocusRequester() }

    var sessionDate by remember { mutableStateOf(editing?.sessionDate ?: System.currentTimeMillis()) }
    var done by remember { mutableStateOf(editing?.done ?: "") }
    var anesthesia by remember { mutableStateOf(editing?.anesthesia ?: "") }
    var material by remember { mutableStateOf(editing?.material ?: "") }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    var dateText by remember { mutableStateOf(dateFormat.format(Date(sessionDate))) }

    val mine = remember(sessions, treatment.id) { sessions.filter { it.treatmentId == treatment.id } }
    val latestCanals = remember(mine) { mine.filter { it.canalSnapshot.isNotEmpty() }.maxByOrNull { it.sessionNo }?.canalSnapshot }
    var roots by remember(treatment.id, editing?.canalSnapshot, latestCanals) {
        mutableStateOf(
            editing?.canalSnapshot?.takeIf { it.isNotEmpty() }
                ?: latestCanals?.takeIf { it.isNotEmpty() }
                ?: EndoCanals.build(null, EndoCanals.toothOf(treatment))
        )
    }

    val displayNo = editing?.sessionNo ?: nextNo

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = AoTheme.colors.surface) {
            Column(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = (if (editing != null) stringResource(R.string.session_edit) else stringResource(R.string.session_new)) + " #" + displayNo,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = {
                            dateText = it
                            dateFormat.parse(it)?.let { d -> sessionDate = d.time }
                        },
                        label = { Text(stringResource(R.string.session_date)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { doneRequester.requestFocus() }),
                        modifier = Modifier
                            .focusRequester(dateRequester)
                            .fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = done,
                        onValueChange = { done = it },
                        label = { Text(stringResource(R.string.session_done)) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { anesthesiaRequester.requestFocus() }),
                        modifier = Modifier
                            .focusRequester(doneRequester)
                            .fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = anesthesia,
                            onValueChange = { anesthesia = it },
                            label = { Text(stringResource(R.string.session_anesthesia)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { materialRequester.requestFocus() }),
                            modifier = Modifier
                                .focusRequester(anesthesiaRequester)
                                .weight(1f)
                        )
                        OutlinedTextField(
                            value = material,
                            onValueChange = { material = it },
                            label = { Text(stringResource(R.string.session_material)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { canalRequester.requestFocus() }),
                            modifier = Modifier
                                .focusRequester(materialRequester)
                                .weight(1f)
                        )
                    }

                    if (EndoCanals.applies(treatment.familyId)) {
                        Text(stringResource(R.string.tx_canals), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                        CanalDetailEditor(roots, { roots = it }, canalRequester)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AoButton(
                        stringResource(R.string.tx_close),
                        onClose,
                        Modifier.weight(1f),
                        AoButtonStyle.Text
                    )
                    AoButton(
                        stringResource(if (editing != null) R.string.session_edit_save else R.string.tx_save),
                        onClick = {
                            val trimmedDone = done.trim()
                            if (trimmedDone.isNotBlank()) {
                                if (editing != null) {
                                    val updated = editing.copy(
                                        sessionDate = sessionDate,
                                        done = trimmedDone,
                                        anesthesia = anesthesia.trim().let { if (it.isBlank()) null else it },
                                        material = material.trim().let { if (it.isBlank()) null else it },
                                        canalSnapshot = roots
                                    )
                                    sessionRepo.update(clinicId, updated)
                                } else {
                                    val session = TreatmentSession(
                                        id = UUID.randomUUID().toString(),
                                        patientId = patientId,
                                        treatmentId = treatment.id,
                                        sessionNo = nextNo,
                                        canalSnapshot = roots,
                                        selections = treatment.selections,
                                        teeth = treatment.teeth,
                                        sessionDate = sessionDate,
                                        done = trimmedDone,
                                        anesthesia = anesthesia.trim().let { if (it.isBlank()) null else it },
                                        material = material.trim().let { if (it.isBlank()) null else it },
                                        createdBy = uid
                                    )
                                    sessionRepo.add(clinicId, session)
                                }
                                onDone()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = done.isNotBlank()
                    )
                }
            }
        }
    }
}
