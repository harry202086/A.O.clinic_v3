package com.aoclinic.app.domain.model

data class TreatmentRow(
    val treatment: Treatment,
    val section: ClinicalSection,
    val amount: Long?,
    val canStart: Boolean,
    val canFinish: Boolean,
    val canCancel: Boolean,
    val canOverride: Boolean
)

data class TreatmentScreenState(
    val planned: List<TreatmentRow>,
    val inProgress: List<TreatmentRow>,
    val done: List<TreatmentRow>,
    val cancelled: List<TreatmentRow>,
    val plannedTotal: Long?,
    val doneTotal: Long?
)

object TreatmentScreen {
    fun build(list: List<Treatment>, role: ClinicRole): TreatmentScreenState {
        val owner = role == ClinicRole.OWNER
        val rows = list.sortedBy { it.createdAt }.map {
            TreatmentRow(
                it, SpecialtyCatalog.sectionOf(it.familyId), if (owner) it.effectiveAmount else null,
                owner && TreatmentRules.canStart(it.status), owner && TreatmentRules.canFinish(it.status),
                owner && TreatmentRules.canCancel(it.status), TreatmentRules.canOverride(role, it.status)
            )
        }
        fun of(s: TreatmentStatus) = rows.filter { it.treatment.status == s }
        fun sum(r: List<TreatmentRow>) = if (owner) r.sumOf { it.amount ?: 0L } else null
        return TreatmentScreenState(
            of(TreatmentStatus.PLANNED), of(TreatmentStatus.IN_PROGRESS), of(TreatmentStatus.DONE),
            of(TreatmentStatus.CANCELLED), sum(of(TreatmentStatus.PLANNED)), sum(of(TreatmentStatus.DONE))
        )
    }
}
