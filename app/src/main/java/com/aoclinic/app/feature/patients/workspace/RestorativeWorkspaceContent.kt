package com.aoclinic.app.feature.patients.workspace

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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
fun RestorativeWorkspaceContent(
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

    var selectedSurfaces by remember(t.id, latestSession?.id) {
        mutableStateOf(
            latestSession?.selections?.get("surfaces")?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
        )
    }

    var selectedMaterial by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("fill_material") ?: "composite")
    }

    var selectedDepth by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("depth") ?: "Dentin")
    }

    var selectedShade by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("shade") ?: "A2")
    }

    var isFinal by remember(t.id, latestSession?.id) {
        mutableStateOf(latestSession?.selections?.get("stage") != "Temporary")
    }

    // Auto-calculate fill_extent from surface count
    val autoExtent = when (selectedSurfaces.size) {
        0, 1 -> "one_surface"
        2 -> "two_surfaces"
        else -> "three_plus"
    }

    val primaryGreen = Color(0xFF0D9488)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 5-Surface Canvas Diagram
        AoCard(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Tooth Surfaces Diagram (MODBL)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)

                Box(
                    modifier = Modifier.size(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val size = 160f
                                val margin = 40f
                                val centerRect = Rect(margin, margin, size - margin, size - margin)

                                val clickedSurface = when {
                                    centerRect.contains(offset) -> "O"
                                    offset.x < margin -> "M"
                                    offset.x > size - margin -> "D"
                                    offset.y < margin -> "B"
                                    offset.y > size - margin -> "L"
                                    else -> "O"
                                }

                                selectedSurfaces = if (clickedSurface in selectedSurfaces) {
                                    selectedSurfaces - clickedSurface
                                } else {
                                    selectedSurfaces + clickedSurface
                                }
                            }
                        }
                    ) {
                        val w = size.width
                        val h = size.height
                        val m = 45f

                        // Outer square & inner square paths
                        val bPath = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w - m, m); lineTo(m, m); close() }
                        val lPath = Path().apply { moveTo(0f, h); lineTo(w, h); lineTo(w - m, h - m); lineTo(m, h - m); close() }
                        val mPath = Path().apply { moveTo(0f, 0f); lineTo(0f, h); lineTo(m, h - m); lineTo(m, m); close() }
                        val dPath = Path().apply { moveTo(w, 0f); lineTo(w, h); lineTo(w - m, h - m); lineTo(w - m, m); close() }

                        // Fill paths if selected
                        val activeColor = primaryGreen
                        val idleColor = Color(0xFFF1F5F9)

                        drawPath(bPath, color = if ("B" in selectedSurfaces) activeColor else idleColor)
                        drawPath(lPath, color = if ("L" in selectedSurfaces) activeColor else idleColor)
                        drawPath(mPath, color = if ("M" in selectedSurfaces) activeColor else idleColor)
                        drawPath(dPath, color = if ("D" in selectedSurfaces) activeColor else idleColor)

                        // Center Occlusal rect
                        drawRect(
                            color = if ("O" in selectedSurfaces) activeColor else idleColor,
                            topLeft = Offset(m, m),
                            size = androidx.compose.ui.geometry.Size(w - 2 * m, h - 2 * m)
                        )

                        // Borders
                        drawRect(Color.Gray, topLeft = Offset(0f, 0f), size = size, style = Stroke(2f))
                        drawRect(Color.Gray, topLeft = Offset(m, m), size = androidx.compose.ui.geometry.Size(w - 2 * m, h - 2 * m), style = Stroke(2f))
                        drawLine(Color.Gray, Offset(0f, 0f), Offset(m, m), strokeWidth = 2f)
                        drawLine(Color.Gray, Offset(w, 0f), Offset(w - m, m), strokeWidth = 2f)
                        drawLine(Color.Gray, Offset(0f, h), Offset(m, h - m), strokeWidth = 2f)
                        drawLine(Color.Gray, Offset(w, h), Offset(w - m, h - m), strokeWidth = 2f)
                    }
                }

                Text(
                    text = "Selected: ${selectedSurfaces.sorted().joinToString(", ").ifEmpty { "None" }} ($autoExtent)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryGreen
                )
            }
        }

        // Material & Depth/Liner Cards
        AoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Restorative Material", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("composite", "amalgam", "gic", "rmgic", "temporary").forEach { mat ->
                        FilterChip(
                            selected = selectedMaterial == mat,
                            onClick = { selectedMaterial = mat },
                            label = { Text(mat.uppercase(), fontSize = 12.sp) }
                        )
                    }
                }

                Text("Depth & Liner", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Enamel", "Dentin", "Deep Dentin", "Ca(OH)2", "RMGI", "Rubber Dam").forEach { d ->
                        FilterChip(
                            selected = selectedDepth == d,
                            onClick = { selectedDepth = d },
                            label = { Text(d, fontSize = 12.sp) }
                        )
                    }
                }

                Text("Shade", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("A1", "A2", "A3", "A3.5", "B1").forEach { sh ->
                        FilterChip(
                            selected = selectedShade == sh,
                            onClick = { selectedShade = sh },
                            label = { Text(sh, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        // Save & Complete Buttons
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    saveRestorativeVisit(sessionRepo, clinicId, patientId, uid, t, selectedSurfaces, selectedMaterial, selectedDepth, selectedShade, autoExtent, "Temporary", mine, finish = false, treatmentRepo)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Temporary", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    saveRestorativeVisit(sessionRepo, clinicId, patientId, uid, t, selectedSurfaces, selectedMaterial, selectedDepth, selectedShade, autoExtent, "Final", mine, finish = true, treatmentRepo)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = primaryGreen),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Complete Final", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

private fun saveRestorativeVisit(
    sessionRepo: SessionRepository,
    clinicId: String,
    patientId: String,
    uid: String,
    t: Treatment,
    surfaces: Set<String>,
    material: String,
    depth: String,
    shade: String,
    extent: String,
    stage: String,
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
        "surfaces" to surfaces.joinToString(","),
        "fill_material" to material,
        "depth" to depth,
        "shade" to shade,
        "fill_extent" to extent,
        "stage" to stage
    )

    val doneText = "Restoration (${surfaces.joinToString("")}) - $material $shade"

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
