package com.aoclinic.app.domain.model

object TreatmentInput {

    fun parsePrice(text: String): Long? {
        val digits = text.trim().map {
            when (it) {
                in '٠'..'٩' -> '0' + (it - '٠')
                in '۰'..'۹' -> '0' + (it - '۰')
                else -> it
            }
        }.filter { it != ',' && it != '٬' && it != ' ' }.joinToString("")
        return digits.takeIf { it.isNotEmpty() && it.length <= 9 && it.all { c -> c in '0'..'9' } }?.toLong()
    }

    fun cleanReason(text: String): String? = text.trim().replace(Regex("\\s+"), " ").ifEmpty { null }
}
