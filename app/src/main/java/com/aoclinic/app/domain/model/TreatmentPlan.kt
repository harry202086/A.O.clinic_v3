package com.aoclinic.app.domain.model

enum class PlanStatus {
    ACTIVE,
    ARCHIVED
}

enum class PlanItemStatus {
    PROPOSED,
    ACCEPTED,
    DECLINED,
    DEFERRED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}

enum class PriceSource {
    RESOLVER,
    MANUAL
}

data class TreatmentPlan(
    val id: String,
    val patientId: String,
    val title: String,
    val status: PlanStatus = PlanStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String,
    val updatedAt: Long? = null,
    val updatedBy: String? = null
)

data class PlanItem(
    val id: String,
    val patientId: String,
    val planId: String,
    val familyId: String,
    val selections: Map<String, String> = emptyMap(),
    val teeth: List<Int> = emptyList(),
    val scope: FindingScope,
    val arch: String? = null,
    val quadrant: Int? = null,
    val unitsCount: Int? = null,
    val priceAmount: Double? = null,
    val priceBreakdown: String? = null,
    val priceSource: PriceSource = PriceSource.RESOLVER,
    val priceReason: String? = null,
    val note: String? = null,
    val status: PlanItemStatus = PlanItemStatus.PROPOSED,
    val statusReason: String? = null,
    val statusAt: Long? = null,
    val statusBy: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String,
    val updatedAt: Long? = null,
    val updatedBy: String? = null,
    val findingIds: List<String> = emptyList()
)
