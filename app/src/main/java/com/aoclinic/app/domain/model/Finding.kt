package com.aoclinic.app.domain.model

enum class FindingScope {
    TOOTH,
    QUADRANT,
    ARCH,
    FULL_MOUTH
}

enum class FindingStatus {
    ACTIVE,
    RESOLVED,
    CANCELLED
}

data class Finding(
    val id: String,
    val patientId: String,
    val scope: FindingScope,
    val teeth: List<Int> = emptyList(),
    val quadrant: Int? = null,
    val arch: String? = null,
    val typeId: String,
    val surfaces: List<String> = emptyList(),
    val severityId: String? = null,
    val note: String? = null,
    val status: FindingStatus = FindingStatus.ACTIVE,
    val examDate: Long = System.currentTimeMillis(),
    val recordedAt: Long = System.currentTimeMillis(),
    val recordedBy: String,
    val updatedAt: Long? = null,
    val resolvedAt: Long? = null,
    val resolvedBy: String? = null,
    val resolveReason: String? = null,
    val planDismissed: Boolean = false
)

data class NewFinding(
    val scope: FindingScope,
    val teeth: List<Int> = emptyList(),
    val quadrant: Int? = null,
    val arch: String? = null,
    val typeId: String,
    val surfaces: List<String> = emptyList(),
    val severityId: String? = null,
    val note: String? = null,
    val examDate: Long = System.currentTimeMillis()
)
