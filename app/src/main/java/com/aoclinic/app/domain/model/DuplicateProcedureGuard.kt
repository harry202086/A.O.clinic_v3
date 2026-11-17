package com.aoclinic.app.domain.model

object DuplicateProcedureGuard {
    fun find(
        procedures: List<Procedure>,
        familyId: String,
        teeth: List<Int>,
        scope: FindingScope,
        arch: String? = null,
        quadrant: Int? = null
    ): Procedure? {
        val key = ProcedureKey.create(familyId, teeth, scope, arch, quadrant)
        return procedures.firstOrNull { proc ->
            (proc.status == ProcedureStatus.IN_PROGRESS || proc.status == ProcedureStatus.ON_HOLD) &&
                ProcedureKey.fromProcedure(proc) == key
        }
    }
}
