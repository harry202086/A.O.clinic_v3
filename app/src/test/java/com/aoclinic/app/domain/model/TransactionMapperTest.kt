package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionMapperTest {

    private val testUid = "user_123"

    @Test
    fun testPaymentMapHasNoOptionalKeysAndNoNullValues() {
        val payment = TransactionMath.payment(
            patientId = "p1",
            amount = 500L,
            method = PaymentMethod.CASH,
            byUid = testUid
        )
        val map = TransactionMapper.toMap(payment)

        assertFalse(map.containsKey("procedureId"))
        assertFalse(map.containsKey("reverses"))
        assertFalse(map.containsKey("reason"))
        assertFalse(map.containsKey("planItemId"))
        assertFalse(map.containsKey("visitId"))
        assertFalse(map.containsKey("listAmount"))
        assertFalse(map.containsKey("discountAmount"))
        assertFalse(map.containsKey("discountReason"))
        assertFalse(map.containsKey("category"))
        assertFalse(map.containsKey("note"))

        for ((_, v) in map) {
            assertNotNull(v)
        }
    }

    @Test
    fun testEveryValueOfEveryKindIsLongStringOrAbsent() {
        val payment = TransactionMath.payment("p1", 100L, PaymentMethod.CASH, byUid = testUid)
        val charge = TransactionMath.charge("p1", "proc1", listAmount = 200L, byUid = testUid)
        val expense = TransactionMath.expense(300L, PaymentMethod.CASH, category = "Rent", byUid = testUid)
        val adjustment = TransactionMath.adjustment("p1", 50L, "Correction", byUid = testUid)
        val reversal = TransactionMath.reversal(payment, "Error", byUid = testUid)

        val txs = listOf(payment, charge, expense, adjustment, reversal)
        for (tx in txs) {
            val map = TransactionMapper.toMap(tx)
            for ((key, value) in map) {
                assertTrue(
                    "Field $key value $value of type ${value::class.java} should be Long or String or Int",
                    value is Long || value is String || value is Int
                )
            }
        }
    }

    @Test
    fun testRoundTripForAllKinds() {
        val payment = TransactionMath.payment("p1", 250L, PaymentMethod.INSTAPAY, note = "Note", byUid = testUid)
        val charge = TransactionMath.charge("p1", "proc2", listAmount = 1000L, discountAmount = 100L, discountReason = "Promo", byUid = testUid)
        val expense = TransactionMath.expense(400L, PaymentMethod.VODAFONE_CASH, category = "Utilities", note = "Bill", byUid = testUid)
        val adjustment = TransactionMath.adjustment("p1", -75L, "Adjustment reason", byUid = testUid)
        val reversal = TransactionMath.reversal(charge, "Reversal reason", byUid = testUid)

        val txs = listOf(payment, charge, expense, adjustment, reversal)
        for (tx in txs) {
            val map = TransactionMapper.toMap(tx)
            val mappedBack = TransactionMapper.fromMap(tx.id, map)
            assertNotNull(mappedBack)
            assertEquals(tx, mappedBack)
        }
    }

    @Test
    fun testMapKeysAreAlwaysSubsetOf21Keys() {
        val allowedKeys = setOf(
            "id", "kind", "amount", "balanceEffect", "cashEffect", "patientId",
            "method", "procedureId", "planItemId", "visitId", "listAmount",
            "discountAmount", "discountReason", "category", "note", "reason",
            "reverses", "dayKey", "createdAtMs", "createdBy", "schemaVersion"
        )

        val payment = TransactionMath.payment("p1", 100L, PaymentMethod.CASH, byUid = testUid)
        val charge = TransactionMath.charge("p1", "proc3", listAmount = 500L, byUid = testUid)
        val txs = listOf(payment, charge)

        for (tx in txs) {
            val map = TransactionMapper.toMap(tx)
            assertTrue(allowedKeys.containsAll(map.keys))
        }
    }

    @Test
    fun testFromMapAcceptsDoubleForAmountAndGivesLong() {
        val map = mapOf<String, Any?>(
            "id" to "pay_double",
            "kind" to "PAYMENT",
            "amount" to 100.0,
            "balanceEffect" to -100.0,
            "cashEffect" to 100.0,
            "dayKey" to "2023-06-15",
            "createdAtMs" to System.currentTimeMillis(),
            "createdBy" to testUid,
            "schemaVersion" to 2
        )

        val tx = TransactionMapper.fromMap("pay_double", map)
        assertNotNull(tx)
        assertEquals(100L, tx!!.amount)
        assertEquals(-100L, tx.balanceEffect)
        assertEquals(100L, tx.cashEffect)
    }

    @Test
    fun testUnknownKindGivesNull() {
        val map = mapOf<String, Any?>(
            "id" to "unk_1",
            "kind" to "INVALID_KIND",
            "amount" to 100L,
            "balanceEffect" to 100L,
            "cashEffect" to 0L,
            "dayKey" to "2023-06-15",
            "createdAtMs" to System.currentTimeMillis(),
            "createdBy" to testUid,
            "schemaVersion" to 2
        )

        val tx = TransactionMapper.fromMap("unk_1", map)
        assertNull(tx)
    }
}
