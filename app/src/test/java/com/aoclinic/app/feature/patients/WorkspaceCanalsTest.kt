package com.aoclinic.app.feature.patients

import com.aoclinic.app.domain.model.ClinicRole
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceCanalsTest {
    @Test
    fun endoTreatmentGetsCanalsSection() {
        val owner = workspaceSections(ClinicRole.OWNER, "endo_rct")
        val filling = workspaceSections(ClinicRole.OWNER, "filling_direct")
        assertTrue(owner.contains(WorkspaceSection.CANALS))
        assertFalse(filling.contains(WorkspaceSection.CANALS))
    }
}
