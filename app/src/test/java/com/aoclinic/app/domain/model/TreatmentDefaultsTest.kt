package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TreatmentDefaultsTest {
    private fun s(f: String, vararg p: Pair<String, String>, o: Boolean = false) = TreatmentSuggestion(f, mapOf(*p), o)
    private fun run(t: String, sev: String?, surf: List<String>, fdi: Int, rct: Boolean = false) = TreatmentDefaults.suggest(t, sev, surf, fdi, rct)
    private fun fill(e: String) = s("filling_direct", "fill_material" to "composite", "fill_extent" to e)

    @Test fun cariesOneSurface() = assertEquals(listOf(fill("one_surface")), run("caries", "initial", listOf("O"), 16))
    @Test fun cariesThreeSurfaces() = assertEquals(listOf(fill("three_plus")), run("caries", "moderate", listOf("M", "O", "D"), 36))
    @Test fun cariesTwoSurfaces() = assertEquals(listOf(fill("two_surfaces")), run("secondary_caries", null, listOf("M", "O"), 46))
    @Test fun cariesDuplicateSurfaces() = assertEquals(listOf(fill("one_surface")), run("caries", null, listOf("O", "O"), 16))
    @Test fun deepCariesMolar() = assertEquals(listOf(s("vpt_direct_cap", "tooth3" to "molar")), run("caries", "deep", listOf("O"), 26))
    @Test fun deepCariesPrimaryMolar() = assertEquals(listOf(s("pedo_pulpotomy", "tooth_primary" to "primary_molar")), run("caries", "deep", emptyList(), 55))
    @Test fun deepCariesThirdMolarFalls() = assertEquals(listOf(fill("one_surface")), run("caries", "deep", emptyList(), 38))
    @Test fun irreversibleAnteriorOnlyRct() = assertEquals(listOf(s("endo_rct", "tooth3" to "anterior")), run("pulpitis_irreversible", null, emptyList(), 11))
    @Test fun necrosisMolarAddsOptionalCrown() = assertEquals(
        listOf(
            s("endo_rct", "tooth3" to "molar"),
            s("build_up", "buildup_material" to "composite", o = true),
            s("crown_single", "crown_material" to "pfm", o = true)
        ),
        run("pulp_necrosis", null, emptyList(), 46)
    )
    @Test fun periapicalRetreat() = assertEquals("endo_retreat", run("periapical_lesion", null, emptyList(), 14, true)[0].familyId)
    @Test fun periapicalFirstTime() = assertEquals("endo_rct", run("periapical_lesion", null, emptyList(), 14, false)[0].familyId)
    @Test fun fractureRootExtraction() = assertEquals(listOf(s("extraction", "extraction_type" to "simple", "tooth_all" to "anterior")), run("fracture", "crown_root", emptyList(), 21))
    @Test fun fractureEnamelFilling() = assertEquals(listOf(fill("one_surface")), run("fracture", "enamel", emptyList(), 21))
    @Test fun mobilityGrade3() = assertEquals(listOf(s("extraction", "extraction_type" to "simple", "tooth_all" to "anterior")), run("mobility", "g3", emptyList(), 31))
    @Test fun mobilityGrade2Nothing() = assertTrue(run("mobility", "g2", emptyList(), 31).isEmpty())
    @Test fun retainedRoot() = assertEquals(listOf(s("extraction", "extraction_type" to "retained_root", "tooth_all" to "third_molar")), run("retained_root", null, emptyList(), 48))
    @Test fun missingOffersBridgeAndPartialOnly() {
        val r = run("missing", null, emptyList(), 36)
        assertEquals(listOf("bridge_unit", "partial_denture"), r.map { it.familyId })
        assertTrue(r.all { it.optional })
    }
    @Test fun calculus() = assertEquals(listOf(s("scaling_polish")), run("calculus", null, emptyList(), 11))
    @Test fun sensitivityNothing() = assertTrue(run("sensitivity", null, emptyList(), 11).isEmpty())
    @Test fun invalidToothNothing() = assertTrue(run("caries", null, emptyList(), 19).isEmpty())
    @Test fun thirdMolarRctNothing() = assertTrue(run("pulp_necrosis", null, emptyList(), 18).isEmpty())
    @Test fun primaryMolarPulpectomy() = assertEquals(listOf(s("pedo_pulpectomy", "tooth_primary" to "primary_molar")), run("pulp_necrosis", null, emptyList(), 75))
}
