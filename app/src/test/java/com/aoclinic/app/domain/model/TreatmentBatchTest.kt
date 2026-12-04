package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TreatmentBatchTest {

    private fun d(s: DraftState) = PlanItemDraft("exam", emptyMap(), emptyList(), FindingScope.FULL_MOUTH,
        priceAmount = 50.0, draftState = s)

    @Test
    fun countsOnlyCreated() {
        val drafts = listOf(d(DraftState.READY), d(DraftState.INACTIVE), d(DraftState.READY))
        val n = TreatmentBatch.addAll(drafts) { TreatmentFactory.fromDraft(it, "t", "p", "u", "u", 1L) }
        assertEquals(2, n)
    }
}
