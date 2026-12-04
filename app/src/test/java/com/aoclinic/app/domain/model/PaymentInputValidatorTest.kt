package com.aoclinic.app.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentInputValidatorTest {

    @Test
    fun validCashAmountPasses() {
        assertTrue(PaymentInputValidator.validate("100.0", PaymentMethod.CASH))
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
}
