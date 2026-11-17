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
        val separator = if (isArabic) "، " else ", "
        val chipPart = if (selectedLabels.isNotEmpty()) "• " + selectedLabels.joinToString(separator) else ""
        var trimmedText = freeText?.trim()?.take(300) ?: ""

        if (selectedLabels.isEmpty() && trimmedText.startsWith("•")) {
            trimmedText = "\n$trimmedText"
        }

        return when {
            chipPart.isNotBlank() && trimmedText.isNotBlank() -> "$chipPart\n$trimmedText"
            chipPart.isNotBlank() -> chipPart
            trimmedText.isNotBlank() -> trimmedText
            else -> ""
        }.take(300)
    }

    data class ParsedComplaint(
        val chipIds: Set<String>,
        val freeText: String
    )

    fun parseChiefComplaint(text: String?): ParsedComplaint {
        if (text.isNullOrBlank()) return ParsedComplaint(emptySet(), "")
        val lines = text.lines()
        val firstLine = lines.firstOrNull() ?: ""

        if (firstLine.startsWith("• ")) {
            val chipsText = firstLine.removePrefix("• ")
            val labels = chipsText.split(Regex("[,،]\\s*")).map { it.trim() }.filter { it.isNotBlank() }

            val matchedIds = mutableSetOf<String>()
            var allMatched = labels.isNotEmpty()

            for (label in labels) {
                val match = ITEMS.find {
                    it.labelEn.equals(label, ignoreCase = true) || it.labelAr.equals(label, ignoreCase = true)
                }
                if (match != null) {
                    matchedIds.add(match.id)
                } else {
                    allMatched = false
                    break
                }
            }

            if (allMatched) {
                val freeText = lines.drop(1).joinToString("\n").trim()
                return ParsedComplaint(matchedIds, freeText)
            }
        }

        val freeText = lines.joinToString("\n").trim()
        return ParsedComplaint(emptySet(), freeText)
    }
}
