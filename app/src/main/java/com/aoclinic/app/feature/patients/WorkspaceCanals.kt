package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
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
import androidx.compose.ui.window.Dialog
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.SessionRepository
import com.aoclinic.app.domain.repository.TreatmentRepository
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CanalQuickInputSheet(
    canalName: String,
    initialLengthTenths: Int?,
    initialMaf: Int?,
    onDismiss: () -> Unit,
    onApply: (Int, Int?) -> Unit
) {
    var lengthTenths by remember { mutableStateOf(initialLengthTenths ?: 200) }
    var maf by remember { mutableStateOf(initialMaf) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(16.dp), color = AoTheme.colors.surface) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Edit Canal: $canalName", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Working Length: ${EndoCanals.lengthLabel(lengthTenths)} mm", fontSize = 14.sp, color = AoTheme.colors.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AoButton("-0.5", onClick = { lengthTenths = maxOf(0, lengthTenths - 5) }, style = AoButtonStyle.Secondary)
                        AoButton("+0.5", onClick = { lengthTenths += 5 }, style = AoButtonStyle.Secondary)
                    }
                }

                Text("Master Apical File (MAF)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(20, 25, 30, 35, 40, 45).forEach { size ->
                        FilterChip(
                            selected = maf == size,
                            onClick = { maf = if (maf == size) null else size },
                            label = { Text("$size/.04", fontSize = 12.sp) }
                        )
                    }
                }

                AoButton(
                    text = "Apply & Next Canal",
                    onClick = { onApply(lengthTenths, maf) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceCanals(
    treatment: Treatment,
    clinicId: String,
    patientId: String,
    uid: String,
    sessions: List<TreatmentSession>,
    sessionRepo: SessionRepository,
    treatmentRepo: TreatmentRepository? = null,
    onDirty: () -> Unit = {}
) {
    val t = treatment
    val mine = remember(sessions, t.id) { sessions.filter { it.treatmentId == t.id } }
    val latestSession = remember(mine) { mine.maxByOrNull { it.sessionNo } }

    var roots by remember(t.id, latestSession?.canalSnapshot) {
        mutableStateOf(
            if (latestSession != null && latestSession.canalSnapshot.isNotEmpty()) {
                latestSession.canalSnapshot
            } else {
                EndoCanals.build(null, EndoCanals.toothOf(t))
            }
        )
    }

    var stepAccess by remember(latestSession?.selections) { mutableStateOf(latestSession?.selections?.get("step_access") == "true") }
    var stepCleaning by remember(latestSession?.selections) { mutableStateOf(latestSession?.selections?.get("step_cleaning") == "true") }
    var stepObturation by remember(latestSession?.selections) { mutableStateOf(latestSession?.selections?.get("step_obturation") == "true") }

    val irrigationOptions = listOf("NaOCl", "EDTA", "CHX", "Ca(OH)2", "Temp Seal")
    var selectedIrrigation by remember(latestSession?.selections) {
        mutableStateOf(
            latestSession?.selections?.get("irrigation")?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
        )
    }

    var editingCanal by remember { mutableStateOf<Pair<String, Canal>?>(null) }
    val completedStepsCount = listOf(stepAccess, stepCleaning, stepObturation).count { it }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Header & Financial Posting Badge
        AoCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = TreatmentLabels.family(t.familyId),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                AoPill(
                    text = "Total: ${t.effectiveAmount ?: 0} EGP (${if (t.status == TreatmentStatus.DONE) "Completed" else "Posted"})",
                    tone = if (t.status == TreatmentStatus.DONE) AoPillTone.Success else AoPillTone.Warning
                )
            }
        }

        // 2. Flexible Steps Bar
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Endo Steps ($completedStepsCount/3)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = stepAccess,
                        onClick = { stepAccess = !stepAccess; onDirty() },
                        label = { Text("Access", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = stepCleaning,
                        onClick = { stepCleaning = !stepCleaning; onDirty() },
                        label = { Text("Cleaning & Shaping", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = stepObturation,
                        onClick = { stepObturation = !stepObturation; onDirty() },
                        label = { Text("Obturation", fontSize = 12.sp) }
                    )
                }
            }
        }

        // 3. Interactive Canal Table & Quick Input
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Canals & Working Length (Tap to edit)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                roots.forEach { r ->
                    Text(r.rootName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.muted)
                    r.canals.forEach { c ->
                        Row(
                            Modifier.fillMaxWidth().clickable { editingCanal = r.rootName to c }.padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(c.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.ink)
                            Text("Length: ${EndoCanals.lengthLabel(c.workingLengthTenths)} | MAF: ${c.apicalSize ?: "-"}", fontSize = 12.sp, color = AoTheme.colors.muted)
                        }
                    }
                }
            }
        }

        // 4. Irrigation & Temporary Dressing Chips
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Irrigation & Dressing", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    irrigationOptions.forEach { opt ->
                        val sel = opt in selectedIrrigation
                        FilterChip(
                            selected = sel,
                            onClick = {
                                selectedIrrigation = if (sel) selectedIrrigation - opt else selectedIrrigation + opt
                                onDirty()
                            },
                            label = { Text(opt, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        // 5. Bottom Save Buttons
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AoButton(
                text = "Save Visit ($completedStepsCount/3)",
                onClick = {
                    saveVisit(sessionRepo, clinicId, patientId, uid, t, roots, stepAccess, stepCleaning, stepObturation, selectedIrrigation, mine, finish = false, treatmentRepo)
                },
                modifier = Modifier.weight(1f),
                style = AoButtonStyle.Secondary
            )
            AoButton(
                text = "Complete All",
                onClick = {
                    stepAccess = true
                    stepCleaning = true
                    stepObturation = true
                    saveVisit(sessionRepo, clinicId, patientId, uid, t, roots, true, true, true, selectedIrrigation, mine, finish = true, treatmentRepo)
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (editingCanal != null) {
        val (rootName, canal) = editingCanal!!
        CanalQuickInputSheet(
            canalName = canal.name,
            initialLengthTenths = canal.workingLengthTenths,
            initialMaf = canal.apicalSize,
            onDismiss = { editingCanal = null },
            onApply = { newLen, newMaf ->
                roots = EndoCanals.setLength(roots, rootName, canal.name, newLen)
                roots = EndoCanals.setApicalSize(roots, rootName, canal.name, newMaf)
                onDirty()
                val allCanals = roots.flatMap { r -> r.canals.map { r.rootName to it } }
                val idx = allCanals.indexOfFirst { it.first == rootName && it.second.name == canal.name }
                if (idx != -1 && idx < allCanals.lastIndex) {
                    editingCanal = allCanals[idx + 1]
                } else {
                    editingCanal = null
                }
            }
        )
    }
}

private fun saveVisit(
    sessionRepo: SessionRepository,
    clinicId: String,
    patientId: String,
    uid: String,
    t: Treatment,
    roots: List<RootCanals>,
    stepAccess: Boolean,
    stepCleaning: Boolean,
    stepObturation: Boolean,
    irrigation: Set<String>,
    mine: List<TreatmentSession>,
    finish: Boolean,
    treatmentRepo: TreatmentRepository?
) {
    val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val todayKey = df.format(Date(System.currentTimeMillis()))
    val todaySession = mine.filter { df.format(Date(it.sessionDate)) == todayKey }.maxByOrNull { it.sessionNo }

    val selectionsMap = mutableMapOf<String, String>()
    if (stepAccess) selectionsMap["step_access"] = "true"
    if (stepCleaning) selectionsMap["step_cleaning"] = "true"
    if (stepObturation) selectionsMap["step_obturation"] = "true"
    if (irrigation.isNotEmpty()) selectionsMap["irrigation"] = irrigation.joinToString(",")

    val doneText = listOfNotNull(
        if (stepAccess) "Access" else null,
        if (stepCleaning) "Cleaning & Shaping" else null,
        if (stepObturation) "Obturation" else null
    ).joinToString(", ").ifEmpty { "Endo session" }

    if (todaySession != null) {
        sessionRepo.update(clinicId, todaySession.copy(canalSnapshot = roots, selections = selectionsMap, done = doneText))
    } else {
        val nextNo = (mine.maxOfOrNull { it.sessionNo } ?: 0) + 1
        val newSession = TreatmentSession(
            id = UUID.randomUUID().toString(),
            patientId = patientId,
            treatmentId = t.id,
            teeth = t.teeth,
            sessionNo = nextNo,
            sessionDate = System.currentTimeMillis(),
            done = doneText,
            canalSnapshot = roots,
            selections = selectionsMap,
            createdBy = uid
        )
        sessionRepo.add(clinicId, newSession)
    }

    if (finish && treatmentRepo != null) {
        treatmentRepo.finish(clinicId, t, uid)
    }
}
