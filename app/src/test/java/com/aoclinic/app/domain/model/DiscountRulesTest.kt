package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DiscountRulesTest {
    @Test
    fun ownerGetsFullAmount() {
        val listAmount = 150.0
        val discount = DiscountRules.maxDiscount(ClinicRole.OWNER, listAmount)
        assertEquals(150.0, discount, 0.001)
    }

    @Test
    fun assistantGetsZero() {
        val listAmount = 150.0
        val discount = DiscountRules.maxDiscount(ClinicRole.ASSISTANT, listAmount)
        assertEquals(0.0, discount, 0.001)
    }
}
