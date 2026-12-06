package com.aoclinic.app.feature.patients.workspace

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
fun ProsthoAndGeneralWorkspaceContent(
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

    val family = PriceCatalog.familyById(t.familyId)
    val isProstho = family?.groupId == "prosth_fixed" || family?.groupId == "prosth_removable"

    var stepPrep by remember(t.id, latestSession?.id) { mutableStateOf(latestSession?.selections?.get("step_prep") == "true") }
    var stepTryIn by remember(t.id, latestSession?.id) { mutableStateOf(latestSession?.selections?.get("step_try_in") == "true") }
    var stepDelivery by remember(t.id, latestSession?.id) { mutableStateOf(latestSession?.selections?.get("step_delivery") == "true") }

    var selectedShade by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("shade") ?: "A2")
    }

    var labName by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("lab_name") ?: "")
    }

    var tempPlaced by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("temp_placed") == "true")
    }

    var sessionNote by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("note") ?: "")
    }

    val primaryGreen = Color(0xFF0D9488)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isProstho) {
            // Prostho Stages Card
            AoCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Prosthodontic Stages", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = stepPrep, onClick = { stepPrep = !stepPrep }, label = { Text("Prep & Impression", fontSize = 12.sp) })
                        FilterChip(selected = stepTryIn, onClick = { stepTryIn = !stepTryIn }, label = { Text("Try-in", fontSize = 12.sp) })
                        FilterChip(selected = stepDelivery, onClick = { stepDelivery = !stepDelivery }, label = { Text("Delivery", fontSize = 12.sp) })
                    }
                }
            }

            // Prostho Details Card
            AoCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Shade & Lab Details", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)

                    Text("Shade Selection", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A1", "A2", "A3", "A3.5", "B1", "BL2").forEach { sh ->
                            FilterChip(
                                selected = selectedShade == sh,
                                onClick = { selectedShade = sh },
                                label = { Text(sh, fontSize = 12.sp) }
                            )
                        }
                    }

                    AoTextField(
                        label = "Lab Name (optional)",
                        value = labName,
                        onValueChange = { labName = it },
                        singleLine = true
                    )

                    FilterChip(
                        selected = tempPlaced,
                        onClick = { tempPlaced = !tempPlaced },
                        label = { Text("Temporary Crown/Denture Placed", fontSize = 12.sp) }
                    )
                }
            }
        } else {
            // Diagnostic & Perio Notes Card
            AoCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Procedure Notes", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                    AoTextField(
                        label = "Session Notes",
                        value = sessionNote,
                        onValueChange = { sessionNote = it },
                        singleLine = false
                    )
                }
            }
        }

        // Bottom Save Buttons
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    saveProsthoVisit(sessionRepo, clinicId, patientId, uid, t, isProstho, stepPrep, stepTryIn, stepDelivery, selectedShade, labName, tempPlaced, sessionNote, mine, finish = false, treatmentRepo)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Visit", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    stepDelivery = true
                    saveProsthoVisit(sessionRepo, clinicId, patientId, uid, t, isProstho, stepPrep, stepTryIn, true, selectedShade, labName, tempPlaced, sessionNote, mine, finish = true, treatmentRepo)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = primaryGreen),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Complete Procedure", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

private fun saveProsthoVisit(
    sessionRepo: SessionRepository,
    clinicId: String,
    patientId: String,
    uid: String,
    t: Treatment,
    isProstho: Boolean,
    prep: Boolean,
    tryIn: Boolean,
    delivery: Boolean,
    shade: String,
    lab: String,
    tempPlaced: Boolean,
    note: String,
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
    if (isProstho) {
        if (prep) selectionsMap["step_prep"] = "true"
        if (tryIn) selectionsMap["step_try_in"] = "true"
        if (delivery) selectionsMap["step_delivery"] = "true"
        selectionsMap["shade"] = shade
        if (lab.isNotBlank()) selectionsMap["lab_name"] = lab
        if (tempPlaced) selectionsMap["temp_placed"] = "true"
    } else {
        if (note.isNotBlank()) selectionsMap["note"] = note
    }

    val doneText = if (isProstho) {
        listOfNotNull(
            if (prep) "Prep & Impression" else null,
            if (tryIn) "Try-in" else null,
            if (delivery) "Delivery" else null
        ).joinToString(", ").ifEmpty { "Prostho visit" }
    } else {
        note.ifBlank { "Procedure visit" }
    }

    if (todaySession != null) {
        sessionRepo.update(clinicId, todaySession.copy(selections = selectionsMap, done = doneText))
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
            selections = selectionsMap,
            createdBy = uid
        )
        sessionRepo.add(clinicId, newSession)
    }

    if (finish && treatmentRepo != null) {
        treatmentRepo.finish(clinicId, t, uid)
    }
}
