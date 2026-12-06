package com.aoclinic.app.domain.model

import org.junit.Assert.*
import org.junit.Test

class TreatmentDefaultsTest {

    @Test
    fun testSuggestForSymptomaticIrreversiblePulpitis() {
        val suggestions = TreatmentDefaults.suggest("symptomatic_irreversible_pulpitis", null, emptyList(), 16, false)
        assertTrue(suggestions.isNotEmpty())
        assertEquals("endo_rct", suggestions[0].familyId)
    }

    @Test
    fun testSuggestForNormalReturnsEmpty() {
        val suggestions = TreatmentDefaults.suggest("normal", null, emptyList(), 11, false)
        assertTrue(suggestions.isEmpty())
    }
}
