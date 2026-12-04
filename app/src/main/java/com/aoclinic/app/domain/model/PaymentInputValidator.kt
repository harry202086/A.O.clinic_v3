package com.aoclinic.app.domain.model

object PaymentInputValidator {
    fun parseAmount(text: String?): Long? {
        if (text.isNullOrBlank()) return null
        val ascii = text.trim().map { c -> if (c in '\u0660'..'\u0669') ('0' + (c - '\u0660')) else c }.joinToString("")
        if (!ascii.matches(Regex("[0-9]{1,8}"))) return null
        val v = ascii.toLong()
        return if (v in 1L..10_000_000L) v else null
    }

    fun validate(amountText: String?, method: PaymentMethod?): Boolean {
        if (amountText.isNullOrBlank()) return false
        if (parseAmount(amountText) == null) return false
        if (method == null || method !in listOf(PaymentMethod.CASH, PaymentMethod.VODAFONE_CASH, PaymentMethod.INSTAPAY)) return false
        return true
    }

    fun validate(amountText: String?, methodStr: String?): Boolean {
        val method = try {
            PaymentMethod.valueOf(methodStr ?: "")
        } catch (_: Exception) {
            null
        }
        return validate(amountText, method)
    }
}
