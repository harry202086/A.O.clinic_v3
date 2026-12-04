package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TreatmentInputTest {

    @Test
    fun prices() {
        assertEquals(1500L, TreatmentInput.parsePrice(" 1,500 "))
        assertEquals(250L, TreatmentInput.parsePrice("٢٥٠"))
        assertNull(TreatmentInput.parsePrice(""))
    }

    @Test
    fun reasons() {
        assertEquals("a b", TreatmentInput.cleanReason("  a   b "))
        assertNull(TreatmentInput.cleanReason("   "))
    }
}
