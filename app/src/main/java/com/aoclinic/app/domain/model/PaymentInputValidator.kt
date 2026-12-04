package com.aoclinic.app.domain.model

object PaymentInputValidator {
    fun validate(amountText: String?, method: PaymentMethod?): Boolean {
        if (amountText.isNullOrBlank()) return false
        val amount = amountText.trim().toDoubleOrNull() ?: return false
        if (amount <= 0.0 || amount > 10_000_000.0) return false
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
