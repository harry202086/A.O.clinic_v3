package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.Bilingual
import com.aoclinic.app.domain.model.EndoCanals
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering
import com.aoclinic.app.domain.model.TreatmentLabels
import com.aoclinic.app.domain.model.TreatmentRow
import com.aoclinic.app.domain.model.TreatmentStatus

@Composable
fun TreatmentRowCard(
    row: TreatmentRow,
    isArabic: Boolean,
    onStart: () -> Unit,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    onPrice: () -> Unit,
    onCanals: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    notation: ToothNotation = ToothNotation.PALMER
) {
    val t = row.treatment
    fun l(en: String, ar: String) = Bilingual(en, ar).forLocale(isArabic)
    val tone = when (t.status) {
        TreatmentStatus.PLANNED -> AoPillTone.Neutral
        TreatmentStatus.IN_PROGRESS -> AoPillTone.Info
        TreatmentStatus.DONE -> AoPillTone.Success
        TreatmentStatus.CANCELLED -> AoPillTone.Warning
    }
    AoCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(TreatmentLabels.family(t.familyId, isArabic), fontSize = 15.sp,
                    fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                AoPill(TreatmentLabels.status(t.status, isArabic), tone = tone)
            }
            val q = listOf(R.string.quadrant_ur, R.string.quadrant_ul, R.string.quadrant_ll, R.string.quadrant_lr).map { stringResource(it) }
            val teeth = t.teeth.joinToString(", ") { f ->
                if (notation == ToothNotation.PALMER) { val p = ToothNumbering.palmerLabel(f); q.getOrElse(p.quadrant - 1) { "" } + ": " + p.number }
                else ToothNumbering.display(f, notation)
            }
            val info = listOf(TreatmentLabels.specialty(t, isArabic), TreatmentLabels.selections(t, isArabic),
                teeth).filter { it.isNotBlank() }
            Text(info.joinToString(" | "), fontSize = 12.sp, color = AoTheme.colors.muted)
            row.amount?.let { Text("$it " + l("EGP", "ج.م"), fontSize = 14.sp, color = AoTheme.colors.ink) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onCanals != null && EndoCanals.applies(t.familyId)) AoButton(l("Canals", "الأعصاب"), onCanals, Modifier.weight(1f), AoButtonStyle.Secondary)
                if (row.canStart) AoButton(l("Start", "ابدأ"), onStart, Modifier.weight(1f))
                if (row.canFinish) AoButton(l("Finish", "خلّص"), onFinish, Modifier.weight(1f))
                if (row.canOverride) AoButton(l("Price", "السعر"), onPrice, Modifier.weight(1f), AoButtonStyle.Secondary)
                if (row.canCancel) AoButton(l("Cancel", "إلغاء"), onCancel, Modifier.weight(1f), AoButtonStyle.Danger)
            }
        }
    }
}
