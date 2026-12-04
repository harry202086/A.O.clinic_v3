package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.MoneyFormatter
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureLabelFormatter
import com.aoclinic.app.domain.model.ProcedureStatus
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.SessionStatus
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.Visit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TodayTab(
    todayVisit: Visit?,
    unfinishedSessions: List<Session>,
    todaySessions: List<Session>,
    procedures: List<Procedure>,
    allSessions: List<Session>,
    storedBalance: Double,
    effectiveRole: ClinicRole,
    notation: ToothNotation,
    isArabic: Boolean,
    onReceivePaymentClick: () -> Unit,
    onReviewSession: (Session) -> Unit,
    onOpenProcedureScreen: (Procedure) -> Unit,
    onContinueProcedure: (Procedure) -> Unit,
    onResumeProcedure: (Procedure) -> Unit,
    onStartFromPlanClick: () -> Unit,
    onHandoverClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canManage = effectiveRole == ClinicRole.OWNER
    val dateStr = remember { SimpleDateFormat("EEEE, d MMMM yyyy", if (isArabic) Locale.forLanguageTag("ar") else Locale.US).format(Date()) }



    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // (1) Date Strip & Compact Account Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.today_screen_title, dateStr),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
        }

        AoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val (titleRes, tone) = when {
                            storedBalance > 0.001 -> R.string.balance_due to AoPillTone.Warning
                            storedBalance < -0.001 -> R.string.balance_credit to AoPillTone.Success
                            else -> R.string.balance_settled to AoPillTone.Neutral
                        }
                        AoPill(text = stringResource(titleRes), tone = tone)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = MoneyFormatter.format(kotlin.math.abs(storedBalance), isArabic),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (storedBalance > 0.001) AoTheme.colors.danger else AoTheme.colors.ink
                        )
                    }
                    AoButton(
                        text = stringResource(R.string.finance_receive_payment),
                        onClick = onReceivePaymentClick,
                        style = AoButtonStyle.Secondary
                    )
                }
            }

        if (!todayVisit?.chiefComplaint.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.today_complaint) + ": " + todayVisit.chiefComplaint,
                fontSize = 13.sp,
                color = AoTheme.colors.muted,
                modifier = Modifier.fillMaxWidth()
            )
        }



        // (6) Quick Actions Row
        if (canManage) {
            AoButton(
                text = stringResource(R.string.today_start_from_plan),
                onClick = onStartFromPlanClick,
                style = AoButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

}
