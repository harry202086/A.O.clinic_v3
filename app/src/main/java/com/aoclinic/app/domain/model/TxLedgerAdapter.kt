// Transitional display bridge for the old finance tab; removed in step C6.
package com.aoclinic.app.domain.model

fun MoneyTx.toLedgerEntry(): LedgerEntry? {
    if (kind == TxKind.EXPENSE) return null
    val ledgerType = try {
        LedgerType.valueOf(kind.name)
    } catch (_: Exception) {
        return null
    }

    return LedgerEntry(
        id = id,
        patientId = patientId ?: "",
        type = ledgerType,
        amount = amount.toDouble(),
        listAmount = listAmount?.toDouble(),
        discountAmount = discountAmount?.toDouble(),
        discountReason = discountReason,
        method = method,
        procedureId = procedureId,
        planItemId = planItemId,
        visitId = visitId,
        description = note,
        reason = reason,
        reverses = reverses,
        createdAt = createdAtMs,
        createdBy = createdBy,
        schemaVersion = schemaVersion
    )
}
