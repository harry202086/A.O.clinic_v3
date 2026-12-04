package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TransactionMathTest {

    private val testUid = "user_123"

    @Test
    fun testDoubleSubmitSameIdGivesDuplicateAndBalanceUnchanged() {
        val tx = TransactionMath.charge(
            patientId = "p1",
            procedureId = "proc1",
            listAmount = 500L,
            byUid = testUid
        )
        val existing = listOf(tx)
        val result1 = TransactionMath.post(existing, tx)
        assertTrue(result1 is PostResult.Duplicate)
        assertEquals(tx.id, (result1 as PostResult.Duplicate).existingId)

        val balanceBefore = TransactionMath.balance(existing)
        val result2 = TransactionMath.post(existing, tx)
        assertTrue(result2 is PostResult.Duplicate)
        val balanceAfter = TransactionMath.balance(existing)
        assertEquals(balanceBefore, balanceAfter)
    }

    @Test
    fun testReversalIdIsRevPrefix() {
        val tx = TransactionMath.charge(
            patientId = "p1",
            procedureId = "proc2",
            listAmount = 300L,
            byUid = testUid
        )
        val rev = TransactionMath.reversal(tx, "Error", testUid)
        assertEquals("rev_${tx.id}", rev.id)
    }

    @Test
    fun testReverseACharge() {
        val charge = TransactionMath.charge(
            patientId = "p1",
            procedureId = "proc3",
            listAmount = 1000L,
            discountAmount = 100L,
            byUid = testUid
        )
        assertEquals(900L, charge.balanceEffect)
        assertEquals(0L, charge.cashEffect)

        val rev = TransactionMath.reversal(charge, "Correction", testUid)
        assertEquals(-900L, rev.balanceEffect)
        assertEquals(0L, rev.cashEffect)

        val list = listOf(charge, rev)
        assertEquals(0L, TransactionMath.balance(list))
    }

    @Test
    fun testReverseAPaymentBalanceGoesBackUp() {
        val payment = TransactionMath.payment(
            patientId = "p1",
            amount = 400L,
            method = PaymentMethod.CASH,
            byUid = testUid
        )
        assertEquals(-400L, payment.balanceEffect)
        assertEquals(400L, payment.cashEffect)

        val rev = TransactionMath.reversal(payment, "Wrong payment", testUid)
        assertEquals(400L, rev.balanceEffect)
        assertEquals(-400L, rev.cashEffect)

        val list = listOf(payment, rev)
        assertEquals(0L, TransactionMath.balance(list))
        assertEquals(0L, TransactionMath.cash(list))
    }

    @Test
    fun testReverseTwiceRefusedByCanReverse() {
        val payment = TransactionMath.payment(
            patientId = "p1",
            amount = 200L,
            method = PaymentMethod.INSTAPAY,
            byUid = testUid
        )
        val rev1 = TransactionMath.reversal(payment, "Rev1", testUid)
        val all = listOf(payment, rev1)

        assertTrue(TransactionMath.canReverse(payment, listOf(payment)))
        assertFalse(TransactionMath.canReverse(payment, all))
    }

    @Test(expected = IllegalArgumentException::class)
    fun testReverseAReversalThrows() {
        val payment = TransactionMath.payment(
            patientId = "p1",
            amount = 150L,
            method = PaymentMethod.CASH,
            byUid = testUid
        )
        val rev1 = TransactionMath.reversal(payment, "Rev1", testUid)
        TransactionMath.reversal(rev1, "Rev2", testUid)
    }

    @Test
    fun testPartialPayment() {
        val charge = TransactionMath.charge(
            patientId = "p1",
            procedureId = "proc4",
            listAmount = 1000L,
            byUid = testUid
        )
        val payment = TransactionMath.payment(
            patientId = "p1",
            amount = 300L,
            method = PaymentMethod.VODAFONE_CASH,
            byUid = testUid
        )
        val list = listOf(charge, payment)
        assertEquals(700L, TransactionMath.balance(list))
        assertEquals(300L, TransactionMath.cash(list))
    }

    @Test
    fun testOverpaymentGivesNegativeBalance() {
        val charge = TransactionMath.charge(
            patientId = "p1",
            procedureId = "proc5",
            listAmount = 500L,
            byUid = testUid
        )
        val payment = TransactionMath.payment(
            patientId = "p1",
            amount = 600L,
            method = PaymentMethod.CASH,
            byUid = testUid
        )
        val list = listOf(charge, payment)
        assertEquals(-100L, TransactionMath.balance(list))
        assertEquals(600L, TransactionMath.cash(list))
    }

    @Test
    fun testAdjustmentUpAndDown() {
        val adjUp = TransactionMath.adjustment("p1", 150L, "Goodwill credit adjustment", testUid)
        assertEquals(150L, adjUp.balanceEffect)
        assertEquals(0L, adjUp.cashEffect)
        assertEquals(150L, adjUp.amount)

        val adjDown = TransactionMath.adjustment("p1", -50L, "Correction adjustment", testUid)
        assertEquals(-50L, adjDown.balanceEffect)
        assertEquals(0L, adjDown.cashEffect)
        assertEquals(50L, adjDown.amount)
    }

    @Test
    fun testExpenseMovesCashNotBalance() {
        val expense = TransactionMath.expense(
            amount = 1200L,
            method = PaymentMethod.CASH,
            category = "Supplies",
            byUid = testUid
        )
        assertEquals(0L, expense.balanceEffect)
        assertEquals(-1200L, expense.cashEffect)
        assertNull(expense.patientId)
    }

    @Test
    fun testBalanceEqualsSumOfEntriesOverMixedList() {
        val c = TransactionMath.charge("p1", "p6", listAmount = 1000L, discountAmount = 100L, byUid = testUid) // +900
        val p = TransactionMath.payment("p1", 400L, PaymentMethod.CASH, byUid = testUid) // -400
        val a = TransactionMath.adjustment("p1", 50L, "Adj", byUid = testUid) // +50
        val e = TransactionMath.expense(200L, PaymentMethod.CASH, byUid = testUid) // 0 balance effect
        val list = listOf(c, p, a, e)
        assertEquals(550L, TransactionMath.balance(list))
    }

    @Test
    fun testCashEqualsSumOfEntriesOverMixedList() {
        val c = TransactionMath.charge("p1", "p7", listAmount = 1000L, byUid = testUid) // 0
        val p = TransactionMath.payment("p1", 400L, PaymentMethod.CASH, byUid = testUid) // +400
        val e = TransactionMath.expense(150L, PaymentMethod.CASH, byUid = testUid) // -150
        val list = listOf(c, p, e)
        assertEquals(250L, TransactionMath.cash(list))
    }

    @Test
    fun testWholePoundSplit() {
        val split100 = TransactionMath.splitDiscount(listOf(300L, 300L, 300L), 100L)
        assertNotNull(split100)
        assertEquals(100L, split100!!.sum())
        assertTrue(split100.all { it < 300L })

        val split1 = TransactionMath.splitDiscount(listOf(10L, 10L, 10L), 1L)
        assertNotNull(split1)
        assertEquals(1L, split1!!.sum())
    }

    @Test(expected = IllegalArgumentException::class)
    fun testInvalidInputsThrow() {
        TransactionMath.charge("p1", "p8", listAmount = 0L, byUid = testUid)
    }

    @Test
    fun testPaymentHasNullProcedureId() {
        val payment = TransactionMath.payment(
            patientId = "p1",
            amount = 100L,
            method = PaymentMethod.CASH,
            byUid = testUid
        )
        assertNull(payment.procedureId)
        assertNull(payment.planItemId)
        assertNull(payment.visitId)
    }

    @Test
    fun testDayKeyNearMidnightCairo() {
        val zone = ZoneId.of("Africa/Cairo")
        val zdtBefore = ZonedDateTime.of(2023, 6, 15, 23, 59, 0, 0, zone)
        val zdtAfter = ZonedDateTime.of(2023, 6, 16, 0, 1, 0, 0, zone)

        val keyBefore = TransactionMath.dayKey(zdtBefore.toInstant().toEpochMilli(), zone)
        val keyAfter = TransactionMath.dayKey(zdtAfter.toInstant().toEpochMilli(), zone)

        assertEquals("2023-06-15", keyBefore)
        assertEquals("2023-06-16", keyAfter)
    }
}
