package com.aoclinic.app.domain.model

enum class TreatmentStatus { PLANNED, IN_PROGRESS, DONE, CANCELLED }

enum class NoteType { COMPLAINT, NOTE }

enum class OverrideCheck { OK, REASON_REQUIRED, NEGATIVE, TOO_HIGH }

data class Treatment(
    val id: String,
    val patientId: String,
    val familyId: String,
    val selections: Map<String, String> = emptyMap(),
    val scope: FindingScope,
    val teeth: List<Int> = emptyList(),
    val arch: String? = null,
    val quadrant: Int? = null,
    val unitsCount: Int? = null,
    val status: TreatmentStatus = TreatmentStatus.PLANNED,
    val listAmount: Long? = null,
    val finalAmount: Long? = null,
    val overrideReason: String? = null,
    val overriddenBy: String? = null,
    val overriddenAt: Long? = null,
    val findingId: String? = null,
    val doctorId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String,
    val startedAt: Long? = null,
    val startedBy: String? = null,
    val doneAt: Long? = null,
    val doneBy: String? = null,
    val cancelledAt: Long? = null,
    val cancelledBy: String? = null,
    val cancelReason: String? = null,
    val updatedAt: Long? = null
) {
    val effectiveAmount: Long? get() = finalAmount ?: listAmount
}

data class TreatmentNote(
    val id: String,
    val patientId: String,
    val treatmentId: String? = null,
    val type: NoteType,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String
)
