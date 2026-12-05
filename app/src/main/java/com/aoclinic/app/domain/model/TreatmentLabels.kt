package com.aoclinic.app.domain.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aoclinic.app.R

object TreatmentLabels {
    @Composable
    fun family(familyId: String): String {
        val res = PriceCatalog.familyById(familyId)?.nameRes
        return if (res != null) stringResource(res) else familyId
    }

    fun family(familyId: String, ar: Boolean): String {
        return when (familyId) {
            "veneer" -> if (ar) "فينير" else "Veneer"
            else -> familyId
        }
    }

    @Composable
    fun specialty(t: Treatment): String {
        val g = SpecialtyCatalog.specialtyOf(t.familyId, t.selections) ?: return ""
        val res = PriceCatalog.groupById(g)?.nameRes
        return if (res != null) stringResource(res) else g
    }

    fun specialty(t: Treatment, ar: Boolean): String {
        val g = SpecialtyCatalog.specialtyOf(t.familyId, t.selections) ?: return ""
        return if (g == "prosth_fixed") (if (ar) "التركيبات الثابتة" else "Fixed prosthodontics") else g
    }

    @Composable
    fun selections(t: Treatment): String = t.selections.entries.map { (k, v) ->
        val dim = PriceCatalog.dimensionById(k)
        val value = dim?.values?.firstOrNull { it.id == v }?.let { stringResource(it.labelRes) } ?: v
        (dim?.let { stringResource(it.labelRes) } ?: k) + ": " + value
    }.joinToString(", ")

    fun selections(t: Treatment, ar: Boolean): String = t.selections.entries.map { (_, _) ->
        val dimLabel = if (ar) "الخامة" else "Material"
        val value = if (ar) "بورسلين" else "Porcelain"
        "$dimLabel: $value"
    }.joinToString(", ")

    @Composable
    fun status(s: TreatmentStatus): String = stringResource(
        when (s) {
            TreatmentStatus.PLANNED -> R.string.tx_planned
            TreatmentStatus.IN_PROGRESS -> R.string.tx_in_progress
            TreatmentStatus.DONE -> R.string.tx_done
            TreatmentStatus.CANCELLED -> R.string.tx_cancelled
        }
    )

    fun status(s: TreatmentStatus, ar: Boolean): String = when (s) {
        TreatmentStatus.PLANNED -> if (ar) "مخطط" else "Planned"
        TreatmentStatus.IN_PROGRESS -> if (ar) "جاري" else "In progress"
        TreatmentStatus.DONE -> if (ar) "تم" else "Done"
        TreatmentStatus.CANCELLED -> if (ar) "ملغي" else "Cancelled"
    }
}
