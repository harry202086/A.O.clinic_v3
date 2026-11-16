package com.aoclinic.app.feature.patients

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.Visit
import com.aoclinic.app.domain.model.VisitStatus
import java.text.SimpleDateFormat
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
    modifier: Modifier = Modifier
) {
    var selectedInnerTab by remember { mutableStateOf(0) }

    val historyVisits = remember(visits) {
        visits.sortedByDescending { it.startedAt }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Inner Chip Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val chips = listOf(
                0 to stringResource(R.string.file_overview),
                1 to stringResource(R.string.file_data),
                2 to stringResource(R.string.file_history),
                3 to stringResource(R.string.tab_medical_history),
                4 to stringResource(R.string.tab_dental_history),
                5 to stringResource(R.string.tab_imaging),
                6 to stringResource(R.string.tab_documents)
            )

            chips.forEach { (index, label) ->
                val isSelected = index == selectedInnerTab
                val isActive = index in 0..2
                val bg = if (isSelected) AoTheme.colors.primary else AoTheme.colors.surface
                val contentColor = when {
                    isSelected -> AoTheme.colors.onPrimary
                    isActive -> AoTheme.colors.ink
                    else -> AoTheme.colors.muted.copy(alpha = 0.5f)
                }

                Box(
                    modifier = Modifier
                        .clip(AoTheme.shapes.chip)
                        .background(bg)
                        .clickable {
                            if (isActive) {
                                selectedInnerTab = index
                            } else {
                                onShowComingSoon()
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = contentColor
                    )
                }
            }
        }

        // Content based on inner tab
        when (selectedInnerTab) {
            0 -> {
                OverviewTabContent(
                    patient = patient,
                    patientsCache = patientsCache,
                    effectiveRole = effectiveRole,
                    ledgerEntries = emptyList(),
                    onNavigateToPatient = onNavigateToPatient
                )
            }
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
                // History List
                Text(
                    text = stringResource(R.string.file_history) + " (${historyVisits.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )

                if (historyVisits.isEmpty()) {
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
