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
import androidx.compose.material.icons.filled.PersonalInjury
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.components.PatientAvatar
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.FamilyRole
import com.aoclinic.app.domain.model.LedgerEntry
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PhoneOwner
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.Visit
import com.aoclinic.app.domain.model.VisitStatus
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
fun FileTab(
    patient: Patient,
    patientsCache: List<Patient>,
    visits: List<Visit>,
    procedures: List<Procedure>,
    sessions: List<Session>,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    state: PatientCenterUiState,
    viewModel: PatientCenterViewModel,
    onNavigateToPatient: (String) -> Unit,
    onSelectVisit: (Visit) -> Unit,
    onShowSnackbarMessage: (String) -> Unit,
    onShowComingSoon: () -> Unit,
    ledgerEntries: List<LedgerEntry> = emptyList(),
    notation: com.aoclinic.app.domain.model.ToothNotation = com.aoclinic.app.domain.model.ToothNotation.PALMER,
    modifier: Modifier = Modifier
) {
    var openedSection by remember { mutableStateOf<Int?>(null) }

    BackHandler(enabled = openedSection != null) {
        openedSection = null
    }

    val historyVisits = remember(visits) {
        visits.sortedByDescending { it.startedAt }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (openedSection == null) {
            // Summary / Overview Cards
            OverviewTabContent(
                patient = patient,
                patientsCache = patientsCache,
                effectiveRole = effectiveRole,
                ledgerEntries = emptyList(),
                onNavigateToPatient = onNavigateToPatient
            )

            // Section Rows
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FileSectionRow(
                    icon = Icons.Default.Person,
                    title = stringResource(R.string.file_section_patient_data),
                    enabled = true,
                    onClick = { openedSection = 1 }
                )

                FileSectionRow(
                    icon = Icons.Default.History,
                    title = stringResource(R.string.file_section_history),
                    enabled = true,
                    onClick = { openedSection = 2 }
                )

                FileSectionRow(
                    icon = Icons.Default.MedicalServices,
                    title = stringResource(R.string.tab_medical_history),
                    enabled = false,
                    onClick = {}
                )

                FileSectionRow(
                    icon = Icons.Default.PersonalInjury,
                    title = stringResource(R.string.tab_dental_history),
                    enabled = false,
                    onClick = {}
                )

                FileSectionRow(
                    icon = Icons.Default.Image,
                    title = stringResource(R.string.tab_imaging),
                    enabled = false,
                    onClick = {}
                )

                FileSectionRow(
                    icon = Icons.Default.Description,
                    title = stringResource(R.string.tab_documents),
                    enabled = false,
                    onClick = {}
                )
            }
        } else {
            // Header Row with Back Button
            val sectionTitle = when (openedSection) {
                1 -> stringResource(R.string.file_section_patient_data)
                2 -> stringResource(R.string.file_section_history)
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
                        state = state,
                        member = member,
                        effectiveRole = effectiveRole,
                        viewModel = viewModel,
                        onShowSnackbarMessage = onShowSnackbarMessage
                    )
                }
                2 -> {
                    AttendanceSection(member.clinicId, patient.id, ledgerEntries, Locale.getDefault().language == "ar", effectiveRole == ClinicRole.OWNER, notation = notation)
                    if (false) if (historyVisits.isEmpty()) {
                        Text(
                            text = stringResource(R.string.history_empty),
                            fontSize = 13.sp,
                            color = AoTheme.colors.muted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            historyVisits.forEach { visit ->
                                val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(visit.startedAt))
                                val visitProcs = procedures.filter { proc ->
                                    proc.visitId == visit.id || sessions.any { s -> s.procedureId == proc.id && s.visitId == visit.id }
                                }

                                val isClosed = visit.status == VisitStatus.CLOSED
                                val statusRes = if (isClosed) R.string.visit_status_closed else R.string.visit_status_open
                                val tone = if (isClosed) AoPillTone.Neutral else AoPillTone.Warning

                                AoCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectVisit(visit) }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = stringResource(R.string.visit_started_title, dateStr),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AoTheme.colors.ink
                                            )
                                            AoPill(text = stringResource(statusRes), tone = tone)
                                        }

                                        if (!visit.chiefComplaint.isNullOrBlank()) {
                                            Text(
                                                text = visit.chiefComplaint,
                                                fontSize = 12.sp,
                                                color = AoTheme.colors.muted
                                            )
                                        }

                                        Text(
                                            text = "${visitProcs.size} procedure(s)",
                                            fontSize = 12.sp,
                                            color = AoTheme.colors.primary,
                                            fontWeight = FontWeight.Bold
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
private fun OverviewTabContent(
    patient: Patient,
    patientsCache: List<Patient>,
    effectiveRole: ClinicRole,
    ledgerEntries: List<LedgerEntry>,
    onNavigateToPatient: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Contact Card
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
            }
        }

        // 2. Family Card (Shown ONLY when familyId != null)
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

        // 3. Notes Card (Shown ONLY when notes is not blank)
        if (!patient.notes.isNullOrBlank()) {
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.notes_card_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = patient.notes,
                        fontSize = 13.sp,
                        color = AoTheme.colors.ink
                    )
                }
            }
        }
    }
}

@Composable
private fun DataTabContent(
    patient: Patient,
    state: PatientCenterUiState,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    viewModel: PatientCenterViewModel,
    onShowSnackbarMessage: (String) -> Unit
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

                if (!patient.notes.isNullOrBlank()) {
                    DetailRow(label = stringResource(R.string.patient_notes), value = patient.notes)
                }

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
    enabled: Boolean,
    onClick: () -> Unit
) {
    val contentColor = if (enabled) AoTheme.colors.ink else AoTheme.colors.muted.copy(alpha = 0.5f)

    AoCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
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
                Icon(imageVector = icon, contentDescription = null, tint = contentColor)
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = contentColor)
            }

            if (enabled) {
                Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = AoTheme.colors.muted)
            } else {
                AoPill(text = stringResource(R.string.file_coming_soon), tone = AoPillTone.Neutral)
            }
        }
    }
}
