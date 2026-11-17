package com.aoclinic.app.domain.model

data class ProcedureKey(
    val familyId: String,
    val sortedTeeth: List<Int>,
    val scope: FindingScope,
    val arch: String? = null,
    val quadrant: Int? = null
) {
    companion object {
        fun create(
            familyId: String,
            teeth: List<Int>,
            scope: FindingScope,
            arch: String? = null,
            quadrant: Int? = null
        ): ProcedureKey {
            val distinctSortedTeeth = teeth.distinct().sorted()
            return if (distinctSortedTeeth.isNotEmpty()) {
                ProcedureKey(
                    familyId = familyId,
                    sortedTeeth = distinctSortedTeeth,
                    scope = FindingScope.TOOTH,
                    arch = null,
                    quadrant = null
                )
            } else {
                ProcedureKey(
                    familyId = familyId,
                    sortedTeeth = emptyList(),
                    scope = scope,
                    arch = arch,
                    quadrant = quadrant
                )
            }
        }

        fun fromProcedure(procedure: Procedure): ProcedureKey {
            return create(
                familyId = procedure.familyId,
                teeth = procedure.teeth,
                scope = procedure.scope,
                arch = procedure.arch,
                quadrant = procedure.quadrant
            )
        }

        fun fromPlanItem(item: PlanItem): ProcedureKey {
            return create(
                familyId = item.familyId,
                teeth = item.teeth,
                scope = item.scope,
                arch = item.arch,
                quadrant = item.quadrant
            )
        }

        fun fromPlanItemDraft(draft: PlanItemDraft): ProcedureKey {
            return create(
                familyId = draft.familyId,
                teeth = draft.teeth,
                scope = draft.scope,
                arch = draft.arch,
                quadrant = draft.quadrant
            )
        }
    }
}

sealed class StartGateCheck {
    object Allowed : StartGateCheck()
    data class AlreadyOpen(val existingProcedureId: String?) : StartGateCheck()
}

object StartGate {
    fun check(
        procedures: List<Procedure>,
        inFlightKeys: Set<ProcedureKey>,
        key: ProcedureKey
    ): StartGateCheck {
        if (key in inFlightKeys) {
            return StartGateCheck.AlreadyOpen(null)
        }

        val openProc = procedures.firstOrNull { proc ->
            (proc.status == ProcedureStatus.IN_PROGRESS || proc.status == ProcedureStatus.ON_HOLD) &&
                ProcedureKey.fromProcedure(proc) == key
        }

        return if (openProc != null) {
            StartGateCheck.AlreadyOpen(openProc.id)
        } else {
            StartGateCheck.Allowed
        }
    }
}
