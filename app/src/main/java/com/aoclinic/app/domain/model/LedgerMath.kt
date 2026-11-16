package com.aoclinic.app.domain.model

object LedgerMath {
    fun balance(entries: List<LedgerEntry>): Double {
        var total = 0.0
        for (entry in entries) {
            when (entry.type) {
                LedgerType.CHARGE -> total += entry.amount
                LedgerType.PAYMENT -> {
                    total -= entry.amount
                }
                LedgerType.REVERSAL -> {
                    // Reversals reduce the charge total already accounted for or act as negative entries
                    total -= entry.amount
                }
                LedgerType.ADJUSTMENT -> {
                    // Ignored in this task
                }
            }
        }
        return total
    }

    fun effectiveCharges(entries: List<LedgerEntry>): List<LedgerEntry> {
        val reversedChargeIds = entries.filter { it.type == LedgerType.REVERSAL && !it.reverses.isNullOrBlank() }
            .mapNotNull { it.reverses }
            .toSet()

        return entries.filter { it.type == LedgerType.CHARGE && it.id !in reversedChargeIds }
    }
}
