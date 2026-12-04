package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TreatmentFactoryTest {

    private fun d(s: DraftState, p: Double? = null, m: Double? = null) = PlanItemDraft(
        familyId = "exam", selections = emptyMap(), teeth = listOf(11),
        scope = FindingScope.TOOTH, priceAmount = p, draftState = s,
        manualPrice = m, findingIds = listOf("f1", "f2")
    )

    private fun make(x: PlanItemDraft) = TreatmentFactory.fromDraft(x, "t1", "p1", "dr", "u1", 5L)

    @Test
    fun readyDraftBecomesPlanned() {
        val r = make(d(DraftState.READY, p = 250.4)) as DraftResult.Ok
        assertEquals(TreatmentStatus.PLANNED, r.treatment.status)
        assertEquals(250L, r.treatment.listAmount)
        assertEquals("f1", r.treatment.findingId)
    }

    @Test
    fun noPriceNeedsManualPrice() {
        assertTrue(make(d(DraftState.NO_PRICE)) is DraftResult.Rejected)
        val r = make(d(DraftState.NO_PRICE, m = 300.0)) as DraftResult.Ok
        assertEquals(300L, r.treatment.listAmount)
    }

    @Test
    fun badDraftsAreRejected() {
        assertTrue(make(d(DraftState.NEEDS_SELECTION, p = 5.0)) is DraftResult.Rejected)
        assertTrue(make(d(DraftState.INACTIVE, p = 5.0)) is DraftResult.Rejected)
        assertTrue(make(d(DraftState.READY, p = 0.0)) is DraftResult.Rejected)
    }
}
