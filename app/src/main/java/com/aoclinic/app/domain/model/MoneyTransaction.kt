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
    val method: PaymentMethod?,
    val procedureId: String?,
    val planItemId: String?,
    val visitId: String?,
    val listAmount: Long?,
    val discountAmount: Long?,
    val discountReason: String?,
    val category: String?,
    val note: String?,
    val reason: String?,
    val reverses: String?,
    val dayKey: String,
    val createdAtMs: Long,
    val createdBy: String,
    val schemaVersion: Int = 2
)
