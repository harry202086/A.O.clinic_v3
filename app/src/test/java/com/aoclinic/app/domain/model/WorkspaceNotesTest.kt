package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkspaceNotesTest {

    @Test
    fun activeDiagnosisIdsKeepsActiveOnTooth() {
        val diagType = FindingCatalog.diagnoses().first().id
        val f1 = Finding("f1", "p1", FindingScope.TOOTH, listOf(16), typeId = diagType, status = FindingStatus.ACTIVE, examDate = 1000L, recordedAt = 1000L, recordedBy = "u1")
        val ids = FindingCatalog.activeDiagnosisIds(listOf(f1), 16)
        assertEquals(setOf(diagType), ids)
    }

    @Test
    fun activeDiagnosisIdsDropsResolved() {
        val diagType = FindingCatalog.diagnoses().first().id
        val f1 = Finding("f1", "p1", FindingScope.TOOTH, listOf(16), typeId = diagType, status = FindingStatus.RESOLVED, examDate = 1000L, recordedAt = 1000L, recordedBy = "u1")
        val ids = FindingCatalog.activeDiagnosisIds(listOf(f1), 16)
        assertEquals(emptySet<String>(), ids)
    }

    @Test
    fun activeDiagnosisIdsDropsOnOtherTooth() {
        val diagType = FindingCatalog.diagnoses().first().id
        val f1 = Finding("f1", "p1", FindingScope.TOOTH, listOf(17), typeId = diagType, status = FindingStatus.ACTIVE, examDate = 1000L, recordedAt = 1000L, recordedBy = "u1")
        val ids = FindingCatalog.activeDiagnosisIds(listOf(f1), 16)
        assertEquals(emptySet<String>(), ids)
    }
}
