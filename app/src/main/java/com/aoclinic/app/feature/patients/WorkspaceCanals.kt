package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.SessionRepository
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CanalDetailEditor(
    roots: List<RootCanals>,
    onRootsChange: (List<RootCanals>) -> Unit,
    firstFieldRequester: FocusRequester? = null
) {
    val focus = LocalFocusManager.current
    val slots = roots.flatMap { r -> r.canals.map { r.rootName to it.name } }
    val reqs = remember(slots) { slots.map { FocusRequester() } }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        roots.forEach { r ->
            AoCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(r.rootName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.muted)
                    r.canals.forEach { c ->
                        val i = slots.indexOf(r.rootName to c.name)
                        val last = i == slots.lastIndex
                        var lenText by remember(c.name, c.workingLengthTenths) { mutableStateOf(EndoCanals.lengthLabel(c.workingLengthTenths)) }
                        var mafText by remember(c.name, c.apicalSize) { mutableStateOf(c.apicalSize?.toString() ?: "") }
                        var taperText by remember(c.name, c.taper) { mutableStateOf(c.taper?.toString() ?: "") }
                        var refText by remember(c.name, c.referencePoint) { mutableStateOf(c.referencePoint ?: "") }

                        val actions = KeyboardActions(
                            onNext = { reqs.getOrNull(i + 1)?.requestFocus() ?: focus.clearFocus() },
                            onDone = { focus.clearFocus() }
                        )

                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(c.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.ink, modifier = Modifier.weight(1f))
                                Checkbox(checked = c.obturated, onCheckedChange = { onRootsChange(EndoCanals.toggleObturated(roots, r.rootName, c.name)) })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = lenText,
                                    onValueChange = {
                                        lenText = it
                                        onRootsChange(EndoCanals.setLength(roots, r.rootName, c.name, EndoCanals.parseLength(it)))
                                    },
                                    label = { Text(stringResource(R.string.canal_length)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = if (last) ImeAction.Done else ImeAction.Next),
                                    keyboardActions = actions,
                                    modifier = Modifier
                                        .focusRequester(if (i == 0 && firstFieldRequester != null) firstFieldRequester else reqs[i])
                                        .weight(1f)
                                )
                                OutlinedTextField(
                                    value = mafText,
                                    onValueChange = {
                                        mafText = it
                                        onRootsChange(EndoCanals.setApicalSize(roots, r.rootName, c.name, EndoCanals.parseWhole(it, 1, 140)))
                                    },
                                    label = { Text(stringResource(R.string.canal_maf)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = if (last) ImeAction.Done else ImeAction.Next),
                                    keyboardActions = actions,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = taperText,
                                    onValueChange = {
                                        taperText = it
                                        onRootsChange(EndoCanals.setTaper(roots, r.rootName, c.name, EndoCanals.parseWhole(it, 0, 12)))
                                    },
                                    label = { Text(stringResource(R.string.canal_taper)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = if (last) ImeAction.Done else ImeAction.Next),
                                    keyboardActions = actions,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = refText,
                                    onValueChange = {
                                        refText = it
                                        onRootsChange(EndoCanals.setReferencePoint(roots, r.rootName, c.name, it))
                                    },
                                    label = { Text(stringResource(R.string.ws_ref_point)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = if (last) ImeAction.Done else ImeAction.Next),
                                    keyboardActions = actions,
                                    modifier = Modifier
                                        .focusRequester(reqs[i])
                                        .weight(1f)
                                )
                            }
                            val masterCone = EndoCanals.masterConeLabel(c.apicalSize, c.taper)
                            if (masterCone.isNotEmpty()) {
                                Text(stringResource(R.string.ws_master_cone) + ": " + masterCone, fontSize = 11.sp, color = AoTheme.colors.muted)
                            }
                        }
                    }
                    AoButton(
                        stringResource(R.string.ws_add_canal),
                        { onRootsChange(EndoCanals.addCanal(roots, r.rootName)) },
                        Modifier.fillMaxWidth(),
                        AoButtonStyle.Secondary
                    )
                }
            }
        }
    }
}

@Composable
fun WorkspaceCanals(
    treatment: Treatment,
    clinicId: String,
    patientId: String,
    uid: String,
    sessions: List<TreatmentSession>,
    sessionRepo: SessionRepository,
    onDirty: () -> Unit = {}
) {
    val t = treatment
    val mine = remember(sessions, t.id) { sessions.filter { it.treatmentId == t.id } }
    val latestSessionWithCanals = remember(mine) {
        mine.filter { it.canalSnapshot.isNotEmpty() }.maxByOrNull { it.sessionNo }
    }
    var roots by remember(t.id, latestSessionWithCanals?.canalSnapshot) {
        mutableStateOf(
            if (latestSessionWithCanals != null && latestSessionWithCanals.canalSnapshot.isNotEmpty()) {
                latestSessionWithCanals.canalSnapshot
            } else {
                EndoCanals.build(null, EndoCanals.toothOf(t))
            }
        )
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CanalDetailEditor(roots, onRootsChange = { newRoots ->
            roots = newRoots
            onDirty()
        })
        AoButton(
            text = stringResource(R.string.tx_save),
            onClick = {
                val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val todayKey = df.format(Date(System.currentTimeMillis()))
                val todaySession = mine.filter { df.format(Date(it.sessionDate)) == todayKey }.maxByOrNull { it.sessionNo }
                if (todaySession != null) {
                    sessionRepo.update(clinicId, todaySession.copy(canalSnapshot = roots))
                } else {
                    val nextNo = (mine.maxOfOrNull { it.sessionNo } ?: 0) + 1
                    val newSession = TreatmentSession(
                        id = UUID.randomUUID().toString(),
                        patientId = patientId,
                        treatmentId = t.id,
                        teeth = t.teeth,
                        sessionNo = nextNo,
                        sessionDate = System.currentTimeMillis(),
                        done = "Canal measurements",
                        canalSnapshot = roots,
                        selections = t.selections,
                        createdBy = uid
                    )
                    sessionRepo.add(clinicId, newSession)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
