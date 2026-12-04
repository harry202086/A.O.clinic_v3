package com.aoclinic.app.domain.model

import java.time.ZoneId

object TreatmentMoney {

    fun charge(
        patientId: String,
        treatmentId: String,
        listAmount: Long,
        finalAmount: Long,
        byUid: String,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.of("Africa/Cairo")
    ): MoneyTx {
        checkAmount(listAmount, "list")
        checkAmount(finalAmount, "final")
        return MoneyTx(
            id = "chg_$treatmentId",
            kind = TxKind.CHARGE,
            amount = finalAmount,
            balanceEffect = finalAmount,
            cashEffect = 0L,
            patientId = patientId,
            listAmount = listAmount,
            adjustmentAmount = finalAmount - listAmount,
            dayKey = TransactionMath.dayKey(nowMs, zone),
            createdAtMs = nowMs,
            createdBy = byUid,
            treatmentId = treatmentId
        )
    }

    fun adjustment(
        patientId: String,
        treatmentId: String,
        delta: Long,
        reason: String,
        byUid: String,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.of("Africa/Cairo"),
        id: String = "adj_$nowMs"
    ): MoneyTx {
        if (delta == 0L) throw IllegalArgumentException("Treatment adjustment delta cannot be zero")
        if (delta > 10_000_000L || delta < -10_000_000L) {
            throw IllegalArgumentException("Adjustment amount too large: $delta")
        }
        return MoneyTx(
            id = id,
            kind = TxKind.ADJUSTMENT,
            amount = if (delta < 0L) -delta else delta,
            balanceEffect = delta,
            cashEffect = 0L,
            patientId = patientId,
            reason = checkReason(reason, "Adjustment"),
            dayKey = TransactionMath.dayKey(nowMs, zone),
            createdAtMs = nowMs,
            createdBy = byUid,
            treatmentId = treatmentId
        )
    }

    fun reversal(
        patientId: String,
        treatmentId: String,
        finalAmount: Long,
        reason: String,
        byUid: String,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.of("Africa/Cairo")
    ): MoneyTx {
        checkAmount(finalAmount, "final")
        return MoneyTx(
            id = "rev_chg_$treatmentId",
            kind = TxKind.REVERSAL,
            amount = finalAmount,
            balanceEffect = -finalAmount,
            cashEffect = 0L,
            patientId = patientId,
            reason = checkReason(reason, "Reversal"),
            reverses = "chg_$treatmentId",
            dayKey = TransactionMath.dayKey(nowMs, zone),
            createdAtMs = nowMs,
            createdBy = byUid,
            treatmentId = treatmentId
        )
    }

    private fun checkAmount(value: Long, label: String) {
        if (value < 1L || value > 10_000_000L) {
            throw IllegalArgumentException("Invalid $label amount: $value")
        }
    }

    private fun checkReason(reason: String, label: String): String {
        val trimmed = reason.trim()
        if (trimmed.isBlank()) throw IllegalArgumentException("$label reason cannot be blank")
        if (trimmed.length > 300) throw IllegalArgumentException("Reason too long: ${trimmed.length}")
        return trimmed
    }
}
