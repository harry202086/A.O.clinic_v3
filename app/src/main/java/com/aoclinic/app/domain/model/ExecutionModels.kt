package com.aoclinic.app.domain.model

enum class VisitStatus {
    OPEN,
    CLOSED
}

enum class NextStep {
    NONE,
    BOOK,
    FOLLOWUP,
    NOT_NEEDED,
    DECLINED
}

enum class ProcedureStatus {
    IN_PROGRESS,
    ON_HOLD,
    COMPLETED,
    CANCELLED
}

enum class SessionStatus {
    DRAFT,
    DONE
}

data class Visit(
    val id: String,
    val patientId: String,
    val status: VisitStatus = VisitStatus.OPEN,
    val startedAt: Long = System.currentTimeMillis(),
    val startedBy: String,
    val closedAt: Long? = null,
    val closedBy: String? = null,
    val doctorId: String,
    val chiefComplaint: String? = null,
    val nextStep: NextStep = NextStep.NONE,
    val nextStepNote: String? = null,
    val source: String = "MANUAL",
    val appointmentId: String? = null,
    val updatedAt: Long? = null,
    val updatedBy: String? = null
)

data class Procedure(
    val id: String,
    val patientId: String,
    val planItemId: String,
    val familyId: String,
    val selections: Map<String, String> = emptyMap(),
    val teeth: List<Int> = emptyList(),
    val scope: FindingScope,
    val arch: String? = null,
    val quadrant: Int? = null,
    val unitsCount: Int? = null,
    val status: ProcedureStatus = ProcedureStatus.IN_PROGRESS,
    val startedAt: Long = System.currentTimeMillis(),
    val startedBy: String,
    val visitId: String,
    val completedAt: Long? = null,
    val completedBy: String? = null,
    val cancelledAt: Long? = null,
    val cancelledBy: String? = null,
    val cancelReason: String? = null,
    val holdReason: String? = null,
    val doctorId: String,
    val priceAmount: Double? = null,
    val priceSource: PriceSource = PriceSource.RESOLVER,
    val templateKey: String? = null,
    val adhoc: Boolean = false,
    val updatedAt: Long? = null,
    val updatedBy: String? = null
)

data class Session(
    val id: String,
    val patientId: String,
    val procedureId: String,
    val visitId: String,
    val sessionNo: Int,
    val status: SessionStatus = SessionStatus.DRAFT,
    val sessionDate: Long = System.currentTimeMillis(),
    val data: Map<String, Any> = emptyMap(),
    val note: String? = null,
    val complications: List<String> = emptyList(),
    val doctorId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String,
    val updatedAt: Long? = null,
    val updatedBy: String? = null,
    val doneAt: Long? = null
)

data class Complication(
    val code: String,
    val nameEn: String,
    val nameAr: String
) {
    fun label(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

object ComplicationCatalog {
    val ALL = listOf(
        Complication("pain", "Pain", "ألم"),
        Complication("bleeding", "Bleeding", "نزيف"),
        Complication("swelling", "Swelling", "تورم"),
        Complication("instrument_fracture", "Instrument fracture", "كسر أداة"),
        Complication("root_fracture", "Root or tooth fracture", "كسر جذر أو سن"),
        Complication("perforation", "Perforation", "ثقب"),
        Complication("nerve_symptoms", "Nerve symptoms", "أعراض عصبية"),
        Complication("allergic_reaction", "Allergic reaction", "تفاعل تحسسي"),
        Complication("other", "Other", "أخرى")
    )
}
