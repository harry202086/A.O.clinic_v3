package com.aoclinic.app.domain.model

enum class LedgerType {
    CHARGE,
    PAYMENT,
    REVERSAL,
    ADJUSTMENT
}

enum class PaymentMethod {
    CASH,
    VODAFONE_CASH,
    INSTAPAY
}

data class LedgerEntry(
    val id: String = "",
    val patientId: String = "",
    val type: LedgerType = LedgerType.CHARGE,
    val amount: Double = 0.0,
    val listAmount: Double? = null,
    val discountAmount: Double? = null,
    val discountReason: String? = null,
    val method: PaymentMethod? = null,
    val procedureId: String? = null,
    val planItemId: String? = null,
    val visitId: String? = null,
    val description: String? = null,
    val reason: String? = null,
    val reverses: String? = null,
    val createdAt: Long = 0L,
    val createdBy: String = "",
    val schemaVersion: Int = 1
)
