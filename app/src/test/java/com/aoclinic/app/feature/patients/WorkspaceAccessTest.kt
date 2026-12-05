package com.aoclinic.app.feature.patients

import com.aoclinic.app.domain.model.ClinicRole
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceAccessTest {
    @Test
    fun ownerCanOpenWorkspace() {
        assertTrue(canOpenWorkspace(ClinicRole.OWNER))
    }

    @Test
    fun assistantCannotOpenWorkspace() {
        assertFalse(canOpenWorkspace(ClinicRole.ASSISTANT))
    }
}
