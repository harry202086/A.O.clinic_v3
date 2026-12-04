package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.Bilingual
import com.aoclinic.app.domain.model.TreatmentRow
import com.aoclinic.app.domain.model.TreatmentScreenState

enum class TreatmentView { ALL, TODAY, PLAN }

@Composable
fun TreatmentsSection(
    state: TreatmentScreenState,
    isArabic: Boolean,
    onStart: (String) -> Unit, onFinish: (String) -> Unit,
    onCancel: (String) -> Unit, onPrice: (String) -> Unit,
    modifier: Modifier = Modifier,
    view: TreatmentView = TreatmentView.ALL
) {
    @Composable
    fun group(en: String, ar: String, rows: List<TreatmentRow>, total: Long?) {
        if (rows.isEmpty()) return
        val head = Bilingual(en, ar).forLocale(isArabic) + " (" + rows.size + ")" +
            (total?.let { " - $it" } ?: "")
        Text(head, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
        rows.forEach {
            val id = it.treatment.id
            TreatmentRowCard(it, isArabic, { onStart(id) }, { onFinish(id) }, { onCancel(id) }, { onPrice(id) })
        }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (view != TreatmentView.PLAN) group("In progress", "جاري", state.inProgress, null)
        if (view != TreatmentView.TODAY) group("Planned", "مخطط", state.planned, state.plannedTotal)
        if (view != TreatmentView.TODAY) group("Done", "تم", state.done, state.doneTotal)
        if (view != TreatmentView.TODAY) group("Cancelled", "ملغي", state.cancelled, null)
    }
}
