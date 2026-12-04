package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TxLedgerAdapterTest {

    private val testUid = "user_123"

    @Test
    fun testPaymentMapsCorrectly() {
        val payment = TransactionMath.payment(
            patientId = "p1",
            amount = 400L,
            method = PaymentMethod.CASH,
            byUid = testUid
        )
        val entry = payment.toLedgerEntry()
        assertNotNull(entry)
        assertEquals(payment.id, entry!!.id)
        assertEquals(LedgerType.PAYMENT, entry.type)
        assertEquals(400.0, entry.amount, 0.0001)
        assertEquals(PaymentMethod.CASH, entry.method)
    }

    @Test
    fun testExpenseReturnsNull() {
        val expense = TransactionMath.expense(
            amount = 200L,
            method = PaymentMethod.CASH,
            byUid = testUid
        )
        assertNull(expense.toLedgerEntry())
    }

    @Test
    fun testChargeKeepsListDiscountAndProcedureId() {
        val charge = TransactionMath.charge(
            patientId = "p1",
            procedureId = "proc123",
            listAmount = 500L,
            discountAmount = 100L,
            byUid = testUid
        )
        val entry = charge.toLedgerEntry()
        assertNotNull(entry)
        assertEquals(LedgerType.CHARGE, entry!!.type)
        assertEquals(400.0, entry.amount, 0.0001)
        assertEquals(500.0, entry.listAmount!!, 0.0001)
        assertEquals(100.0, entry.discountAmount!!, 0.0001)
        assertEquals("proc123", entry.procedureId)
    }

    @Test
    fun testReversalKeepsReversesId() {
        val charge = TransactionMath.charge(
            patientId = "p1",
            procedureId = "proc456",
            listAmount = 300L,
            byUid = testUid
        )
        val reversal = TransactionMath.reversal(charge, "Error", testUid)
        val entry = reversal.toLedgerEntry()
        assertNotNull(entry)
        assertEquals(LedgerType.REVERSAL, entry!!.type)
        assertEquals(charge.id, entry.reverses)
    }
}
