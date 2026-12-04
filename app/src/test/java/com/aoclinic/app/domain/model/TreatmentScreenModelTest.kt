package com.aoclinic.app.domain.model

import com.aoclinic.app.domain.repository.TreatmentRepository
import com.aoclinic.app.domain.repository.TreatmentSyncEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test

class TreatmentScreenModelTest {

    private class Fake(list: List<Treatment>) : TreatmentRepository {
        val log = mutableListOf<String>()
        override val treatments = MutableStateFlow(list)
        override val notes = MutableStateFlow<List<TreatmentNote>>(emptyList())
        override val syncEvents = MutableSharedFlow<TreatmentSyncEvent>()
        override fun observePatient(c: String, p: String) {}
        override fun stopObserving() {}
        override fun add(c: String, t: Treatment) {}
        override fun start(c: String, t: Treatment, u: String) { log += "start" + t.id }
        override fun finish(c: String, t: Treatment, u: String) {}
        override fun cancel(c: String, t: Treatment, r: String, u: String) {}
        override fun changePrice(c: String, t: Treatment, n: Long, r: String, u: String) {}
        override fun addNote(c: String, note: TreatmentNote) {}
    }

    private fun t(id: String) = Treatment(id, "p", "exam", scope = FindingScope.TOOTH,
        listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u")
    private fun model(f: Fake): TreatmentScreenModel {
        val c = TreatmentController(f, "c", ClinicRole.OWNER, "u", { "i" }, { 1L })
        return TreatmentScreenModel(f, c, ClinicRole.OWNER, "c")
    }

    @Test
    fun byId() {
        val f = Fake(listOf(t("a")))
        val m = model(f)
        assertEquals(ActionResult.OK, m.start("a"))
        assertEquals(ActionResult.NOT_ALLOWED, m.start("zzz"))
        assertEquals(listOf("starta"), f.log)
    }

    @Test
    fun followsRepo() {
        val f = Fake(emptyList())
        val m = model(f)
        f.treatments.value = listOf(t("a"), t("b"))
        assertEquals(200L, m.state().plannedTotal)
    }
}
