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
import androidx.compose.ui.res.stringResource
import com.aoclinic.app.R
import com.aoclinic.app.domain.model.TreatmentRow
import com.aoclinic.app.domain.model.TreatmentScreenState

enum class TreatmentView { ALL, TODAY, PLAN, HISTORY }

fun TreatmentView.hasRows(s: TreatmentScreenState) = when (this) {
    TreatmentView.ALL -> true
    TreatmentView.TODAY -> s.inProgress.isNotEmpty()
    TreatmentView.PLAN -> s.planned.isNotEmpty()
    else -> s.done.isNotEmpty() || s.cancelled.isNotEmpty()
}
fun TreatmentView.hintRes(): Int = when (this) {
    TreatmentView.PLAN -> R.string.tx_empty_plan
    TreatmentView.HISTORY -> R.string.tx_empty_history
    else -> R.string.tx_empty_all
}

@Composable
fun TreatmentsSection(
    state: TreatmentScreenState,
    isArabic: Boolean,
    onStart: (String) -> Unit, onFinish: (String) -> Unit,
    onCancel: (String) -> Unit, onPrice: (String) -> Unit,
    modifier: Modifier = Modifier,
    view: TreatmentView = TreatmentView.ALL,
    notation: com.aoclinic.app.domain.model.ToothNotation = com.aoclinic.app.domain.model.ToothNotation.PALMER,
    onCanals: ((String) -> Unit)? = null,
    onOpen: ((String) -> Unit)? = null
) {
    @Composable
    fun group(titleRes: Int, rows: List<TreatmentRow>, total: Long?) {
        if (rows.isEmpty()) return
        val head = stringResource(titleRes) + " (" + rows.size + ")" +
            (total?.let { " - $it " + stringResource(R.string.tx_egp) } ?: "")
        Text(head, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
        rows.forEach {
            val id = it.treatment.id
            TreatmentRowCard(it, isArabic, { onStart(id) }, { onFinish(id) }, { onCancel(id) }, { onPrice(id) }, notation = notation, onCanals = onCanals?.let { c -> { c(id) } }, onOpen = onOpen?.let { o -> { o(id) } })
        }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (view == TreatmentView.ALL || view == TreatmentView.TODAY) group(R.string.tx_in_progress, state.inProgress, null)
        if (view == TreatmentView.ALL || view == TreatmentView.PLAN) group(R.string.tx_planned, state.planned, state.plannedTotal)
        if (view == TreatmentView.ALL || view == TreatmentView.HISTORY) group(R.string.tx_done, state.done, state.doneTotal)
        if (view == TreatmentView.ALL || view == TreatmentView.HISTORY) group(R.string.tx_cancelled, state.cancelled, null)
    }
}
