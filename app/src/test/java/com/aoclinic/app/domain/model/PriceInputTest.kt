package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PriceInputTest {
    @Test
    fun decimalPartIsDropped() {
        assertEquals("12", PriceInput.sanitizeWhole("12.5"))
        assertEquals("1000", PriceInput.sanitizeWhole("1,000.50"))
    }

    @Test
    fun commasAreRemoved() {
        assertEquals("1000", PriceInput.sanitizeWhole("1,000"))
    }

    @Test
    fun arabicDigitsAreConverted() {
        assertEquals("750", PriceInput.sanitizeWhole("\u0667\u0665\u0660"))
    }

    @Test
    fun longInputIsCutAtSevenDigits() {
        assertEquals("1234567", PriceInput.sanitizeWhole("12345678"))
    }

    @Test
    fun lettersAreRemoved() {
        assertEquals("", PriceInput.sanitizeWhole("abc"))
        assertEquals("45", PriceInput.sanitizeWhole("4a5"))
    }
}
