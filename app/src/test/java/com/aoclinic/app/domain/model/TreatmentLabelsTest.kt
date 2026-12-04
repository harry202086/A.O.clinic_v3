package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TreatmentLabelsTest {

    private val veneer = Treatment("t", "p", "veneer", mapOf("veneer_material" to "porcelain"),
        FindingScope.TOOTH, doctorId = "u", createdBy = "u")

    @Test
    fun names() {
        assertEquals("Veneer", TreatmentLabels.family("veneer", false))
        assertEquals("فينير", TreatmentLabels.family("veneer", true))
        assertEquals("zzz", TreatmentLabels.family("zzz", false))
        assertEquals("Done", TreatmentLabels.status(TreatmentStatus.DONE, false))
    }

    @Test
    fun specialtyAndSelections() {
        assertEquals("Fixed prosthodontics", TreatmentLabels.specialty(veneer, false))
        assertEquals("Material: Porcelain", TreatmentLabels.selections(veneer, false))
        assertEquals("الخامة: بورسلين", TreatmentLabels.selections(veneer, true))
    }
}
