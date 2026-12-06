package com.aoclinic.app.domain.model

import org.junit.Assert.*
import org.junit.Test

class ToothStatusTest {

    @Test
    fun testCariesGivesRedAndCariesLabel() {
        val finding = Finding(
            id = "f1", patientId = "p1", scope = FindingScope.TOOTH, teeth = listOf(16),
            typeId = "caries", status = FindingStatus.ACTIVE, recordedBy = "doc1"
        )
        val statusMap = ToothStatus.build(listOf(finding), emptyList())
        val status = statusMap[16]

        assertNotNull(status)
        assertEquals(ToothColorKey.DANGER_RED, status?.colorKey)
        assertEquals(ToothSourceKind.ACTIVE_DISEASE, status?.sourceKind)
        assertEquals("Caries", status?.label?.en)
    }

    @Test
    fun testDoneFillingGivesTeal() {
        val treatment = Treatment(
            id = "t1", patientId = "p1", familyId = "filling_direct", scope = FindingScope.TOOTH,
            teeth = listOf(11), status = TreatmentStatus.DONE, doctorId = "doc1", createdBy = "doc1"
        )
        val statusMap = ToothStatus.build(emptyList(), listOf(treatment))
        val status = statusMap[11]

        assertNotNull(status)
        assertEquals(ToothColorKey.TEAL, status?.colorKey)
        assertEquals(ToothSourceKind.TREATMENT_DONE, status?.sourceKind)
    }

    @Test
    fun testCrownGivesOrange() {
        val treatment = Treatment(
            id = "t1", patientId = "p1", familyId = "crown_single", scope = FindingScope.TOOTH,
            teeth = listOf(21), status = TreatmentStatus.DONE, doctorId = "doc1", createdBy = "doc1"
        )
        val statusMap = ToothStatus.build(emptyList(), listOf(treatment))
        val status = statusMap[21]

        assertNotNull(status)
        assertEquals(ToothColorKey.ORANGE, status?.colorKey)
        assertEquals(ToothSourceKind.TREATMENT_DONE, status?.sourceKind)
    }

    @Test
    fun testActiveCariesBeatsDoneFillingOnSameTooth() {
        val finding = Finding(
            id = "f1", patientId = "p1", scope = FindingScope.TOOTH, teeth = listOf(16),
            typeId = "caries", status = FindingStatus.ACTIVE, recordedBy = "doc1"
        )
        val treatment = Treatment(
            id = "t1", patientId = "p1", familyId = "filling_direct", scope = FindingScope.TOOTH,
            teeth = listOf(16), status = TreatmentStatus.DONE, doctorId = "doc1", createdBy = "doc1"
        )
        val statusMap = ToothStatus.build(listOf(finding), listOf(treatment))
        val status = statusMap[16]

        assertNotNull(status)
        assertEquals(ToothColorKey.DANGER_RED, status?.colorKey)
        assertEquals(ToothSourceKind.ACTIVE_DISEASE, status?.sourceKind)
    }

    @Test
    fun testMissingBeatsEverything() {
        val missingFinding = Finding(
            id = "f1", patientId = "p1", scope = FindingScope.TOOTH, teeth = listOf(36),
            typeId = "missing", status = FindingStatus.ACTIVE, recordedBy = "doc1"
        )
        val cariesFinding = Finding(
            id = "f2", patientId = "p1", scope = FindingScope.TOOTH, teeth = listOf(36),
            typeId = "caries", status = FindingStatus.ACTIVE, recordedBy = "doc1"
        )
        val treatment = Treatment(
            id = "t1", patientId = "p1", familyId = "filling_direct", scope = FindingScope.TOOTH,
            teeth = listOf(36), status = TreatmentStatus.IN_PROGRESS, doctorId = "doc1", createdBy = "doc1"
        )
        val statusMap = ToothStatus.build(listOf(missingFinding, cariesFinding), listOf(treatment))
        val status = statusMap[36]

        assertNotNull(status)
        assertEquals(ToothColorKey.MUTED_GREY, status?.colorKey)
        assertEquals(ToothSourceKind.MISSING, status?.sourceKind)
        assertEquals("Missing", status?.label?.en)
    }
}
