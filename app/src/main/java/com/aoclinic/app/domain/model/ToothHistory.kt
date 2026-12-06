package com.aoclinic.app.domain.model

enum class HistoryKind {
    FINDING,
    TREATMENT
}

data class HistoryLine(
    val kind: HistoryKind,
    val typeOrFamilyId: String,
    val status: Any,
    val dateMs: Long
)

object ToothHistory {
    fun build(tooth: Int, findings: List<Finding>, treatments: List<Treatment>): List<HistoryLine> {
        val fLines = findings.filter { tooth in it.teeth && it.status != FindingStatus.CANCELLED }.map { f ->
            HistoryLine(
                kind = HistoryKind.FINDING,
                typeOrFamilyId = f.typeId,
                status = f.status,
                dateMs = f.examDate
            )
        }

        val tLines = treatments.filter { tooth in it.teeth && it.status != TreatmentStatus.CANCELLED }.map { t ->
            val date = t.doneAt ?: t.startedAt ?: t.createdAt
            HistoryLine(
                kind = HistoryKind.TREATMENT,
                typeOrFamilyId = t.familyId,
                status = t.status,
                dateMs = date
            )
        }

        return (fLines + tLines).sortedByDescending { it.dateMs }
    }
}
