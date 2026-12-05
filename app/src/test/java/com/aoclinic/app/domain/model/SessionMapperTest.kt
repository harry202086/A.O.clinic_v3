package com.aoclinic.app.domain.model

import org.junit.Assert.*
import org.junit.Test

class SessionMapperTest {

    @Test
    fun toMapAndFromMapRoundTrip() {
        val session = TreatmentSession(
            id = "s1",
            patientId = "p1",
            treatmentId = "t1",
            sessionNo = 2,
            canalSnapshot = listOf(
                RootCanals(
                    rootName = "Mesial",
                    canals = listOf(
                        Canal(
                            name = "M-B",
                            workingLengthTenths = 205,
                            apicalSize = 25,
                            taper = 4,
                            obturated = true
                        )
                    )
                )
            ),
            selections = mapOf("material" to "gutta"),
            teeth = listOf(16, 17),
            sessionDate = 1000L,
            done = "Root canal instrumentation",
            anesthesia = "Articaine",
            material = "Gutta percha",
            createdAt = 500L,
            createdBy = "u1"
        )
        val map = SessionMapper.toMap(session)
        val restored = SessionMapper.fromMap("s1", map)
        assertNotNull(restored)
        assertEquals(session, restored)
    }

    @Test
    fun fromMapMissingTreatmentIdReturnsNull() {
        val session = TreatmentSession(
            id = "s1",
            patientId = "p1",
            treatmentId = "t1",
            sessionNo = 1,
            teeth = listOf(16),
            sessionDate = 1000L,
            done = "Done",
            createdAt = 500L,
            createdBy = "u1"
        )
        val map = SessionMapper.toMap(session).toMutableMap()
        map.remove("treatmentId")
        val restored = SessionMapper.fromMap("s1", map)
        assertNull(restored)
    }
}
