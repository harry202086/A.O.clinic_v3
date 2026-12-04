package com.aoclinic.app.domain.model

enum class TxKind {
    CHARGE,
    PAYMENT,
    EXPENSE,
    ADJUSTMENT,
    REVERSAL
}

data class MoneyTx(
    val id: String,
    val kind: TxKind,
    val amount: Long,
    val balanceEffect: Long,
    val cashEffect: Long,
    val patientId: String?,
    val method: PaymentMethod? = null,
    val procedureId: String? = null,
    val planItemId: String? = null,
    val visitId: String? = null,
    val listAmount: Long? = null,
    val discountAmount: Long? = null,
    val discountReason: String? = null,
    val category: String? = null,
    val note: String? = null,
    val reason: String? = null,
    val reverses: String? = null,
    val dayKey: String,
    val createdAtMs: Long,
    val createdBy: String,
    val schemaVersion: Int = 2,
    val treatmentId: String? = null,
    val adjustmentAmount: Long? = null
)
