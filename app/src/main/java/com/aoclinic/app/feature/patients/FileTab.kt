package com.aoclinic.app.feature.patients

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.components.PatientAvatar
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.LedgerEntry
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PhoneOwner
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    var openedSection by remember { mutableStateOf<Int?>(null) }

    BackHandler(enabled = openedSection != null) {
        openedSection = null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (openedSection == null) {
            MedicalAlertsCard(
                patient = patient,
                onSaveAlerts = { updatedNotes ->
                    onShowSnackbarMessage("Medical alerts updated")
                }
            )

            OverviewTabContent(
                patient = patient,
                patientsCache = patientsCache,
                effectiveRole = effectiveRole,
                member = member,
                onNavigateToPatient = onNavigateToPatient
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FileSectionRow(
                    icon = Icons.Default.Person,
                    title = stringResource(R.string.file_section_patient_data),
                    onClick = { openedSection = 1 }
                )

                if (effectiveRole == ClinicRole.OWNER) {
                    FileSectionRow(
                        icon = Icons.Default.History,
                        title = stringResource(R.string.file_section_history),
                        onClick = { openedSection = 2 }
                    )
                }

                FileSectionRow(
                    icon = Icons.Default.MedicalServices,
                    title = stringResource(R.string.tab_medical_history),
                    onClick = { openedSection = 3 }
                )

                FileSectionRow(
                    icon = Icons.Default.Image,
                    title = stringResource(R.string.tab_imaging),
                    onClick = { openedSection = 4 }
                )
            }
        } else {
            val sectionTitle = when (openedSection) {
                1 -> stringResource(R.string.file_section_patient_data)
                2 -> stringResource(R.string.file_section_history)
                3 -> stringResource(R.string.tab_medical_history)
                4 -> stringResource(R.string.tab_imaging)
                else -> ""
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { openedSection = null }) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = AoTheme.colors.ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = sectionTitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
            }

            when (openedSection) {
                1 -> {
                    DataTabContent(
                        patient = patient,
                        member = member
                    )
                }
                2 -> {
                    AttendanceSection(member.clinicId, patient.id, ledgerEntries, Locale.getDefault().language == "ar", effectiveRole == ClinicRole.OWNER, notation = notation)
                }
                3 -> {
                    MedicalHistorySection(patient = patient)
                }
                4 -> {
                    ImagingSection()
                }
            }
        }
    }
}

@Composable
private fun MedicalAlertsCard(
    patient: Patient,
    onSaveAlerts: (String) -> Unit
) {
    var notesText by remember(patient.notes) { mutableStateOf(patient.notes ?: "") }
    var isEditing by remember { mutableStateOf(false) }

    AoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Allergies & Chronic Conditions",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                if (!isEditing) {
                    AoButton(
                        text = "Edit",
                        onClick = { isEditing = true },
                        style = AoButtonStyle.Secondary
                    )
                }
            }

            if (isEditing) {
                AoTextField(
                    label = "Medical Alerts / Notes",
                    value = notesText,
                    onValueChange = { notesText = it },
                    singleLine = false
                )
                AoButton(
                    text = "Save Medical Alerts",
                    onClick = {
                        onSaveAlerts(notesText)
                        isEditing = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = notesText.ifBlank { "No allergies or chronic conditions registered." },
                    fontSize = 13.sp,
                    color = if (notesText.isNotBlank()) AoTheme.colors.ink else AoTheme.colors.muted
                )
            }
        }
    }
}

