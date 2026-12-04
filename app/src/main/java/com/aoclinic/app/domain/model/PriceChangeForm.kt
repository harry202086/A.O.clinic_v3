package com.aoclinic.app.domain.model

sealed class PriceChangeResult {
    data class Valid(val newFinal: Long, val reason: String) : PriceChangeResult()
    data class Invalid(val check: OverrideCheck?) : PriceChangeResult()
}

object PriceChangeForm {
    fun validate(listAmount: Long?, priceText: String, reasonText: String): PriceChangeResult {
        val price = TreatmentInput.parsePrice(priceText) ?: return PriceChangeResult.Invalid(null)
        val reason = TreatmentInput.cleanReason(reasonText) ?: ""
        val check = TreatmentRules.checkOverride(listAmount, price, reason)
        return if (check == OverrideCheck.OK) PriceChangeResult.Valid(price, reason)
        else PriceChangeResult.Invalid(check)
    }
}
