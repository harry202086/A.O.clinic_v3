package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JointDraftTest {
    private fun family(id: String) = PriceCatalog.familyById(id)!!

    @Test
    fun dentureRepairIsOneJointTreatment() {
        val d = PlanBuilder.buildDrafts(family("denture_repair"), listOf(11, 12, 13), emptyMap(), emptyMap(), false)
        assertEquals(1, d.size)
        assertTrue(d[0].teeth.isEmpty())
        assertEquals(FindingScope.FULL_MOUTH, d[0].scope)
        assertEquals(1, d[0].unitsCount ?: 0)
    }

    @Test
    fun bridgeStaysOneGroupedTreatment() {
        val d = PlanBuilder.buildDrafts(family("bridge_unit"), listOf(11, 12, 13), emptyMap(), emptyMap(), false)
        assertEquals(1, d.size)
        assertEquals(listOf(11, 12, 13), d[0].teeth)
        assertEquals(3, d[0].unitsCount ?: 0)
    }

    @Test
    fun fillingStaysOneTreatmentPerTooth() {
        val d = PlanBuilder.buildDrafts(family("filling_direct"), listOf(11, 12, 13), emptyMap(), emptyMap(), false)
        assertEquals(3, d.size)
        assertEquals(listOf(11), d[0].teeth)
        assertEquals(listOf(13), d[2].teeth)
    }
}
