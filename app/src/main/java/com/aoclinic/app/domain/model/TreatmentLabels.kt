package com.aoclinic.app.domain.model

object TreatmentLabels {

    fun family(familyId: String, ar: Boolean): String =
        PriceCatalog.familyById(familyId)?.name?.forLocale(ar) ?: familyId

    fun specialty(t: Treatment, ar: Boolean): String {
        val g = SpecialtyCatalog.specialtyOf(t.familyId, t.selections) ?: return ""
        return PriceCatalog.groupById(g)?.name?.forLocale(ar) ?: g
    }

    fun selections(t: Treatment, ar: Boolean): String = t.selections.entries.joinToString(", ") { (k, v) ->
        val dim = PriceCatalog.dimensionById(k)
        val value = dim?.values?.firstOrNull { it.id == v }?.label?.forLocale(ar) ?: v
        (dim?.label?.forLocale(ar) ?: k) + ": " + value
    }

    fun status(s: TreatmentStatus, ar: Boolean): String = when (s) {
        TreatmentStatus.PLANNED -> if (ar) "مخطط" else "Planned"
        TreatmentStatus.IN_PROGRESS -> if (ar) "جاري" else "In progress"
        TreatmentStatus.DONE -> if (ar) "تم" else "Done"
        TreatmentStatus.CANCELLED -> if (ar) "ملغي" else "Cancelled"
    }
}
