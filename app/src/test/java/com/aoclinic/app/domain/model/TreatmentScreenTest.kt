package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TreatmentScreenTest {

    private fun t(id: String, f: String, s: TreatmentStatus, amt: Long, at: Long = 1L) =
        Treatment(id, "p", f, scope = FindingScope.TOOTH, status = s, listAmount = amt,
            finalAmount = amt, doctorId = "u", createdBy = "u", createdAt = at)

    private val list = listOf(
        t("b", "endo_rct", TreatmentStatus.PLANNED, 500, 2),
        t("a", "exam", TreatmentStatus.PLANNED, 100, 1),
        t("c", "exam", TreatmentStatus.DONE, 50),
        t("d", "exam", TreatmentStatus.CANCELLED, 70)
    )

    @Test
    fun ownerSeesGroupsAndTotals() {
        val s = TreatmentScreen.build(list, ClinicRole.OWNER)
        assertEquals(listOf("a", "b"), s.planned.map { it.treatment.id })
        assertEquals(600L, s.plannedTotal)
        assertEquals(50L, s.doneTotal)
        assertEquals(1, s.cancelled.size)
        assertEquals(ClinicalSection.CANALS, s.planned[1].section)
        assertTrue(s.planned[0].canStart && s.planned[0].canOverride)
    }

    @Test
    fun assistantSeesNoPrices() {
        val s = TreatmentScreen.build(list, ClinicRole.ASSISTANT)
        assertNull(s.plannedTotal)
        assertNull(s.planned[0].amount)
        assertFalse(s.planned[0].canStart || s.planned[0].canFinish || s.planned[0].canCancel || s.planned[0].canOverride)
    }
}
