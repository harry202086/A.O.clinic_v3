package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FindingsForToothTest {

    @Test
    fun keepsToothFindingOnThatTooth() {
        val f = Finding(id = "f1", patientId = "p", scope = FindingScope.TOOTH, teeth = listOf(16), typeId = "x", recordedBy = "u")
        val result = FindingCatalog.findingsForTooth(listOf(f), 16)
        assertEquals(listOf(f), result)
    }

    @Test
    fun dropsToothFindingOnAnotherTooth() {
        val f = Finding(id = "f1", patientId = "p", scope = FindingScope.TOOTH, teeth = listOf(17), typeId = "x", recordedBy = "u")
        val result = FindingCatalog.findingsForTooth(listOf(f), 16)
        assertEquals(emptyList<Finding>(), result)
    }

    @Test
    fun keepsFullMouthFindingWithEmptyTeeth() {
        val f = Finding(id = "f1", patientId = "p", scope = FindingScope.FULL_MOUTH, teeth = emptyList(), typeId = "x", recordedBy = "u")
        val result = FindingCatalog.findingsForTooth(listOf(f), 16)
        assertEquals(listOf(f), result)
    }
}
