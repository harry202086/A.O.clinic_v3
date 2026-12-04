package com.aoclinic.app.domain.model

import org.junit.Assert.*
import org.junit.Test

class EndoCanalsTest {
    private fun tooth(fdi: Int) = Treatment("t", "p", "endo_rct", scope = FindingScope.TOOTH, teeth = listOf(fdi), doctorId = "u", createdBy = "u")

    @Test
    fun appliesAndBuildsDefaults() {
        assertTrue(EndoCanals.applies("endo_rct"))
        assertFalse(EndoCanals.applies("filling_composite"))
        val d = EndoCanals.build(null, 16)
        assertEquals(3, d.size)
        assertEquals(listOf("MB", "DB", "P"), d.flatMap { r -> r.canals.map { it.name } })
        val saved = TreatmentCanals("t", "p", listOf(RootCanals("Root", listOf(Canal("Main", workingLengthTenths = 205)))))
        assertEquals(listOf("Root"), EndoCanals.build(saved, 16).map { it.rootName })
        assertEquals(16, EndoCanals.toothOf(tooth(16)))
    }

    @Test
    fun editsTouchOnlyTheNamedCanal() {
        var roots = EndoCanals.build(null, 16)
        roots = EndoCanals.setLength(roots, "Palatal", "P", 210)
        roots = EndoCanals.toggleObturated(roots, "Palatal", "P")
        val p = roots.first { it.rootName == "Palatal" }.canals.first { it.name == "P" }
        assertEquals(210, p.workingLengthTenths)
        assertTrue(p.obturated)
        assertNull(roots.first { it.rootName == "Mesiobuccal" }.canals.first { it.name == "MB" }.workingLengthTenths)
    }

    @Test
    fun lengthsRoundTrip() {
        assertEquals("20.5", EndoCanals.lengthLabel(205))
        assertEquals(205, EndoCanals.parseLength("20,5"))
    }
}