@Composable
private fun OverviewTabContent(
    patient: Patient,
    patientsCache: List<Patient>,
    effectiveRole: ClinicRole,
    member: ClinicMember,
    onNavigateToPatient: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val ownerLabel = when (patient.phoneOwner) {
                    PhoneOwner.PATIENT -> stringResource(R.string.phone_owner_patient)
                    PhoneOwner.FATHER -> stringResource(R.string.phone_owner_father)
                    PhoneOwner.MOTHER -> stringResource(R.string.phone_owner_mother)
                    PhoneOwner.SPOUSE -> stringResource(R.string.phone_owner_spouse)
                    PhoneOwner.OTHER -> stringResource(R.string.phone_owner_other)
                }
                DetailRow(label = stringResource(R.string.patient_phone), value = "${patient.phone} ($ownerLabel)")

                if (!patient.phone2.isNullOrBlank()) {
                    DetailRow(label = stringResource(R.string.patient_phone2), value = patient.phone2)
                }

                if (patient.address.isNotBlank()) {
                    DetailRow(label = stringResource(R.string.patient_address), value = patient.address)
                }

                DetailRow(label = "Treating Doctor", value = member.name ?: "")
            }
        }

        if (!patient.familyId.isNullOrBlank()) {
            val familyMembers = patientsCache.filter { it.familyId == patient.familyId && it.id != patient.id }
            if (familyMembers.isNotEmpty()) {
                AoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.family_card_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        familyMembers.forEach { familyMember ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToPatient(familyMember.id) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PatientAvatar(
                                    gender = familyMember.gender,
                                    ageYears = familyMember.currentAgeYears(),
                                    size = 40.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = familyMember.fullName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AoTheme.colors.ink
                                    )
                                    val roleLabel = familyMember.familyRole ?: ""
                                    if (roleLabel.isNotBlank()) {
                                        Text(
                                            text = roleLabel,
                                            fontSize = 12.sp,
                                            color = AoTheme.colors.muted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DataTabContent(
    patient: Patient,
    member: ClinicMember
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailRow(label = stringResource(R.string.patient_full_name), value = patient.fullName)

                val genderStr = if (patient.gender == PatientGender.MALE) stringResource(R.string.patient_gender_male) else stringResource(R.string.patient_gender_female)
                DetailRow(label = stringResource(R.string.patient_gender), value = genderStr)

                val currentAge = patient.currentAgeYears()
                val ageVal = if (patient.shouldShowAgeMonths()) {
                    stringResource(R.string.age_years_months_text, currentAge, patient.ageMonths ?: 0)
                } else {
                    stringResource(R.string.age_years_text, currentAge)
                }
                DetailRow(label = stringResource(R.string.patient_age), value = ageVal)

                val ownerLabel = when (patient.phoneOwner) {
                    PhoneOwner.PATIENT -> stringResource(R.string.phone_owner_patient)
                    PhoneOwner.FATHER -> stringResource(R.string.phone_owner_father)
                    PhoneOwner.MOTHER -> stringResource(R.string.phone_owner_mother)
                    PhoneOwner.SPOUSE -> stringResource(R.string.phone_owner_spouse)
                    PhoneOwner.OTHER -> stringResource(R.string.phone_owner_other)
                }
                DetailRow(label = stringResource(R.string.patient_phone), value = "${patient.phone} ($ownerLabel)")

                if (!patient.phone2.isNullOrBlank()) {
                    DetailRow(label = stringResource(R.string.patient_phone2), value = patient.phone2)
                }

                if (patient.address.isNotBlank()) {
                    DetailRow(label = stringResource(R.string.patient_address), value = patient.address)
                }

                if (!patient.source.isNullOrBlank()) {
                    DetailRow(label = stringResource(R.string.patient_source), value = patient.source)
                }

                DetailRow(label = "Treating Doctor", value = member.name ?: "")

                DetailRow(label = stringResource(R.string.file_code_label), value = patient.fileCode ?: stringResource(R.string.code_pending))

                val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault()) }
                val formattedCreatedAt = remember(patient.createdAt) {
                    Instant.ofEpochMilli(patient.createdAt).atZone(ZoneId.systemDefault()).format(dateFormatter)
                }
                DetailRow(label = stringResource(R.string.registered_on), value = formattedCreatedAt)
            }
        }
    }
}

@Composable
private fun MedicalHistorySection(patient: Patient) {
    AoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Medical & Dental History", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
            Text(patient.notes?.ifBlank { "No medical history recorded." } ?: "No medical history recorded.", fontSize = 13.sp, color = AoTheme.colors.ink)
        }
    }
}

@Composable
private fun ImagingSection() {
    AoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Radiographs & Imaging", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
            Text("No x-rays or imaging files attached to this patient file.", fontSize = 13.sp, color = AoTheme.colors.muted)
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
        Text(
            text = label,
            fontSize = 13.sp,
            color = AoTheme.colors.muted
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = AoTheme.colors.ink
        )
    }
}

@Composable
private fun FileSectionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    AoCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, tint = AoTheme.colors.ink)
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.ink)
            }
            Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = AoTheme.colors.muted)
        }
    }
}
