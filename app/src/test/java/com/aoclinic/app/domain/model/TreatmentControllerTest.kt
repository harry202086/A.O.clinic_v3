package com.aoclinic.app.domain.model

import com.aoclinic.app.domain.repository.TreatmentRepository
import com.aoclinic.app.domain.repository.TreatmentSyncEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test

class TreatmentControllerTest {

    private class Fake : TreatmentRepository {
        val log = mutableListOf<String>()
        override val treatments = MutableStateFlow<List<Treatment>>(emptyList())
        override val notes = MutableStateFlow<List<TreatmentNote>>(emptyList())
        override val syncEvents = MutableSharedFlow<TreatmentSyncEvent>()
        override fun observePatient(clinicId: String, patientId: String) {}
        override fun stopObserving() {}
        override fun add(clinicId: String, treatment: Treatment) { log += "add" }
        override fun start(clinicId: String, treatment: Treatment, byUid: String) { log += "start" }
        override fun finish(clinicId: String, treatment: Treatment, byUid: String) { log += "finish" }
        override fun cancel(clinicId: String, treatment: Treatment, reason: String, byUid: String) { log += "cancel" }
        override fun changePrice(clinicId: String, treatment: Treatment, newFinal: Long, reason: String, byUid: String) { log += "price" }
        override fun addNote(clinicId: String, note: TreatmentNote) {}
    }

    private fun t(s: TreatmentStatus) = Treatment(
        id = "t", patientId = "p", familyId = "exam", scope = FindingScope.TOOTH,
        status = s, listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u"
    )

    private fun c(f: Fake, role: ClinicRole) = TreatmentController(f, "c", role, "u", { "id1" }, { 1L })

    private val draft = PlanItemDraft("exam", emptyMap(), emptyList(), FindingScope.FULL_MOUTH,
        priceAmount = 100.0, draftState = DraftState.READY)

    @Test
    fun addAndStartNow() {
        val f = Fake()
        c(f, ClinicRole.OWNER).addToPlan("p", draft, startNow = true)
        assertEquals(listOf("add", "start"), f.log)
    }

    @Test
    fun lifecycleGuards() {
        val f = Fake()
        val o = c(f, ClinicRole.OWNER)
        assertEquals(ActionResult.NOT_ALLOWED, o.finish(t(TreatmentStatus.PLANNED)))
        assertEquals(ActionResult.INVALID, o.cancel(t(TreatmentStatus.PLANNED), " "))
        assertEquals(ActionResult.OK, o.cancel(t(TreatmentStatus.PLANNED), "x"))
        assertEquals(listOf("cancel"), f.log)
    }

    @Test
    fun priceChangeIsOwnerOnlyWithReason() {
        val f = Fake()
        val p = t(TreatmentStatus.PLANNED)
        assertEquals(ActionResult.NOT_ALLOWED, c(f, ClinicRole.ASSISTANT).changePrice(p, 90L, "r"))
        assertEquals(ActionResult.OK, c(f, ClinicRole.OWNER).changePrice(p, 90L, "r"))
        assertEquals(listOf("price"), f.log)
    }
}
