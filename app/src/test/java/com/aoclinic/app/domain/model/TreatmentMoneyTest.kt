package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TreatmentMoneyTest {

    private val u = "user_123"
    private val now = 1_700_000_000_000L

    @Test
    fun charge() {
        val tx = TreatmentMoney.charge("p1", "t1", 1000L, 1200L, u, now)
        assertEquals("chg_t1", tx.id)
        assertEquals(1200L, tx.amount)
        assertEquals(1200L, tx.balanceEffect)
        assertEquals(1000L, tx.listAmount)
        assertEquals(200L, tx.adjustmentAmount)
        assertNull(tx.procedureId)
        val map = TransactionMapper.toMap(tx)
        assertFalse(map.containsKey("discountAmount"))
        assertFalse(map.containsKey("method"))
        assertEquals(1200L, map["amount"])
    }

    @Test
    fun adjustment() {
        val tx = TreatmentMoney.adjustment("p1", "t2", -300L, "Shorter visit", u, now)
        assertTrue(tx.id.startsWith("adj_"))
        assertEquals(300L, tx.amount)
        assertEquals(-300L, tx.balanceEffect)
        assertEquals("t2", tx.treatmentId)
        val map = TransactionMapper.toMap(tx)
        assertFalse(map.containsKey("listAmount"))
        assertFalse(map.containsKey("adjustmentAmount"))
    }

    @Test
    fun reversal() {
        val tx = TreatmentMoney.reversal("p1", "t3", 1200L, "Patient left", u, now)
        assertEquals("rev_chg_t3", tx.id)
        assertEquals("chg_t3", tx.reverses)
        assertEquals(1200L, tx.amount)
        assertEquals(-1200L, tx.balanceEffect)
        val map = TransactionMapper.toMap(tx)
        assertFalse(map.containsKey("listAmount"))
        assertFalse(map.containsKey("method"))
    }

    @Test
    fun roundTripKeepsTreatmentFields() {
        val tx = TreatmentMoney.charge("p1", "t4", 1000L, 1250L, u, now)
        val back = TransactionMapper.fromMap(tx.id, TransactionMapper.toMap(tx))
        assertEquals(tx, back)
        assertEquals("t4", back?.treatmentId)
        assertEquals(250L, back?.adjustmentAmount)
    }

    @Test
    fun rejectsBadInput() {
        assertRejected { TreatmentMoney.charge("p1", "t5", 0L, 100L, u, now) }
        assertRejected { TreatmentMoney.charge("p1", "t6", 100L, 0L, u, now) }
        assertRejected { TreatmentMoney.adjustment("p1", "t7", 0L, "x", u, now) }
        assertRejected { TreatmentMoney.adjustment("p1", "t8", 50L, "  ", u, now) }
        assertRejected { TreatmentMoney.reversal("p1", "t9", 0L, "x", u, now) }
    }

    private fun assertRejected(block: () -> Unit) {
        var threw = false
        try {
            block()
        } catch (e: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }
}
