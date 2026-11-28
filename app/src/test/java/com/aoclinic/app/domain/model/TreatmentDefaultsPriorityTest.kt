package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TreatmentDefaultsPriorityTest {
    private fun nf(tooth: Int, type: String, sev: String? = null, surfaces: List<String> = emptyList()) =
        NewFinding(scope = FindingScope.TOOTH, teeth = listOf(tooth), typeId = type, severityId = sev, surfaces = surfaces)

    @Test
    fun cariesDeepAndIrreversiblePulpitis() {
        assertEquals("endo_rct", TreatmentDefaults.suggestMain(listOf(nf(16, "caries", "deep"), nf(16, "pulpitis_irreversible")), emptySet())?.familyId)
    }

    @Test
    fun cariesAloneWithSurface() {
        assertEquals("filling_direct", TreatmentDefaults.suggestMain(listOf(nf(16, "caries", "initial", listOf("O"))), emptySet())?.familyId)
    }

    @Test
    fun cariesDeepAlone() {
        assertEquals("vpt_direct_cap", TreatmentDefaults.suggestMain(listOf(nf(16, "caries", "deep", listOf("O"))), emptySet())?.familyId)
    }

    @Test
    fun periapicalLesionWithExistingRct() {
        assertEquals("endo_retreat", TreatmentDefaults.suggestMain(listOf(nf(16, "periapical_lesion"), nf(16, "caries")), setOf(16))?.familyId)
    }

    @Test
    fun emptyFindingsIsNull() {
        assertNull(TreatmentDefaults.suggestMain(emptyList(), emptySet()))
    }
}
