package com.aoclinic.app.domain.model

data class ComplaintItem(
    val id: String,
    val stringResKey: String,
    val labelEn: String,
    val labelAr: String
) {
    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

object ComplaintCatalog {
    val ITEMS = listOf(
        ComplaintItem("severe_pain", "complaint_severe_pain", "Severe pain", "ألم شديد"),
        ComplaintItem("swelling", "complaint_swelling", "Swelling", "تورم"),
        ComplaintItem("broken_filling", "complaint_broken_filling", "Broken or lost filling", "كسر أو سقوط حشو"),
        ComplaintItem("sensitivity", "complaint_sensitivity", "Sensitivity", "حساسية"),
        ComplaintItem("bleeding_gums", "complaint_bleeding_gums", "Bleeding gums", "نزيف لثة"),
        ComplaintItem("routine_checkup", "complaint_routine_checkup", "Routine check-up", "كشف دوري"),
        ComplaintItem("followup", "complaint_followup", "Follow-up", "متابعة"),
        ComplaintItem("cosmetic", "complaint_cosmetic", "Cosmetic", "تجميل"),
        ComplaintItem("missing_tooth", "complaint_missing_tooth", "Missing tooth", "سن مفقود"),
        ComplaintItem("other", "complaint_other", "Other", "أخرى")
    )

    fun formatChiefComplaint(selectedChipIds: Set<String>, freeText: String?, isArabic: Boolean): String {
        val selectedLabels = ITEMS.filter { it.id in selectedChipIds }.map { it.label(isArabic) }
        val chipPart = if (selectedLabels.isNotEmpty()) selectedLabels.joinToString(" - ") else ""
        val trimmedText = freeText?.trim()?.take(300)
        return when {
            chipPart.isNotBlank() && !trimmedText.isNullOrBlank() -> "$chipPart - $trimmedText"
            chipPart.isNotBlank() -> chipPart
            !trimmedText.isNullOrBlank() -> trimmedText
            else -> ""
        }.take(300)
    }
}
