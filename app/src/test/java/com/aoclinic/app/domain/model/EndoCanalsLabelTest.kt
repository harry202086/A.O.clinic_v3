package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EndoCanalsLabelTest {

    @Test
    fun masterConeLabelBothPresent() {
        assertEquals("25 / 04", EndoCanals.masterConeLabel(25, 4))
    }

    @Test
    fun masterConeLabelTaperNull() {
        assertEquals("", EndoCanals.masterConeLabel(25, null))
    }

    @Test
    fun masterConeLabelApicalSizeNull() {
        assertEquals("", EndoCanals.masterConeLabel(null, 4))
    }

    @Test
    fun setReferencePointTrimmedAndNullIfEmpty() {
        val roots = listOf(RootCanals("Mesial", listOf(Canal("M-B"))))
        val updatedCusp = EndoCanals.setReferencePoint(roots, "Mesial", "M-B", "  cusp  ")
        assertEquals("cusp", updatedCusp[0].canals[0].referencePoint)

        val updatedNull = EndoCanals.setReferencePoint(roots, "Mesial", "M-B", "  ")
        assertNull(updatedNull[0].canals[0].referencePoint)
    }
}
