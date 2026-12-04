package com.aoclinic.app.domain.model

import com.aoclinic.app.domain.repository.TreatmentRepository

class TreatmentScreenModel(
    private val repo: TreatmentRepository,
    private val controller: TreatmentController,
    private val role: ClinicRole,
    private val clinicId: String
) {
    fun open(patientId: String) = repo.observePatient(clinicId, patientId)
    fun close() = repo.stopObserving()
    fun state() = TreatmentScreen.build(repo.treatments.value, role)
    private fun with(id: String, f: (Treatment) -> ActionResult) =
        repo.treatments.value.firstOrNull { it.id == id }?.let(f) ?: ActionResult.NOT_ALLOWED
    fun start(id: String) = with(id) { controller.start(it) }
    fun finish(id: String) = with(id) { controller.finish(it) }
    fun cancel(id: String, reason: String) = with(id) { controller.cancel(it, reason) }
    fun changePrice(id: String, newFinal: Long, reason: String) =
        with(id) { controller.changePrice(it, newFinal, reason) }
}
