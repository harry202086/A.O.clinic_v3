package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TreatmentRulesTest {
    private fun t(list: Long?, fin: Long? = null) = Treatment(
        id = "t1", patientId = "p1", familyId = "filling_direct", scope = FindingScope.TOOTH,
        listAmount = list, finalAmount = fin, doctorId = "d1", createdBy = "d1"
    )

    @Test
    fun transitionsFollowFourStates() {
        assertTrue(TreatmentRules.canStart(TreatmentStatus.PLANNED))
        assertFalse(TreatmentRules.canStart(TreatmentStatus.IN_PROGRESS))
        assertTrue(TreatmentRules.canFinish(TreatmentStatus.IN_PROGRESS))
        assertFalse(TreatmentRules.canFinish(TreatmentStatus.PLANNED))
        assertTrue(TreatmentRules.canCancel(TreatmentStatus.PLANNED))
        assertTrue(TreatmentRules.canCancel(TreatmentStatus.IN_PROGRESS))
        assertFalse(TreatmentRules.canCancel(TreatmentStatus.DONE))
        assertFalse(TreatmentRules.canCancel(TreatmentStatus.CANCELLED))
    }

    @Test
    fun onlyOwnerOverridesAndOnlyBeforeDone() {
        assertTrue(TreatmentRules.canOverride(ClinicRole.OWNER, TreatmentStatus.PLANNED))
        assertTrue(TreatmentRules.canOverride(ClinicRole.OWNER, TreatmentStatus.IN_PROGRESS))
        assertTrue(TreatmentRules.canOverride(ClinicRole.OWNER, TreatmentStatus.DONE))
        assertTrue(TreatmentRules.canOverride(ClinicRole.OWNER, TreatmentStatus.CANCELLED))
        assertFalse(TreatmentRules.canOverride(ClinicRole.ASSISTANT, TreatmentStatus.PLANNED))
    }

    @Test
    fun ownerCanChangePriceInAnyStatus() {
        assertTrue(TreatmentRules.canOverride(ClinicRole.OWNER, TreatmentStatus.DONE))
        assertTrue(TreatmentRules.canOverride(ClinicRole.OWNER, TreatmentStatus.CANCELLED))
    }

    @Test
    fun onlyOwnerWritesNotes() {
        assertTrue(TreatmentRules.canWriteNote(ClinicRole.OWNER))
        assertFalse(TreatmentRules.canWriteNote(ClinicRole.ASSISTANT))
    }

    @Test
    fun overrideNeedsReason() {
        assertEquals(OverrideCheck.REASON_REQUIRED, TreatmentRules.checkOverride(500, 650, null))
        assertEquals(OverrideCheck.REASON_REQUIRED, TreatmentRules.checkOverride(500, 650, "   "))
        assertEquals(OverrideCheck.OK, TreatmentRules.checkOverride(500, 650, "difficult case"))
    }

    @Test
    fun overrideLimits() {
        assertEquals(OverrideCheck.TOO_LOW, TreatmentRules.checkOverride(500, -1, "x"))
        assertEquals(OverrideCheck.TOO_LOW, TreatmentRules.checkOverride(500, 0, "free"))
        assertEquals(OverrideCheck.OK, TreatmentRules.checkOverride(500, 5000, "x"))
        assertEquals(OverrideCheck.TOO_HIGH, TreatmentRules.checkOverride(500, 5001, "x"))
        assertEquals(OverrideCheck.OK, TreatmentRules.checkOverride(null, 1_000_000, "x"))
        assertEquals(OverrideCheck.TOO_HIGH, TreatmentRules.checkOverride(null, 1_000_001, "x"))
    }

    @Test
    fun effectiveAmountPrefersFinal() {
        assertEquals(650L, t(500, 650).effectiveAmount)
        assertEquals(500L, t(500).effectiveAmount)
        assertNull(t(null).effectiveAmount)
    }

    @Test
    fun adjustmentDeltaIsNewMinusOld() {
        assertEquals(150L, TreatmentRules.adjustmentDelta(500, 650))
        assertEquals(-200L, TreatmentRules.adjustmentDelta(500, 300))
    }
}
