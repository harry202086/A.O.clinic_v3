package com.aoclinic.app.domain.model

enum class FindingPlanStatus {
    NONE,
    IN_PLAN,
    DISMISSED
}

data class FindingPlanLinkResult(
    val status: FindingPlanStatus,
    val bestItemStatus: PlanItemStatus? = null
)

object FindingPlanLink {

    private val STATUS_PRIORITY = listOf(
        PlanItemStatus.IN_PROGRESS,
        PlanItemStatus.ACCEPTED,
        PlanItemStatus.PROPOSED,
        PlanItemStatus.DEFERRED,
        PlanItemStatus.COMPLETED,
        PlanItemStatus.DECLINED
    )

    fun statusFor(finding: Finding, planItems: List<PlanItem>): FindingPlanLinkResult {
        val matchingItems = planItems.filter { item ->
            finding.id in item.findingIds && item.status != PlanItemStatus.CANCELLED
        }

        if (matchingItems.isNotEmpty()) {
            val bestStatus = STATUS_PRIORITY.firstOrNull { priority ->
                matchingItems.any { it.status == priority }
            } ?: matchingItems.first().status

            return FindingPlanLinkResult(FindingPlanStatus.IN_PLAN, bestStatus)
        }

        if (finding.planDismissed) {
            return FindingPlanLinkResult(FindingPlanStatus.DISMISSED, null)
        }

        return FindingPlanLinkResult(FindingPlanStatus.NONE, null)
    }
}
