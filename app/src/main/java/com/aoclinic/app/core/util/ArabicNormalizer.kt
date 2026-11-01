package com.aoclinic.app.core.util

object ArabicNormalizer {

    /**
     * Unifies Arabic characters for resilient search and matching:
     * - أ / إ / آ / ٱ -> ا
     * - ة -> ه
     * - ى -> ي
     * - Removes Arabic diacritics (tashkeel)
     * - Removes tatweel (ـ)
     * - Trims and normalizes multiple spaces
     */
    fun normalize(text: String): String {
        if (text.isEmpty()) return ""
        val withoutDiacritics = text.replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
        return withoutDiacritics
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace("ـ", "")
            .trim()
            .replace(Regex("\\s+"), " ")
            .lowercase()
    }

    /**
     * Normalizes phone numbers:
     * - Converts Eastern Arabic numerals (٠-٩) to Western (0-9)
     * - Removes spaces, dashes, parentheses
     * - Strips +20 or leading 0020 for Egyptian numbers to keep standard format
     */
    fun normalizePhone(phone: String): String {
        if (phone.isEmpty()) return ""
        val digits = phone.map { ch ->
            when (ch) {
                '٠' -> '0'
                '١' -> '1'
                '٢' -> '2'
                '٣' -> '3'
                '٤' -> '4'
                '٥' -> '5'
                '٦' -> '6'
                '٧' -> '7'
                '٨' -> '8'
                '٩' -> '9'
                else -> ch
            }
        }.joinToString("")

        val cleaned = digits.replace(Regex("[^0-9+]"), "")
        return when {
            cleaned.startsWith("+20") -> "0" + cleaned.removePrefix("+20")
            cleaned.startsWith("0020") -> "0" + cleaned.removePrefix("0020")
            else -> cleaned
        }
    }
}
