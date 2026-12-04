package com.aoclinic.app.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class AttendanceDay(val date: LocalDate, val treatments: List<Treatment>, val paid: Double)

object AttendanceSummary {
    fun build(treatments: List<Treatment>, ledger: List<LedgerEntry>, zone: ZoneId = ZoneId.systemDefault()): List<AttendanceDay> {
        fun day(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
        val work = mutableMapOf<LocalDate, MutableMap<String, Treatment>>()
        for (t in treatments) {
            listOfNotNull(t.startedAt, t.doneAt).forEach { ms -> work.getOrPut(day(ms)) { linkedMapOf() }[t.id] = t }
        }
        val paid = mutableMapOf<LocalDate, Double>()
        val paymentIds = ledger.filter { it.type == LedgerType.PAYMENT }.map { it.id }.toSet()
        for (e in ledger) {
            val d = day(e.createdAt)
            if (e.type == LedgerType.PAYMENT) paid[d] = (paid[d] ?: 0.0) + e.amount
            else if (e.type == LedgerType.REVERSAL && paymentIds.contains(e.reverses ?: "")) paid[d] = (paid[d] ?: 0.0) - Math.abs(e.amount)
        }
        return (work.keys + paid.keys).sortedDescending().map { AttendanceDay(it, work[it]?.values?.toList() ?: emptyList(), paid[it] ?: 0.0) }
    }
}
