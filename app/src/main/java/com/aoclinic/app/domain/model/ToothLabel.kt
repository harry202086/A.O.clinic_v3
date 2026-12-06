package com.aoclinic.app.domain.model

object ToothLabel {
    fun long(fdi: Int, isArabic: Boolean): String {
        val arch = ToothKnowledge.archOf(fdi)
        val quadrant = ToothKnowledge.quadrant(fdi)
        val isRight = quadrant == 1 || quadrant == 4
        val isUpper = arch == ToothArch.UPPER

        val archStrEn = if (isUpper) "Upper" else "Lower"
        val archStrAr = if (isUpper) "الفك العلوي" else "الفك السفلي"

        val sideStrEn = if (isRight) "Right" else "Left"
        val sideStrAr = if (isRight) "الأيمن" else "الأيسر"

        val slot = ToothKnowledge.slot(fdi)
        val isPrimary = fdi >= 50

        val nameEn = when {
            isPrimary -> when (slot) {
                1 -> "Central Incisor"
                2 -> "Lateral Incisor"
                3 -> "Canine"
                4 -> "1st Molar"
                5 -> "2nd Molar"
                else -> "Tooth"
            }
            else -> when (slot) {
                1 -> "Central Incisor"
                2 -> "Lateral Incisor"
                3 -> "Canine"
                4 -> "1st Premolar"
                5 -> "2nd Premolar"
                6 -> "1st Molar"
                7 -> "2nd Molar"
                8 -> "3rd Molar"
                else -> "Tooth"
            }
        }

        val nameAr = when {
            isPrimary -> when (slot) {
                1 -> "قاطع مركزي لبني"
                2 -> "قاطع جانبي لبني"
                3 -> "ناب لبني"
                4 -> "ضرس أول لبني"
                5 -> "ضرس ثانٍ لبني"
                else -> "سن"
            }
            else -> when (slot) {
                1 -> "قاطع مركزي"
                2 -> "قاطع جانبي"
                3 -> "ناب"
                4 -> "ضاحك أول"
                5 -> "ضاحك ثانٍ"
                6 -> "ضرس أول"
                7 -> "ضرس ثانٍ"
                8 -> "ضرس ثالث"
                else -> "سن"
            }
        }

        return if (isArabic) {
            "$archStrAr، $sideStrAr، $nameAr"
        } else {
            "$archStrEn $sideStrEn $nameEn"
        }
    }
}
