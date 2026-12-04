package com.aoclinic.app.domain.model

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

sealed interface PostResult {
    data class Posted(val tx: MoneyTx) : PostResult
    data class Duplicate(val existingId: String) : PostResult
}

object TransactionMath {

    fun paymentId(n: Any): String = "pay_$n"
    fun chargeId(procedureId: Any): String = "chg_$procedureId"
    fun expenseId(n: Any): String = "exp_$n"
    fun adjustmentId(n: Any): String = "adj_$n"
    fun reversalId(orig: Any): String = "rev_$orig"

    fun dayKey(epochMs: Long, zone: ZoneId = ZoneId.of("Africa/Cairo")): String {
        return Instant.ofEpochMilli(epochMs).atZone(zone).format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    fun charge(
        patientId: String?,
        procedureId: String,
        planItemId: String? = null,
        visitId: String? = null,
        listAmount: Long,
        discountAmount: Long = 0L,
        discountReason: String? = null,
        note: String? = null,
        byUid: String,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.of("Africa/Cairo")
    ): MoneyTx {
        if (listAmount < 1L || listAmount > 10_000_000L) {
            throw IllegalArgumentException("Invalid list amount: $listAmount")
        }
        if (discountAmount < 0L || discountAmount >= listAmount) {
            throw IllegalArgumentException("Invalid discount amount: $discountAmount for list $listAmount")
        }
        val trimmedNote = note?.trim()
        if (trimmedNote != null && trimmedNote.length > 200) {
            throw IllegalArgumentException("Note too long: ${trimmedNote.length}")
        }
        val netAmount = listAmount - discountAmount

        return MoneyTx(
            id = chargeId(procedureId),
            kind = TxKind.CHARGE,
            amount = netAmount,
            balanceEffect = netAmount,
            cashEffect = 0L,
            patientId = patientId,
            method = null,
            procedureId = procedureId,
            planItemId = planItemId,
            visitId = visitId,
            listAmount = listAmount,
            discountAmount = discountAmount,
            discountReason = discountReason?.trim(),
            category = null,
            note = trimmedNote,
            reason = null,
            reverses = null,
            dayKey = dayKey(nowMs, zone),
            createdAtMs = nowMs,
            createdBy = byUid,
            schemaVersion = 2
        )
    }

    fun payment(
        patientId: String?,
        amount: Long,
        method: PaymentMethod?,
        note: String? = null,
        byUid: String,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.of("Africa/Cairo"),
        id: String = paymentId(nowMs)
    ): MoneyTx {
        if (amount < 1L || amount > 10_000_000L) {
            throw IllegalArgumentException("Invalid amount: $amount")
        }
        if (method == null) {
            throw IllegalArgumentException("Payment method required")
        }
        val trimmedNote = note?.trim()
        if (trimmedNote != null && trimmedNote.length > 200) {
            throw IllegalArgumentException("Note too long: ${trimmedNote.length}")
        }

        return MoneyTx(
            id = id,
            kind = TxKind.PAYMENT,
            amount = amount,
            balanceEffect = -amount,
            cashEffect = amount,
            patientId = patientId,
            method = method,
            procedureId = null,
            planItemId = null,
            visitId = null,
            listAmount = null,
            discountAmount = null,
            discountReason = null,
            category = null,
            note = trimmedNote,
            reason = null,
            reverses = null,
            dayKey = dayKey(nowMs, zone),
            createdAtMs = nowMs,
            createdBy = byUid,
            schemaVersion = 2
        )
    }

    fun expense(
        amount: Long,
        method: PaymentMethod?,
        category: String? = null,
        note: String? = null,
        byUid: String,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.of("Africa/Cairo"),
        id: String = expenseId(nowMs)
    ): MoneyTx {
        if (amount < 1L || amount > 10_000_000L) {
            throw IllegalArgumentException("Invalid amount: $amount")
        }
        if (method == null) {
            throw IllegalArgumentException("Expense method required")
        }
        val trimmedNote = note?.trim()
        if (trimmedNote != null && trimmedNote.length > 200) {
            throw IllegalArgumentException("Note too long: ${trimmedNote.length}")
        }

        return MoneyTx(
            id = id,
            kind = TxKind.EXPENSE,
            amount = amount,
            balanceEffect = 0L,
            cashEffect = -amount,
            patientId = null,
            method = method,
            procedureId = null,
            planItemId = null,
            visitId = null,
            listAmount = null,
            discountAmount = null,
            discountReason = null,
            category = category?.trim(),
            note = trimmedNote,
            reason = null,
            reverses = null,
            dayKey = dayKey(nowMs, zone),
            createdAtMs = nowMs,
            createdBy = byUid,
            schemaVersion = 2
        )
    }

    fun adjustment(
        patientId: String?,
        signedValue: Long,
        reason: String,
        byUid: String,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.of("Africa/Cairo"),
        id: String = adjustmentId(nowMs)
    ): MoneyTx {
        if (signedValue == 0L) {
            throw IllegalArgumentException("Adjustment signed value cannot be zero")
        }
        val absAmount = abs(signedValue)
        if (absAmount > 10_000_000L) {
            throw IllegalArgumentException("Adjustment amount too large: $absAmount")
        }
        val trimmedReason = reason.trim()
        if (trimmedReason.isBlank()) {
            throw IllegalArgumentException("Adjustment reason cannot be blank")
        }

        return MoneyTx(
            id = id,
            kind = TxKind.ADJUSTMENT,
            amount = absAmount,
            balanceEffect = signedValue,
            cashEffect = 0L,
            patientId = patientId,
            method = null,
            procedureId = null,
            planItemId = null,
            visitId = null,
            listAmount = null,
            discountAmount = null,
            discountReason = null,
            category = null,
            note = null,
            reason = trimmedReason,
            reverses = null,
            dayKey = dayKey(nowMs, zone),
            createdAtMs = nowMs,
            createdBy = byUid,
            schemaVersion = 2
        )
    }

    fun reversal(
        original: MoneyTx,
        reason: String,
        byUid: String,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.of("Africa/Cairo"),
        id: String = reversalId(original.id)
    ): MoneyTx {
        if (original.kind == TxKind.REVERSAL) {
            throw IllegalArgumentException("Cannot reverse a REVERSAL")
        }
        val trimmedReason = reason.trim()
        if (trimmedReason.isBlank()) {
            throw IllegalArgumentException("Reversal reason cannot be blank")
        }

        return MoneyTx(
            id = id,
            kind = TxKind.REVERSAL,
            amount = original.amount,
            balanceEffect = -original.balanceEffect,
            cashEffect = -original.cashEffect,
            patientId = original.patientId,
            method = original.method,
            procedureId = original.procedureId,
            planItemId = original.planItemId,
            visitId = original.visitId,
            listAmount = original.listAmount,
            discountAmount = original.discountAmount,
            discountReason = original.discountReason,
            category = original.category,
            note = null,
            reason = trimmedReason,
            reverses = original.id,
            dayKey = dayKey(nowMs, zone),
            createdAtMs = nowMs,
            createdBy = byUid,
            schemaVersion = 2
        )
    }

    fun balance(list: List<MoneyTx>): Long {
        return list.sumOf { it.balanceEffect }
    }

    fun cash(list: List<MoneyTx>): Long {
        return list.sumOf { it.cashEffect }
    }

    fun canReverse(original: MoneyTx, all: List<MoneyTx>): Boolean {
        if (original.kind == TxKind.REVERSAL) return false
        val alreadyReversed = all.any { it.reverses == original.id }
        return !alreadyReversed
    }

    fun post(existing: List<MoneyTx>, tx: MoneyTx): PostResult {
        val existingMatch = existing.find { it.id == tx.id }
        if (existingMatch != null) {
            return PostResult.Duplicate(existingMatch.id)
        }
        return PostResult.Posted(tx)
    }

    fun splitDiscount(prices: List<Long>, discount: Long): List<Long>? {
        if (prices.isEmpty()) {
            return if (discount == 0L) emptyList() else null
        }
        if (discount < 0L) return null
        for (p in prices) {
            if (p < 1L) return null
        }
        val totalPrice = prices.sum()
        if (discount >= totalPrice) {
            return null
        }

        val baseShares = LongArray(prices.size)
        val remainders = Array(prices.size) { i -> Pair(i, (prices[i] * discount) % totalPrice) }

        for (i in prices.indices) {
            baseShares[i] = (prices[i] * discount) / totalPrice
        }

        val currentSum = baseShares.sum()
        val remainderUnits = discount - currentSum

        val sortedRemainders = remainders.sortedWith(compareByDescending<Pair<Int, Long>> { it.second }.thenBy { it.first })

        val finalShares = baseShares.clone()
        for (k in 0 until remainderUnits.toInt()) {
            val idx = sortedRemainders[k].first
            finalShares[idx] += 1L
        }

        val resultList = finalShares.toList()
        for (i in resultList.indices) {
            if (resultList[i] >= prices[i]) {
                return null
            }
        }
        return resultList
    }
}
