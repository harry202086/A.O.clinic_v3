package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpecialtyCatalogTest {

    @Test
    fun everyFamilyHasASpecialty() {
        for (f in PriceCatalog.FAMILIES) {
            assertNotNull(f.id, SpecialtyCatalog.specialtyOf(f.id))
            assertNotNull(f.id, PriceCatalog.groupById(SpecialtyCatalog.specialtyOf(f.id)!!))
        }
    }

    @Test
    fun canalFamiliesExistAndAreEndo() {
        for (id in SpecialtyCatalog.canalFamilies()) {
            assertEquals(id, "endo", SpecialtyCatalog.specialtyOf(id))
        }
    }

    @Test
    fun sectionsFollowTheFamily() {
        assertEquals(ClinicalSection.CANALS, SpecialtyCatalog.sectionOf("endo_rct"))
        assertEquals(ClinicalSection.NOTES, SpecialtyCatalog.sectionOf("filling_direct"))
        assertEquals(ClinicalSection.NOTES, SpecialtyCatalog.sectionOf("pedo_pulpotomy"))
        assertEquals(ClinicalSection.NOTES, SpecialtyCatalog.sectionOf("no_such_family"))
    }

    @Test
    fun veneerSpecialtyFollowsMaterial() {
        assertEquals("restorative", SpecialtyCatalog.specialtyOf("veneer"))
        assertEquals("restorative", SpecialtyCatalog.specialtyOf("veneer", mapOf("veneer_material" to "composite")))
        assertEquals("prosth_fixed", SpecialtyCatalog.specialtyOf("veneer", mapOf("veneer_material" to "emax")))
    }

    @Test
    fun unknownFamilyHasNoSpecialty() {
        assertNull(SpecialtyCatalog.specialtyOf("no_such_family"))
        assertTrue(SpecialtyCatalog.canalFamilies().isNotEmpty())
    }
}
