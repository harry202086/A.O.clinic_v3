package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TreatmentMapperTest {

    private val allowed = setOf(
        "id", "patientId", "familyId", "selections", "scope", "teeth", "arch",
        "quadrant", "unitsCount", "status", "listAmount", "finalAmount",
        "overrideReason", "overriddenBy", "overriddenAt", "lastAdjTxId",
        "findingId", "doctorId", "createdAt", "createdBy", "startedAt",
        "startedBy", "doneAt", "doneBy", "cancelledAt", "cancelledBy",
        "cancelReason", "updatedAt", "schemaVersion"
    )

    private fun sample() = Treatment(
        id = "t1",
        patientId = "p1",
        familyId = "filling",
        selections = mapOf("material" to "composite"),
        scope = FindingScope.TOOTH,
        teeth = listOf(16, 17),
        listAmount = 500L,
        finalAmount = 500L,
        doctorId = "d1",
        createdAt = 1000L,
        createdBy = "d1"
    )

    @Test
    fun plannedTreatmentHasNoNullsAndOnlyAllowedKeys() {
        val map = TreatmentMapper.toMap(sample())
        assertTrue(allowed.containsAll(map.keys))
        for ((_, v) in map) assertNotNull(v)
        assertFalse(map.containsKey("arch"))
        assertFalse(map.containsKey("startedAt"))
        assertFalse(map.containsKey("overrideReason"))
        assertEquals(listOf(16L, 17L), map["teeth"])
        assertEquals("PLANNED", map["status"])
        assertEquals(500L, map["listAmount"])
    }

    @Test
    fun roundTripKeepsEverything() {
        val t = sample().copy(
            status = TreatmentStatus.IN_PROGRESS,
            finalAmount = 650L,
            overrideReason = "hard case",
            overriddenBy = "d1",
            overriddenAt = 2000L,
            startedAt = 1500L,
            startedBy = "d1",
            updatedAt = 2000L
        )
        assertEquals(t, TreatmentMapper.fromMap(t.id, TreatmentMapper.toMap(t)))
    }

    @Test
    fun missingPriceIsRefused() {
        var threw = false
        try {
            TreatmentMapper.toMap(sample().copy(listAmount = null))
        } catch (e: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun badDocumentGivesNull() {
        assertNull(TreatmentMapper.fromMap("x", mapOf("scope" to "NOPE", "status" to "PLANNED")))
        assertNull(TreatmentMapper.fromMap("x", emptyMap()))
    }
}
