package com.aoclinic.app.feature.patients.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.SessionRepository
import com.aoclinic.app.domain.repository.TreatmentRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalWorkspaceSheet(
    treatment: Treatment,
    clinicId: String,
    patientId: String,
    uid: String,
    isArabic: Boolean,
    role: ClinicRole,
    notation: ToothNotation,
    sessions: List<TreatmentSession>,
    sessionRepo: SessionRepository,
    treatmentRepo: TreatmentRepository,
    onDismiss: () -> Unit
) {
    val t = treatment
    val primaryGreen = Color(0xFF0D9488)
    var isEditingPrice by remember { mutableStateOf(false) }
    var overridePriceText by remember { mutableStateOf("") }

    val postingText = when (t.status) {
        TreatmentStatus.PLANNED -> "Not Posted"
        TreatmentStatus.IN_PROGRESS -> "Posted"
        TreatmentStatus.DONE -> "Completed"
        TreatmentStatus.CANCELLED -> "Cancelled"
    }

    val family = PriceCatalog.familyById(t.familyId)
    val groupId = family?.groupId ?: "restorative"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFFF4F7F6)) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(primaryGreen)
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tooth #${t.teeth.joinToString(", ")} — ${TreatmentLabels.family(t.familyId)}",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AoPill(
                                text = "Total: ${t.effectiveAmount ?: 0} EGP ($postingText)",
                                tone = if (t.status == TreatmentStatus.DONE) AoPillTone.Success else AoPillTone.Warning
                            )
                            IconButton(onClick = { isEditingPrice = !isEditingPrice }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Price", tint = Color.White)
                            }
                        }

                        if (isEditingPrice) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AoTextField(
                                    label = "Override Price (EGP)",
                                    value = overridePriceText,
                                    onValueChange = { overridePriceText = it },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        overridePriceText.toDoubleOrNull()?.let { newAmount ->
                                            treatmentRepo.changePrice(clinicId, t, newAmount.toLong(), "Manual override", uid)
                                        }
                                        isEditingPrice = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                                ) {
                                    Text("Apply", color = primaryGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Scrollable Specialty Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (groupId) {
                        "endo" -> EndoWorkspaceContent(
                            treatment = t,
                            clinicId = clinicId,
                            patientId = patientId,
                            uid = uid,
                            sessions = sessions,
                            sessionRepo = sessionRepo,
                            treatmentRepo = treatmentRepo
                        )
                        "restorative" -> RestorativeWorkspaceContent(
                            treatment = t,
                            clinicId = clinicId,
                            patientId = patientId,
                            uid = uid,
                            sessions = sessions,
                            sessionRepo = sessionRepo,
                            treatmentRepo = treatmentRepo
                        )
                        "surgery" -> SurgeryWorkspaceContent(
                            treatment = t,
                            clinicId = clinicId,
                            patientId = patientId,
                            uid = uid,
                            sessions = sessions,
                            sessionRepo = sessionRepo,
                            treatmentRepo = treatmentRepo
                        )
                        else -> ProsthoAndGeneralWorkspaceContent(
                            treatment = t,
                            clinicId = clinicId,
                            patientId = patientId,
                            uid = uid,
                            sessions = sessions,
                            sessionRepo = sessionRepo,
                            treatmentRepo = treatmentRepo
                        )
                    }
                }
            }
        }
    }
}
