package com.aoclinic.app.domain.model

import org.junit.Assert.*
import org.junit.Test

class ToothHistoryTest {

    @Test
    fun testToNewFindingsPerTooth() {
        val teeth = setOf(11, 21)
        val now = 1234567890L
        val findings = QuickDiagnosis.toNewFindings(teeth, "caries", now)

        assertEquals(2, findings.size)
        assertEquals(listOf(11), findings[0].teeth)
        assertEquals("caries", findings[0].typeId)
        assertEquals(now, findings[0].examDate)
        assertEquals(listOf(21), findings[1].teeth)
    }

    @Test
    fun testFindingAndDoneTreatmentSortedNewestFirst() {
        val finding = Finding(
            id = "f1",
            patientId = "p1",
            scope = FindingScope.TOOTH,
            teeth = listOf(11),
            typeId = "caries",
            status = FindingStatus.ACTIVE,
            examDate = 100L,
            recordedBy = "doc1"
        )
        val treatment = Treatment(
            id = "t1",
            patientId = "p1",
            familyId = "crown_single",
            scope = FindingScope.TOOTH,
            teeth = listOf(11),
            status = TreatmentStatus.DONE,
            doneAt = 200L,
            doctorId = "doc1",
            createdAt = 50L,
            createdBy = "doc1"
        )

        val lines = ToothHistory.build(11, listOf(finding), listOf(treatment))
        assertEquals(2, lines.size)
        assertEquals(HistoryKind.TREATMENT, lines[0].kind)
        assertEquals(200L, lines[0].dateMs)
        assertEquals(HistoryKind.FINDING, lines[1].kind)
        assertEquals(100L, lines[1].dateMs)
    }

    @Test
    fun testCancelledExcluded() {
        val cancelledFinding = Finding(
            id = "f1",
            patientId = "p1",
            scope = FindingScope.TOOTH,
            teeth = listOf(11),
            typeId = "caries",
            status = FindingStatus.CANCELLED,
            examDate = 100L,
            recordedBy = "doc1"
        )
        val cancelledTreatment = Treatment(
            id = "t1",
            patientId = "p1",
            familyId = "crown_single",
            scope = FindingScope.TOOTH,
            teeth = listOf(11),
            status = TreatmentStatus.CANCELLED,
            doctorId = "doc1",
            createdAt = 200L,
            createdBy = "doc1"
        )

        val lines = ToothHistory.build(11, listOf(cancelledFinding), listOf(cancelledTreatment))
        assertTrue(lines.isEmpty())
    }

    @Test
    fun testToothNotInListGivesEmpty() {
        val finding = Finding(
            id = "f1",
            patientId = "p1",
            scope = FindingScope.TOOTH,
            teeth = listOf(11),
            typeId = "caries",
            status = FindingStatus.ACTIVE,
            examDate = 100L,
            recordedBy = "doc1"
        )
        val lines = ToothHistory.build(21, listOf(finding), emptyList())
        assertTrue(lines.isEmpty())
    }

    @Test
    fun testTreatmentDateFallbackOrder() {
        // Fallback order: doneAt ?: startedAt ?: createdAt
        val t1 = Treatment(
            id = "t1", patientId = "p1", familyId = "a", scope = FindingScope.TOOTH, teeth = listOf(11),
            status = TreatmentStatus.IN_PROGRESS, doneAt = null, startedAt = 300L, createdAt = 100L, doctorId = "doc1", createdBy = "doc1"
        )
        val t2 = Treatment(
            id = "t2", patientId = "p1", familyId = "b", scope = FindingScope.TOOTH, teeth = listOf(11),
            status = TreatmentStatus.IN_PROGRESS, doneAt = null, startedAt = null, createdAt = 400L, doctorId = "doc1", createdBy = "doc1"
        )
        val t3 = Treatment(
            id = "t3", patientId = "p1", familyId = "c", scope = FindingScope.TOOTH, teeth = listOf(11),
            status = TreatmentStatus.DONE, doneAt = 500L, startedAt = 200L, createdAt = 50L, doctorId = "doc1", createdBy = "doc1"
        )

        val lines = ToothHistory.build(11, emptyList(), listOf(t1, t2, t3))
        assertEquals(3, lines.size)
        // Expected order newest first: t3 (500L), t2 (400L), t1 (300L)
        assertEquals("c", lines[0].typeOrFamilyId)
        assertEquals(500L, lines[0].dateMs)
        assertEquals("b", lines[1].typeOrFamilyId)
        assertEquals(400L, lines[1].dateMs)
        assertEquals("a", lines[2].typeOrFamilyId)
        assertEquals(300L, lines[2].dateMs)
    }
}
