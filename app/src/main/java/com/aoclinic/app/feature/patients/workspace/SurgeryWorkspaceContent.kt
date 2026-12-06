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
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.SessionRepository
import com.aoclinic.app.domain.repository.TreatmentRepository
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SurgeryWorkspaceContent(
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

    var carpulesCount by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("carpules")?.toIntOrNull() ?: 2)
    }

    var anesthesiaType by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("anesthesia") ?: "Infiltration")
    }

    var selectedSutures by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("sutures") == "true")
    }

    var selectedGelfoam by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("gelfoam") == "true")
    }

    var selectedCurettage by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("curettage") == "true")
    }

    var visit1Medication by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("visit1_med") == "true")
    }

    var visit2Extracted by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("visit2_extracted") == "true")
    }

    val primaryGreen = Color(0xFF0D9488)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Pre-Op Safety Check
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pre-Op Safety Check", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                Text("Verify patient medical history, blood pressure, and bleeding tendencies before surgical procedure.", fontSize = 12.sp, color = AoTheme.colors.muted)
            }
        }

        // Multi-Select Visit Cards
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Surgical Workflow Visits", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = visit1Medication,
                        onClick = { visit1Medication = !visit1Medication },
                        label = { Text("Visit 1: Pre-Op Medication", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = visit2Extracted,
                        onClick = { visit2Extracted = !visit2Extracted },
                        label = { Text("Visit 2: Extraction Performed", fontSize = 12.sp) }
                    )
                }
            }
        }

        // Anesthesia & Carpules Counter
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Local Anesthesia", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Carpules: $carpulesCount", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AoButton("- 1", onClick = { carpulesCount = maxOf(1, carpulesCount - 1) }, style = AoButtonStyle.Secondary)
                        AoButton("+ 1", onClick = { carpulesCount += 1 }, style = AoButtonStyle.Secondary)
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Infiltration", "Nerve Block", "Intraligamentary").forEach { type ->
                        FilterChip(
                            selected = anesthesiaType == type,
                            onClick = { anesthesiaType = type },
                            label = { Text(type, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        // Closure & Socket Care Toggles
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Closure & Hemostasis", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedSutures, onClick = { selectedSutures = !selectedSutures }, label = { Text("Sutures 3/0", fontSize = 12.sp) })
                    FilterChip(selected = selectedGelfoam, onClick = { selectedGelfoam = !selectedGelfoam }, label = { Text("Gelfoam / Sponge", fontSize = 12.sp) })
                    FilterChip(selected = selectedCurettage, onClick = { selectedCurettage = !selectedCurettage }, label = { Text("Bone Curettage", fontSize = 12.sp) })
                }
            }
        }

        // Save & Complete Buttons
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    saveSurgeryVisit(sessionRepo, clinicId, patientId, uid, t, carpulesCount, anesthesiaType, selectedSutures, selectedGelfoam, selectedCurettage, visit1Medication, visit2Extracted, mine, finish = false, treatmentRepo)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Visit (IN_PROGRESS)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    visit2Extracted = true
                    saveSurgeryVisit(sessionRepo, clinicId, patientId, uid, t, carpulesCount, anesthesiaType, selectedSutures, selectedGelfoam, selectedCurettage, visit1Medication, true, mine, finish = true, treatmentRepo)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = primaryGreen),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Complete Extraction", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

private fun saveSurgeryVisit(
    sessionRepo: SessionRepository,
    clinicId: String,
    patientId: String,
    uid: String,
    t: Treatment,
    carpules: Int,
    anesthesia: String,
    sutures: Boolean,
    gelfoam: Boolean,
    curettage: Boolean,
    visit1: Boolean,
    visit2: Boolean,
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

    val selectionsMap = mapOf(
        "carpules" to carpules.toString(),
        "anesthesia" to anesthesia,
        "sutures" to sutures.toString(),
        "gelfoam" to gelfoam.toString(),
        "curettage" to curettage.toString(),
        "visit1_med" to visit1.toString(),
        "visit2_extracted" to visit2.toString()
    )

    val doneText = if (visit2) "Surgical Extraction Completed" else "Pre-Op Surgical Visit"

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
