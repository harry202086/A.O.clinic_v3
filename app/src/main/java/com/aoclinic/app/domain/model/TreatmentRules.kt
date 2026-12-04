package com.aoclinic.app.domain.model

object TreatmentRules {
    fun canStart(s: TreatmentStatus) = s == TreatmentStatus.PLANNED
    fun canFinish(s: TreatmentStatus) = s == TreatmentStatus.IN_PROGRESS
    fun canCancel(s: TreatmentStatus) = s == TreatmentStatus.PLANNED || s == TreatmentStatus.IN_PROGRESS
    fun canOverride(role: ClinicRole, s: TreatmentStatus) = role == ClinicRole.OWNER && canCancel(s)
    fun canWriteNote(role: ClinicRole) = role == ClinicRole.OWNER

    fun overrideCap(listAmount: Long?): Long =
        if (listAmount != null && listAmount > 0) listAmount * 10 else 1_000_000L

    fun checkOverride(listAmount: Long?, newFinal: Long, reason: String?): OverrideCheck = when {
        reason.isNullOrBlank() -> OverrideCheck.REASON_REQUIRED
        newFinal < 0 -> OverrideCheck.NEGATIVE
        newFinal > overrideCap(listAmount) -> OverrideCheck.TOO_HIGH
        else -> OverrideCheck.OK
    }

    fun adjustmentDelta(oldFinal: Long, newFinal: Long): Long = newFinal - oldFinal
}
