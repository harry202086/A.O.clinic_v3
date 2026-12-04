package com.aoclinic.app.domain.model

sealed class DraftResult {
    data class Ok(val treatment: Treatment) : DraftResult()
    data class Rejected(val reason: String) : DraftResult()
}

object TreatmentFactory {

    fun amountOf(d: PlanItemDraft): Long? {
        val raw = when (d.draftState) {
            DraftState.READY -> d.manualPrice ?: d.priceAmount
            DraftState.NO_PRICE -> d.manualPrice
            else -> null
        } ?: return null
        val v = Math.round(raw)
        return if (v in 1..10_000_000) v else null
    }

    fun fromDraft(
        d: PlanItemDraft,
        id: String,
        patientId: String,
        doctorId: String,
        createdBy: String,
        now: Long
    ): DraftResult {
        if (listOf(id, patientId, doctorId, createdBy).any { it.isBlank() }) return DraftResult.Rejected("ids")
        if (d.draftState == DraftState.NEEDS_SELECTION || d.draftState == DraftState.INACTIVE) {
            return DraftResult.Rejected("state")
        }
        val amount = amountOf(d) ?: return DraftResult.Rejected("price")
        return DraftResult.Ok(
            Treatment(
                id = id, patientId = patientId, familyId = d.familyId,
                selections = d.selections, scope = d.scope, teeth = d.teeth,
                arch = d.arch, quadrant = d.quadrant, unitsCount = d.unitsCount,
                listAmount = amount, finalAmount = amount,
                findingId = d.findingIds.firstOrNull(),
                doctorId = doctorId, createdAt = now, createdBy = createdBy
            )
        )
    }
}
