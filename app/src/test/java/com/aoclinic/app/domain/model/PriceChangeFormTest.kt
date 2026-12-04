package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PriceChangeFormTest {

    @Test
    fun validate() {
        assertEquals(PriceChangeResult.Valid(90L, "a b"), PriceChangeForm.validate(100L, "٩٠", " a  b "))
        assertEquals(PriceChangeResult.Invalid(null), PriceChangeForm.validate(100L, "x", "r"))
        assertEquals(PriceChangeResult.Invalid(OverrideCheck.REASON_REQUIRED), PriceChangeForm.validate(100L, "90", " "))
        assertEquals(PriceChangeResult.Invalid(OverrideCheck.TOO_LOW), PriceChangeForm.validate(100L, "0", "r"))
        assertEquals(PriceChangeResult.Invalid(OverrideCheck.TOO_HIGH), PriceChangeForm.validate(100L, "1001", "r"))
    }
}
