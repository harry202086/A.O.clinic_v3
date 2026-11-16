package com.aoclinic.app.domain.model

object DuplicateProcedureGuard {
    fun find(
        procedures: List<Procedure>,
        familyId: String,
        teeth: List<Int>,
        scope: FindingScope
    ): Procedure? {
        val sortedTeeth = teeth.sorted()
        return procedures.firstOrNull { proc ->
            (proc.status == ProcedureStatus.IN_PROGRESS || proc.status == ProcedureStatus.ON_HOLD) &&
                proc.familyId == familyId &&
                proc.scope == scope &&
                proc.teeth.sorted() == sortedTeeth
        }
    }
}
