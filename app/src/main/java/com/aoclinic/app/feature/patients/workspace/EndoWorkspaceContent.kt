package com.aoclinic.app.feature.patients.workspace

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.SessionRepository
import com.aoclinic.app.domain.repository.TreatmentRepository
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CanalQuickInputSheet(
    canalName: String,
    initialLengthTenths: Int?,
    initialMaf: Int?,
    onDismiss: () -> Unit,
    onApply: (Int, Int?) -> Unit
) {
    var lengthTenths by remember(canalName, initialLengthTenths) { mutableStateOf(initialLengthTenths ?: 200) }
    var maf by remember(canalName, initialMaf) { mutableStateOf(initialMaf) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = AoTheme.colors.surface
        ) {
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
fun EndoWorkspaceContent(
    treatment: Treatment,
    clinicId: String,
    patientId: String,
    uid: String,
    sessions: List<TreatmentSession>,
    sessionRepo: SessionRepository,
    treatmentRepo: TreatmentRepository
) {
    val t = treatment
    val mine = remember(sessions, t.id) { sessions.filter { it.treatmentId == t.id } }
    val latestSession = remember(mine) { mine.maxByOrNull { it.sessionNo } }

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

    var stepAccess by remember(t.id, latestSession?.id) { mutableStateOf(latestSession?.selections?.get("step_access") == "true") }
    var stepCleaning by remember(t.id, latestSession?.id) { mutableStateOf(latestSession?.selections?.get("step_cleaning") == "true") }
    var stepObturation by remember(t.id, latestSession?.id) { mutableStateOf(latestSession?.selections?.get("step_obturation") == "true") }

    val irrigationOptions = listOf("NaOCl", "EDTA", "CHX", "Ca(OH)2", "Temp Seal")
    var selectedIrrigation by remember(t.id, latestSession?.id) {
        mutableStateOf(
            latestSession?.selections?.get("irrigation")?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
        )
    }

    var editingCanal by remember { mutableStateOf<Pair<String, Canal>?>(null) }
    var showAddCanalDialog by remember { mutableStateOf(false) }
    var customCanalName by remember { mutableStateOf("") }
    val completedStepsCount = listOf(stepAccess, stepCleaning, stepObturation).count { it }

    val primaryGreen = Color(0xFF0D9488)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Steps Selection
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Endo Steps ($completedStepsCount/3)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = stepAccess, onClick = { stepAccess = !stepAccess }, label = { Text("Access", fontSize = 12.sp) })
                    FilterChip(selected = stepCleaning, onClick = { stepCleaning = !stepCleaning }, label = { Text("Cleaning & Shaping", fontSize = 12.sp) })
                    FilterChip(selected = stepObturation, onClick = { stepObturation = !stepObturation }, label = { Text("Obturation", fontSize = 12.sp) })
                }
            }
        }

        // Canals & Working Length Card
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Canals & Working Length", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                    AoButton(
                        text = "+ Add Canal",
                        onClick = { showAddCanalDialog = true },
                        style = AoButtonStyle.Secondary
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF1F5F9)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Canal", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.muted, modifier = Modifier.weight(1f))
                        Text("Length (mm)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.muted, modifier = Modifier.weight(1f))
                        Text("File Size", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.muted, modifier = Modifier.weight(1f))
                    }
                }

                roots.forEach { r ->
                    r.canals.forEach { c ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable { editingCanal = r.rootName to c }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${r.rootName} (${c.name})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.ink, modifier = Modifier.weight(1f))
                            Text(EndoCanals.lengthLabel(c.workingLengthTenths) + " mm", fontSize = 13.sp, color = AoTheme.colors.ink, modifier = Modifier.weight(1f))
                            Text(if (c.apicalSize != null) "${c.apicalSize}/.04" else "-", fontSize = 13.sp, color = AoTheme.colors.ink, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.5.dp)
                    }
                }
            }
        }

        // Irrigation & Dressing Card
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Irrigation & Dressing", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    irrigationOptions.forEach { opt ->
                        val sel = opt in selectedIrrigation
                        FilterChip(
                            selected = sel,
                            onClick = {
                                selectedIrrigation = if (sel) selectedIrrigation - opt else selectedIrrigation + opt
                            },
                            label = { Text(opt, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        // Sticky Bottom Save Bar
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    saveVisit(sessionRepo, clinicId, patientId, uid, t, roots, true, true, true, selectedIrrigation, mine, finish = true, treatmentRepo)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Complete All", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    saveVisit(sessionRepo, clinicId, patientId, uid, t, roots, stepAccess, stepCleaning, stepObturation, selectedIrrigation, mine, finish = false, treatmentRepo)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = primaryGreen),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Visit ($completedStepsCount/3)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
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

    if (showAddCanalDialog) {
        Dialog(onDismissRequest = { showAddCanalDialog = false }) {
            Surface(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(16.dp), color = AoTheme.colors.surface) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Add Canal", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)

                    Text("Quick Suggestions", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MB2", "ML", "DL", "Extra").forEach { name ->
                            FilterChip(
                                selected = customCanalName == name,
                                onClick = { customCanalName = name },
                                label = { Text(name, fontSize = 12.sp) }
                            )
                        }
                    }

                    AoTextField(
                        label = "Custom Canal Name",
                        value = customCanalName,
                        onValueChange = { customCanalName = it },
                        singleLine = true
                    )

                    AoButton(
                        text = "Add Canal",
                        onClick = {
                            if (customCanalName.isNotBlank()) {
                                val targetRootName = roots.firstOrNull()?.rootName ?: "Root"
                                roots = EndoCanals.addCanal(roots, targetRootName, customCanalName.trim())
                                customCanalName = ""
                                showAddCanalDialog = false
                            }
                        },
                        enabled = customCanalName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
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
    if (t.status == TreatmentStatus.PLANNED && treatmentRepo != null) {
        treatmentRepo.start(clinicId, t, uid)
    }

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
