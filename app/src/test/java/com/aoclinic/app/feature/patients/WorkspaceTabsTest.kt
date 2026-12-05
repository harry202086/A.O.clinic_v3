package com.aoclinic.app.feature.patients

import com.aoclinic.app.domain.model.ClinicRole
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkspaceTabsTest {

    @Test
    fun ownerTabs() {
        assertEquals(
            listOf(WorkspaceTab.CLINICAL, WorkspaceTab.PROGRESS, WorkspaceTab.MONEY, WorkspaceTab.NOTES),
            workspaceTabs(ClinicRole.OWNER)
        )
    }

    @Test
    fun assistantTabs() {
        assertEquals(
            listOf(WorkspaceTab.CLINICAL, WorkspaceTab.NOTES),
            workspaceTabs(ClinicRole.ASSISTANT)
        )
    }

    @Test
    fun clinicalSectionsEndo() {
        assertEquals(
            listOf(WorkspaceSection.DETAILS, WorkspaceSection.CANALS),
            sectionsOf(WorkspaceTab.CLINICAL, "endo_rct")
        )
    }

    @Test
    fun clinicalSectionsVeneer() {
        assertEquals(
            listOf(WorkspaceSection.DETAILS),
            sectionsOf(WorkspaceTab.CLINICAL, "veneer")
        )
    }

    @Test
    fun progressSectionsVeneer() {
        assertEquals(
            listOf(WorkspaceSection.SESSIONS, WorkspaceSection.HISTORY),
            sectionsOf(WorkspaceTab.PROGRESS, "veneer")
        )
    }
}
