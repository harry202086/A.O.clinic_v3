package com.aoclinic.app.feature.patients

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.i18n.LocaleManager
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.MoneyFormatter
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender

@Composable
internal fun PatientHeader(
    patient: Patient,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primaryTeal = Color(0xFF0D9488)
    val isArabic = LocaleManager.isArabic()

    val ageStr = "${patient.currentAgeYears()} yrs"
    val genderStr = when (patient.gender) {
        PatientGender.MALE -> stringResource(R.string.patient_gender_male)
        PatientGender.FEMALE -> stringResource(R.string.patient_gender_female)
    }
    val fileCodeStr = if (!patient.fileCode.isNullOrBlank()) "#${patient.fileCode}" else ""

    val (balanceRes, balanceTone) = when {
        patient.balance > 0.001 -> R.string.balance_due to AoPillTone.Warning
        patient.balance < -0.001 -> R.string.balance_credit to AoPillTone.Success
        else -> R.string.balance_settled to AoPillTone.Neutral
    }
    val balanceText = stringResource(balanceRes) + ": " + MoneyFormatter.format(kotlin.math.abs(patient.balance), isArabic)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(primaryTeal)
            .statusBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = patient.fullName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (fileCodeStr.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = fileCodeStr,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$ageStr · $genderStr",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    AoPill(text = balanceText, tone = balanceTone)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                onClick = {
                    try {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${patient.phone}"))
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) { }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Call",
                        tint = primaryTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_call),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTeal
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                onClick = {
                    try {
                        val cleanedPhone = patient.phone.replace(Regex("[^\\d+]"), "")
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanedPhone"))
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) { }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Message,
                        contentDescription = "WhatsApp",
                        tint = primaryTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_whatsapp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTeal
                    )
                }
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
    val allTabs = listOf(
        stringResource(R.string.tab_chart) to 0,
        stringResource(R.string.tab_plan) to 2,
        stringResource(R.string.tab_history) to 1,
        stringResource(R.string.tab_finance) to 3,
        stringResource(R.string.tab_file) to 4
    )
    val tabs = visibleTabs(effectiveRole, allTabs)
    val primaryTeal = Color(0xFF0D9488)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { (title, realIdx) ->
                    val isSelected = selectedIndex == realIdx

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onTabSelected(realIdx) }
                            .padding(horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                maxLines = 1,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) primaryTeal else Color(0xFF64748B)
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(primaryTeal)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)
        }
    }
}

internal fun defaultTabFor(role: ClinicRole): Int = if (role == ClinicRole.OWNER) 0 else 3

internal fun visibleTabs(role: ClinicRole, all: List<Pair<String, Int>>): List<Pair<String, Int>> =
    if (role == ClinicRole.OWNER) all else all.filter { it.second == 3 || it.second == 4 }
