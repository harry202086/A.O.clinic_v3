package com.aoclinic.app.feature.patients

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.PatientAvatar
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender

@Composable
internal fun PatientHeaderCard(
    patient: Patient,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit
) {
    val ageStr = "${patient.currentAgeYears()} yrs"
    val genderStr = when (patient.gender) {
        PatientGender.MALE -> stringResource(R.string.patient_gender_male)
        PatientGender.FEMALE -> stringResource(R.string.patient_gender_female)
    }

    AoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PatientAvatar(gender = patient.gender, ageYears = patient.currentAgeYears(), size = 48.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = patient.fullName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Text(
                        text = "$ageStr · $genderStr",
                        fontSize = 13.sp,
                        color = AoTheme.colors.muted
                    )
                }
            }

            HorizontalDivider(color = AoTheme.colors.divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AoButton(
                        text = stringResource(R.string.action_call),
                        onClick = onCallClick,
                        style = AoButtonStyle.Secondary
                    )
                    AoButton(
                        text = stringResource(R.string.action_whatsapp),
                        onClick = onWhatsAppClick,
                        style = AoButtonStyle.Secondary
                    )
                }
                Text(
                    text = "${patient.phone}",
                    fontSize = 13.sp,
                    color = AoTheme.colors.ink,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
internal fun PatientTabRow(
    selectedIndex: Int,
    effectiveRole: ClinicRole,
    onTabSelected: (Int) -> Unit
) {
    val ar = java.util.Locale.getDefault().language == "ar"
    val allTabs = listOf(
        (if (ar) "العلاج الجاري" else "Active treatment") to 0,
        stringResource(R.string.tab_plan) to 2,
        (if (ar) "السجل العلاجي" else "Treatment history") to 1,
        stringResource(R.string.tab_finance) to 3,
        stringResource(R.string.tab_file) to 4
    )
    val tabs = visibleTabs(effectiveRole, allTabs)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEach { (title, realIdx) ->
            val isSelected = selectedIndex == realIdx

            Box(
                modifier = Modifier
                    .clip(AoTheme.shapes.chip)
                    .background(if (isSelected) AoTheme.colors.primary else AoTheme.colors.surface)
                    .clickable { onTabSelected(realIdx) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) AoTheme.colors.onPrimary else AoTheme.colors.ink
                )
            }
        }
    }
}

internal fun defaultTabFor(role: ClinicRole): Int = if (role == ClinicRole.OWNER) 0 else 3

internal fun visibleTabs(role: ClinicRole, all: List<Pair<String, Int>>): List<Pair<String, Int>> =
    if (role == ClinicRole.OWNER) all else all.filter { it.second == 3 || it.second == 4 }
