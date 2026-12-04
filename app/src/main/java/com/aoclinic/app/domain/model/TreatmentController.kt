package com.aoclinic.app.domain.model

import com.aoclinic.app.domain.repository.TreatmentRepository

enum class ActionResult { OK, NOT_ALLOWED, INVALID }

class TreatmentController(
    private val repo: TreatmentRepository,
    private val clinicId: String,
    private val role: ClinicRole,
    private val uid: String,
    private val newId: () -> String,
    private val clock: () -> Long
) {
    fun addToPlan(patientId: String, d: PlanItemDraft, startNow: Boolean = false): DraftResult {
        val r = TreatmentFactory.fromDraft(d, newId(), patientId, uid, uid, clock())
        if (r is DraftResult.Ok) {
            repo.add(clinicId, r.treatment)
            if (startNow) repo.start(clinicId, r.treatment, uid)
        }
        return r
    }

    fun start(t: Treatment): ActionResult =
        if (!TreatmentRules.canStart(t.status)) ActionResult.NOT_ALLOWED
        else { repo.start(clinicId, t, uid); ActionResult.OK }

    fun finish(t: Treatment): ActionResult =
        if (!TreatmentRules.canFinish(t.status)) ActionResult.NOT_ALLOWED
        else { repo.finish(clinicId, t, uid); ActionResult.OK }

    fun cancel(t: Treatment, reason: String): ActionResult = when {
        !TreatmentRules.canCancel(t.status) -> ActionResult.NOT_ALLOWED
        reason.isBlank() -> ActionResult.INVALID
        else -> { repo.cancel(clinicId, t, reason, uid); ActionResult.OK }
    }

    fun changePrice(t: Treatment, newFinal: Long, reason: String): ActionResult = when {
        !TreatmentRules.canOverride(role, t.status) -> ActionResult.NOT_ALLOWED
        TreatmentRules.checkOverride(t.listAmount, newFinal, reason) != OverrideCheck.OK -> ActionResult.INVALID
        else -> { repo.changePrice(clinicId, t, newFinal, reason, uid); ActionResult.OK }
    }
}
