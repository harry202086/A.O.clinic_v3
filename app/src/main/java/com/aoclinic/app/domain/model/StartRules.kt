package com.aoclinic.app.domain.model

sealed class StartResult {
    data object Ok : StartResult()
    data class Refused(val reasonCode: String) : StartResult()
}

object StartRules {

    fun canStart(item: PlanItem, procedures: List<Procedure>): StartResult {
        if (item.priceAmount == null) {
            return StartResult.Refused("NO_PRICE")
        }

        if (item.status !in setOf(PlanItemStatus.PROPOSED, PlanItemStatus.ACCEPTED, PlanItemStatus.DEFERRED)) {
            return StartResult.Refused("INVALID_STATUS")
        }

        val hasActiveProc = procedures.any { proc ->
            proc.planItemId == item.id &&
                    (proc.status == ProcedureStatus.IN_PROGRESS || proc.status == ProcedureStatus.ON_HOLD)
        }

        if (hasActiveProc) {
            return StartResult.Refused("ALREADY_IN_PROGRESS")
        }

        return StartResult.Ok
    }
}
