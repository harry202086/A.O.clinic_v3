package com.aoclinic.app.domain.model

import org.junit.Assert.*
import org.junit.Test

class DiagnosisCatalogTest {

    @Test
    fun testDiagnosisGroupsCountAndStructure() {
        val groups = FindingCatalog.DIAGNOSIS_GROUPS
        assertEquals(3, groups.size)
        val totalIds = groups.sumOf { it.second.size }
        assertEquals(16, totalIds)
        val pulpalIds = groups.first { it.first == ClinicalGroup.PULPAL }.second
        assertTrue(pulpalIds.contains("normal"))
        val allIds = groups.flatMap { it.second }
        assertFalse(allIds.contains("periapical_lesion"))
    }

    @Test
    fun testNewDiagnosisTypesPresentWithClinicalGroup() {
        val type = FindingCatalog.getType("symptomatic_irreversible_pulpitis")
        assertNotNull(type)
        assertEquals(ClinicalGroup.PULPAL, type?.clinicalGroup)
        assertEquals(FindingKind.DIAGNOSIS, type?.kind)

        val apicalType = FindingCatalog.getType("acute_apical_abscess")
        assertNotNull(apicalType)
        assertEquals(ClinicalGroup.APICAL, apicalType?.clinicalGroup)
    }

    @Test
    fun testDiagnosesListContainsNewTypes() {
        val diagnoses = FindingCatalog.diagnoses()
        val ids = diagnoses.map { it.id }
        assertTrue(ids.contains("normal"))
        assertTrue(ids.contains("symptomatic_irreversible_pulpitis"))
        assertTrue(ids.contains("acute_apical_abscess"))
    }
}
