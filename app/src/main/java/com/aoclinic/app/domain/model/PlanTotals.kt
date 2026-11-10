package com.aoclinic.app.domain.model

data class PlanTotals(
    val proposedTotal: Double = 0.0,
    val acceptedTotal: Double = 0.0,
    val deferredTotal: Double = 0.0,
    val declinedTotal: Double = 0.0,
    val statusCounts: Map<PlanItemStatus, Int> = emptyMap(),
    val missingPriceCount: Int = 0
) {
    companion object {
        fun totals(items: List<PlanItem>): PlanTotals {
            var proposedSum = 0.0
            var acceptedSum = 0.0
            var deferredSum = 0.0
            var declinedSum = 0.0
            var missingPrices = 0
            val counts = mutableMapOf<PlanItemStatus, Int>()

            items.forEach { item ->
                if (item.status == PlanItemStatus.CANCELLED) {
                    counts[item.status] = (counts[item.status] ?: 0) + 1
                    return@forEach
                }

                counts[item.status] = (counts[item.status] ?: 0) + 1

                val price = item.priceAmount
                if (price == null) {
                    missingPrices++
                } else {
                    when (item.status) {
                        PlanItemStatus.PROPOSED -> proposedSum += price
                        PlanItemStatus.ACCEPTED,
                        PlanItemStatus.IN_PROGRESS,
                        PlanItemStatus.COMPLETED -> acceptedSum += price
                        PlanItemStatus.DEFERRED -> deferredSum += price
                        PlanItemStatus.DECLINED -> declinedSum += price
                        PlanItemStatus.CANCELLED -> {}
                    }
                }
            }

            return PlanTotals(
                proposedTotal = proposedSum,
                acceptedTotal = acceptedSum,
                deferredTotal = deferredSum,
                declinedTotal = declinedSum,
                statusCounts = counts,
                missingPriceCount = missingPrices
            )
        }
    }
}
