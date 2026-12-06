package com.aoclinic.app.feature.patients

import com.aoclinic.app.domain.model.ToothSelectionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartScopeSelectionTest {
    @Test
    fun testSingleToothScope() {
        val single = ToothSelectionState(setOf(16))
        assertEquals(1, single.selected.size)
        assertTrue(16 in single.selected)
    }

    @Test
    fun testMultiToothScope() {
        var state = ToothSelectionState(setOf(16))
        state = state.toggle(17)
        assertTrue(16 in state.selected)
        assertTrue(17 in state.selected)
        assertEquals(2, state.selected.size)
    }

    @Test
    fun testFullMouthScope() {
        val state = ToothSelectionState().selectFullMouth(ageYears = 18)
        assertTrue(state.selected.size >= 28)
    }
}
