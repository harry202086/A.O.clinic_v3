package com.aoclinic.app.domain.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aoclinic.app.R

object TreatmentLabels {
    @Composable
    fun family(familyId: String, ar: Boolean = false): String {
        val res = PriceCatalog.familyById(familyId)?.nameRes
        return if (res != null) stringResource(res) else familyId
    }

    @Composable
    fun specialty(t: Treatment, ar: Boolean = false): String {
        val g = SpecialtyCatalog.specialtyOf(t.familyId, t.selections) ?: return ""
        val res = PriceCatalog.groupById(g)?.nameRes
        return if (res != null) stringResource(res) else g
    }

    @Composable
    fun selections(t: Treatment, ar: Boolean = false): String = t.selections.entries.map { (k, v) ->
        val dim = PriceCatalog.dimensionById(k)
        val value = dim?.values?.firstOrNull { it.id == v }?.let { stringResource(it.labelRes) } ?: v
        (dim?.let { stringResource(it.labelRes) } ?: k) + ": " + value
    }.joinToString(", ")

    @Composable
    fun status(s: TreatmentStatus, ar: Boolean = false): String = stringResource(
        when (s) {
            TreatmentStatus.PLANNED -> R.string.tx_planned
            TreatmentStatus.IN_PROGRESS -> R.string.tx_in_progress
            TreatmentStatus.DONE -> R.string.tx_done
            TreatmentStatus.CANCELLED -> R.string.tx_cancelled
        }
    )
}
