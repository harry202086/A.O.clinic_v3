package com.aoclinic.app.domain.model

import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class AttendanceSummaryTest {
    private fun ms(s: String) = Instant.parse(s).toEpochMilli()
    private fun t(id: String, st: Long?, done: Long?) = Treatment(id, "p", "veneer", scope = FindingScope.TOOTH,
        status = TreatmentStatus.DONE, startedAt = st, doneAt = done, doctorId = "u", createdBy = "u")
    private fun pay(id: String, at: String, amt: Double) = LedgerEntry(id = id, type = LedgerType.PAYMENT, amount = amt, createdAt = ms(at))

    @Test
    fun groupsTreatmentsAndPaymentsByDayNewestFirst() {
        val a = t("a", ms("2026-01-10T10:00:00Z"), ms("2026-01-12T10:00:00Z"))
        val b = t("b", ms("2026-01-10T11:00:00Z"), null)
        val days = AttendanceSummary.build(listOf(a, b), listOf(pay("p1", "2026-01-10T12:00:00Z", 500.0),
            pay("p2", "2026-01-10T13:00:00Z", 250.0)), ZoneOffset.UTC)
        assertEquals(listOf("2026-01-12", "2026-01-10"), days.map { it.date.toString() })
        assertEquals(listOf("a", "b"), days[1].treatments.map { it.id })
        assertEquals(750.0, days[1].paid, 0.0)
        assertEquals(0.0, days[0].paid, 0.0)
    }

    @Test
    fun reversalOfPaymentReducesThatDayAndPaymentOnlyDayCounts() {
        val rev = LedgerEntry(id = "r", type = LedgerType.REVERSAL, amount = 100.0, reverses = "p1", createdAt = ms("2026-02-02T09:00:00Z"))
        val days = AttendanceSummary.build(emptyList(), listOf(pay("p1", "2026-02-01T09:00:00Z", 400.0), rev), ZoneOffset.UTC)
        assertEquals(2, days.size)
        assertEquals(-100.0, days[0].paid, 0.0)
        assertEquals(400.0, days[1].paid, 0.0)
    }
}
