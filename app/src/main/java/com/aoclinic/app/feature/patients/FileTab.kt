package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.LedgerEntry
import com.aoclinic.app.domain.model.Patient

@Composable
fun FileTab(
    patient: Patient,
    patientsCache: List<Patient>,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    state: PatientCenterUiState,
    viewModel: PatientCenterViewModel,
    onNavigateToPatient: (String) -> Unit,
    onShowSnackbarMessage: (String) -> Unit,
    onShowComingSoon: () -> Unit = {},
    ledgerEntries: List<LedgerEntry> = emptyList(),
    notation: com.aoclinic.app.domain.model.ToothNotation = com.aoclinic.app.domain.model.ToothNotation.PALMER,
    modifier: Modifier = Modifier
) {
    var isEditingAlerts by remember { mutableStateOf(false) }
    var alertsText by remember(patient.notes) { mutableStateOf(patient.notes ?: "") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Medical Alerts Card (Editable & Savable)
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Medical Alerts & Chronic Conditions",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    if (!isEditingAlerts) {
                        AoButton(
                            text = "Edit",
                            onClick = {
                                viewModel.openEditMode(effectiveRole)
                                viewModel.onNotesChange(patient.notes ?: "")
                                isEditingAlerts = true
                            },
                            style = AoButtonStyle.Secondary
                        )
                    }
                }

                if (isEditingAlerts) {
                    AoTextField(
                        label = "Notes / Allergies",
                        value = alertsText,
                        onValueChange = {
                            alertsText = it
                            viewModel.onNotesChange(it)
                        },
                        singleLine = false
                    )
                    AoButton(
                        text = "Save Medical Alerts",
                        onClick = {
                            viewModel.saveEdits(member.clinicId, effectiveRole) {
                                isEditingAlerts = false
                                onShowSnackbarMessage("Medical alerts updated successfully")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = alertsText.ifBlank { "No medical alerts or allergies recorded." },
                        fontSize = 13.sp,
                        color = if (alertsText.isNotBlank()) AoTheme.colors.ink else AoTheme.colors.muted
                    )
                }
            }
        }

        // Patient Details Card
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Patient Personal & File Information",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                HorizontalDivider(color = AoTheme.colors.divider)
                DetailRow(label = stringResource(R.string.patient_full_name), value = patient.fullName)
                DetailRow(label = stringResource(R.string.patient_phone), value = patient.phone)
                if (!patient.phone2.isNullOrBlank()) {
                    DetailRow(label = stringResource(R.string.patient_phone2), value = patient.phone2)
                }
                if (patient.address.isNotBlank()) {
                    DetailRow(label = stringResource(R.string.patient_address), value = patient.address)
                }
                DetailRow(label = stringResource(R.string.file_code_label), value = patient.fileCode ?: "N/A")
                DetailRow(label = "Treating Doctor", value = member.name ?: "N/A")
            }
        }

        // Visits & History Section
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Visits & Financial Ledger History",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                HorizontalDivider(color = AoTheme.colors.divider)
                if (ledgerEntries.isEmpty()) {
                    Text(
                        text = "No visits or financial transactions recorded yet.",
                        fontSize = 13.sp,
                        color = AoTheme.colors.muted
                    )
                } else {
                    ledgerEntries.take(5).forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = entry.description ?: entry.reason ?: entry.type.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AoTheme.colors.ink)
                            Text(text = "${entry.amount.toInt()} EGP", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 13.sp, color = AoTheme.colors.muted)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.ink)
    }
}
