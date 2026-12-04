package com.aoclinic.app.domain.model

object TreatmentBatch {
    fun addAll(drafts: List<PlanItemDraft>, add: (PlanItemDraft) -> DraftResult): Int =
        drafts.count { add(it) is DraftResult.Ok }
}
