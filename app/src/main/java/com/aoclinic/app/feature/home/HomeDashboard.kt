package com.aoclinic.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.core.util.NetworkMonitor
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import org.koin.compose.koinInject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeDashboard(
    member: ClinicMember,
    effectiveRole: ClinicRole,
    onShowComingSoon: () -> Unit,
    onNavigateToAddPatient: () -> Unit = onShowComingSoon,
    modifier: Modifier = Modifier,
    networkMonitor: NetworkMonitor = koinInject()
) {
    val isOnline by networkMonitor.isOnline.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        DashboardHeader(
            effectiveRole = effectiveRole,
            isOnline = isOnline
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (effectiveRole) {
                ClinicRole.OWNER -> OwnerDashboard(onShowComingSoon = onShowComingSoon)
                ClinicRole.DOCTOR -> DoctorDashboard(onShowComingSoon = onShowComingSoon)
                ClinicRole.ASSISTANT -> AssistantDashboard(
                    onShowComingSoon = onShowComingSoon,
                    onNavigateToAddPatient = onNavigateToAddPatient
                )
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    effectiveRole: ClinicRole,
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentLocale = context.resources.configuration.locales[0]
    val pattern = if (currentLocale.language == "ar") "EEEE، d MMMM" else "EEEE, d MMMM"
    val dateFormatter = DateTimeFormatter.ofPattern(pattern, currentLocale)
    val formattedDate = LocalDate.now().format(dateFormatter)

    val roleText = when (effectiveRole) {
        ClinicRole.OWNER -> stringResource(id = R.string.role_owner)
        ClinicRole.DOCTOR -> stringResource(id = R.string.role_doctor)
        ClinicRole.ASSISTANT -> stringResource(id = R.string.role_assistant)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formattedDate,
                fontSize = 13.sp,
                color = AoTheme.colors.muted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(id = R.string.today_title),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AoPill(
                text = stringResource(if (isOnline) R.string.status_online else R.string.status_offline),
                tone = if (isOnline) AoPillTone.Success else AoPillTone.Neutral
            )
            AoPill(
                text = roleText,
                tone = AoPillTone.Info
            )
        }
    }
}

@Composable
fun OwnerDashboard(
    onShowComingSoon: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. KPI strip card (4 columns)
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KpiColumn(
                    value = "—",
                    label = stringResource(R.string.kpi_today),
                    modifier = Modifier.weight(1f)
                )
                KpiDivider()
                KpiColumn(
                    value = "—",
                    label = stringResource(R.string.kpi_remaining),
                    modifier = Modifier.weight(1f)
                )
                KpiDivider()
                KpiColumn(
                    value = "—",
                    label = stringResource(R.string.kpi_collected),
                    modifier = Modifier.weight(1f)
                )
                KpiDivider()
                KpiColumn(
                    value = "—",
                    label = stringResource(R.string.kpi_pending),
                    valueColor = AoTheme.colors.warning,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2. Card "schedule_title"
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.schedule_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Text(
                        text = stringResource(R.string.see_all),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AoTheme.colors.primary,
                        modifier = Modifier.clickable { onShowComingSoon() }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                EmptyStateContent(
                    icon = Icons.Default.CalendarMonth,
                    message = stringResource(R.string.no_appointments)
                )
            }
        }

        // 3. Card with revenue_title
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.revenue_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "—",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.revenue_empty),
                    fontSize = 13.sp,
                    color = AoTheme.colors.muted
                )
            }
        }

        // 4. Section title needs_followup in danger color
        Text(
            text = stringResource(R.string.needs_followup),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AoTheme.colors.danger
        )

        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                EmptyStateContent(
                    icon = Icons.Default.CheckCircleOutline,
                    message = stringResource(R.string.no_followups)
                )
            }
        }

        // 5. Two buttons side by side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AoButton(
                text = stringResource(R.string.new_visit),
                onClick = onShowComingSoon,
                style = AoButtonStyle.Primary,
                modifier = Modifier.weight(1f)
            )
            AoButton(
                text = stringResource(R.string.book_appointment),
                onClick = onShowComingSoon,
                style = AoButtonStyle.Secondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun DoctorDashboard(
    onShowComingSoon: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Primary-color hero card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AoTheme.shapes.card)
                .background(AoTheme.colors.primary)
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.next_patient),
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.no_next_patient),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onShowComingSoon,
                    shape = AoTheme.shapes.button,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = AoTheme.colors.primary
                    ),
                    modifier = Modifier.height(44.dp)
                ) {
                    Text(
                        text = stringResource(R.string.start_visit),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. Section open_procedures
        Text(
            text = stringResource(R.string.open_procedures),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AoTheme.colors.ink
        )

        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                EmptyStateContent(
                    icon = Icons.Default.MedicalServices,
                    message = stringResource(R.string.no_open_procedures)
                )
            }
        }

        // 3. Section todays_list
        Text(
            text = stringResource(R.string.todays_list),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AoTheme.colors.ink
        )

        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                EmptyStateContent(
                    icon = Icons.Default.CalendarMonth,
                    message = stringResource(R.string.no_appointments)
                )
            }
        }
    }
}

@Composable
fun AssistantDashboard(
    onShowComingSoon: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToAddPatient: () -> Unit = onShowComingSoon
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. KPI strip card (3 columns)
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KpiColumn(
                    value = "—",
                    label = stringResource(R.string.kpi_arrived),
                    modifier = Modifier.weight(1f)
                )
                KpiDivider()
                KpiColumn(
                    value = "—",
                    label = stringResource(R.string.kpi_waiting),
                    valueColor = AoTheme.colors.warning,
                    labelColor = AoTheme.colors.warning,
                    modifier = Modifier.weight(1f)
                )
                KpiDivider()
                KpiColumn(
                    value = "—",
                    label = stringResource(R.string.kpi_in_chair),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2. Card waiting_room
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.waiting_room),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(16.dp))
                EmptyStateContent(
                    icon = Icons.Default.People,
                    message = stringResource(R.string.no_waiting)
                )
            }
        }

        // 3. Card due_today
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.due_today),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "—",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(12.dp))
                AoButton(
                    text = stringResource(R.string.receive_payment),
                    onClick = onShowComingSoon,
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 4. Card followup_required
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.followup_required),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "—",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(12.dp))
                AoButton(
                    text = stringResource(R.string.open_list),
                    onClick = onShowComingSoon,
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 5. Two buttons side by side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AoButton(
                text = stringResource(R.string.new_patient),
                onClick = onNavigateToAddPatient,
                style = AoButtonStyle.Primary,
                modifier = Modifier.weight(1f)
            )
            AoButton(
                text = stringResource(R.string.book_appointment),
                onClick = onShowComingSoon,
                style = AoButtonStyle.Secondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KpiColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AoTheme.colors.ink,
    labelColor: Color = AoTheme.colors.muted
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        Text(
            text = value,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = labelColor
        )
    }
}

@Composable
private fun KpiDivider() {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 4.dp)
            .size(width = 1.dp, height = 36.dp)
            .background(AoTheme.colors.divider)
    )
}

@Composable
private fun EmptyStateContent(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(AoTheme.colors.tealTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AoTheme.colors.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = message,
            fontSize = 14.sp,
            color = AoTheme.colors.muted
        )
    }
}
