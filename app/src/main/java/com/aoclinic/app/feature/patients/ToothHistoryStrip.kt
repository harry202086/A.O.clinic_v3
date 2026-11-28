package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.Finding
import com.aoclinic.app.domain.model.FindingCatalog
import com.aoclinic.app.domain.model.FindingStatus
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureLabelFormatter
import com.aoclinic.app.domain.model.ProcedureStatus
import com.aoclinic.app.domain.model.ToothNotation
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HistoryLine(val text: String, val dateMs: Long, val muted: Boolean)

@Composable
internal fun ToothHistoryStrip(
    tooth: Int,
    findings: List<Finding>,
    procedures: List<Procedure>,
    notation: ToothNotation,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val inProgressStr = stringResource(R.string.procedure_status_in_progress)

    val lines = remember(tooth, findings, procedures, notation, isArabic, inProgressStr) {
        val fLines = findings.filter { tooth in it.teeth && it.status != FindingStatus.CANCELLED }.map { f ->
            val text = (FindingCatalog.getType(f.typeId)?.name?.forLocale(isArabic) ?: f.typeId) +
                (if (f.surfaces.isNotEmpty()) " · " + f.surfaces.joinToString("") else "")
            HistoryLine(text = text, dateMs = f.examDate, muted = f.status != FindingStatus.ACTIVE)
        }

        val pLines = procedures.filter { tooth in it.teeth && it.status != ProcedureStatus.CANCELLED }.map { p ->
            val text = ProcedureLabelFormatter.formatProcedure(p, notation, isArabic) +
                (if (p.status == ProcedureStatus.IN_PROGRESS) " ($inProgressStr)" else "")
            HistoryLine(text = text, dateMs = p.completedAt ?: p.startedAt, muted = false)
        }

        (fLines + pLines).sortedByDescending { it.dateMs }.take(6)
    }

    AoCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.chair_history_title),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            if (lines.isEmpty()) {
                Text(
                    text = stringResource(R.string.chair_history_empty),
                    fontSize = 12.sp,
                    color = AoTheme.colors.muted
                )
            } else {
                lines.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = line.text,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                            color = if (line.muted) AoTheme.colors.muted else AoTheme.colors.ink
                        )
                        Text(
                            text = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(line.dateMs)),
                            fontSize = 11.sp,
                            color = AoTheme.colors.muted
                        )
                    }
                }
            }
        }
    }
}
