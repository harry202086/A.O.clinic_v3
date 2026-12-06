package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.*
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
import com.aoclinic.app.domain.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ToothHistoryStrip(
    tooth: Int,
    findings: List<Finding>,
    treatments: List<Treatment>,
    notation: ToothNotation,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val lines = remember(tooth, findings, treatments, notation, isArabic) {
        ToothHistory.build(tooth, findings, treatments)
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
                lines.take(6).forEach { line ->
                    val label = when (line.kind) {
                        HistoryKind.FINDING -> FindingCatalog.getType(line.typeOrFamilyId)?.name?.forLocale(isArabic) ?: line.typeOrFamilyId
                        HistoryKind.TREATMENT -> TreatmentLabels.family(line.typeOrFamilyId)
                    }
                    val statusStr = when (line.status) {
                        is FindingStatus -> line.status.name
                        is TreatmentStatus -> line.status.name
                        else -> line.status.toString()
                    }
                    val muted = (line.kind == HistoryKind.FINDING && line.status != FindingStatus.ACTIVE) ||
                        (line.kind == HistoryKind.TREATMENT && line.status == TreatmentStatus.CANCELLED)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "$label ($statusStr)",
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                            color = if (muted) AoTheme.colors.muted else AoTheme.colors.ink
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
