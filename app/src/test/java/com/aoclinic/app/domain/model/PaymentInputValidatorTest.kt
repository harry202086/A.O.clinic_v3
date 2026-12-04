package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentInputValidatorTest {

    @Test
    fun validCashAmountPasses() {
        assertTrue(PaymentInputValidator.validate("100", PaymentMethod.CASH))
    }

    @Test
    fun zeroRefused() {
        assertFalse(PaymentInputValidator.validate("0", PaymentMethod.CASH))
        assertFalse(PaymentInputValidator.validate("0.0", PaymentMethod.CASH))
    }

    @Test
    fun negativeRefused() {
        assertFalse(PaymentInputValidator.validate("-50", PaymentMethod.CASH))
    }

    @Test
    fun nonNumericRefused() {
        assertFalse(PaymentInputValidator.validate("abc", PaymentMethod.CASH))
        assertFalse(PaymentInputValidator.validate("", PaymentMethod.CASH))
    }

    @Test
    fun unknownMethodRefused() {
        assertFalse(PaymentInputValidator.validate("100", "UNKNOWN"))
    }

    @Test
    fun decimalsRefused() {
        assertFalse(PaymentInputValidator.validate("100.5", PaymentMethod.CASH))
        assertFalse(PaymentInputValidator.validate("100.0", PaymentMethod.CASH))
    }

    @Test
    fun commaRefused() {
        assertFalse(PaymentInputValidator.validate("1,000", PaymentMethod.CASH))
    }

    @Test
    fun spacesTrimmed() {
        assertTrue(PaymentInputValidator.validate(" 250 ", PaymentMethod.CASH))
        assertEquals(250L, PaymentInputValidator.parseAmount(" 250 "))
    }

    @Test
    fun arabicDigitsParsed() {
        assertEquals(100L, PaymentInputValidator.parseAmount("\u0661\u0660\u0660"))
        assertTrue(PaymentInputValidator.validate("\u0661\u0660\u0660", PaymentMethod.CASH))
    }

    @Test
    fun maxAmountRefused() {
        assertFalse(PaymentInputValidator.validate("10000001", PaymentMethod.CASH))
        assertFalse(PaymentInputValidator.validate("123456789", PaymentMethod.CASH))
    }

    @Test
    fun parseAmountZeroIsNull() {
        assertNull(PaymentInputValidator.parseAmount("0"))
    }
}
