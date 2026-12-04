package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.*
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AttendanceList(days: List<AttendanceDay>, isArabic: Boolean, showAmounts: Boolean, notation: ToothNotation = ToothNotation.PALMER, complaints: Map<LocalDate, String> = emptyMap()) {
    fun l(en: String, ar: String) = Bilingual(en, ar).forLocale(isArabic)
    if (days.isEmpty()) { Text(l("No attendance yet", "لسه مفيش حضور"), fontSize = 13.sp, color = AoTheme.colors.muted); return }
    val q = listOf(R.string.quadrant_ur, R.string.quadrant_ul, R.string.quadrant_ll, R.string.quadrant_lr).map { stringResource(it) }
    val fmt = DateTimeFormatter.ofPattern("EEEE d MMM yyyy", if (isArabic) Locale.forLanguageTag("ar") else Locale.US)
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        days.forEach { d ->
            AoCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), Arrangement.spacedBy(4.dp)) {
                    Text(d.date.format(fmt), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                    complaints[d.date]?.let { c -> Text(l("Complaint", "الشكوى") + ": " + c, fontSize = 13.sp, color = AoTheme.colors.ink) }
                    d.treatments.forEach { t ->
                        val teeth = t.teeth.joinToString(", ") { f -> if (notation == ToothNotation.PALMER) { val p = ToothNumbering.palmerLabel(f); q.getOrElse(p.quadrant - 1) { "" } + ": " + p.number } else ToothNumbering.display(f, notation) }
                        Text("• " + listOf(TreatmentLabels.family(t.familyId, isArabic), teeth, TreatmentLabels.status(t.status, isArabic)).filter { it.isNotBlank() }.joinToString(" | "), fontSize = 12.sp, color = AoTheme.colors.muted)
                    }
                    if (showAmounts) Text(l("Paid", "المدفوع") + ": " + d.paid.toLong() + " " + l("EGP", "ج.م"), fontSize = 14.sp, color = AoTheme.colors.ink)
                }
            }
        }
    }
}
