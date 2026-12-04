package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class CanalMapperTest {

    private fun sample() = TreatmentCanals(
        treatmentId = "t1",
        patientId = "p1",
        roots = listOf(
            RootCanals("Mesial", listOf(Canal("M-B", 215, "Cusp tip", 25, 6, true, "ok"), Canal("M-L"))),
            RootCanals("Distal", listOf(Canal("D", 200)))
        ),
        updatedAt = 99L,
        updatedBy = "u1"
    )

    @Test
    fun roundTripKeepsEverything() {
        assertEquals(sample(), CanalMapper.fromMap("t1", CanalMapper.toMap(sample())))
    }

    @Test
    fun emptyOptionalsAreNotWritten() {
        val map = CanalMapper.toMap(TreatmentCanals("t2", "p1"))
        assertFalse(map.containsKey("updatedAt"))
        assertFalse(map.containsKey("updatedBy"))
        assertEquals(1L, map["schemaVersion"])
    }

    @Test
    fun missingPatientIsRejected() {
        assertNull(CanalMapper.fromMap("t1", mapOf("roots" to emptyList<Any>())))
    }

    @Test
    fun badRootsAndCanalsAreSkipped() {
        val raw = mapOf<String, Any?>(
            "patientId" to "p1",
            "roots" to listOf(
                mapOf("canals" to listOf(mapOf("name" to "X"))),
                mapOf("rootName" to "Root", "canals" to listOf(mapOf("note" to "no name"), mapOf("name" to "Main")))
            )
        )
        val got = CanalMapper.fromMap("t3", raw)!!
        assertEquals("t3", got.treatmentId)
        assertEquals(listOf("Root"), got.roots.map { it.rootName })
        assertEquals(listOf("Main"), got.roots[0].canals.map { it.name })
    }

    @Test
    fun defaultsSurviveRoundTrip() {
        val c = TreatmentCanals("t4", "p1", CanalDefaults.rootsFor(16))
        assertEquals(c, CanalMapper.fromMap("t4", CanalMapper.toMap(c)))
    }
}
