package com.aoclinic.app.domain.model

import com.aoclinic.app.domain.repository.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test

class AddOnlyTest {
    private val log = mutableListOf<String>()
    private val repo = object : TreatmentRepository {
        override val treatments = MutableStateFlow(emptyList<Treatment>())
        override val notes = MutableStateFlow(emptyList<TreatmentNote>())
        override val syncEvents = MutableSharedFlow<TreatmentSyncEvent>()
        override fun observePatient(c: String, p: String) {}; override fun stopObserving() {}
        override fun add(c: String, t: Treatment) { log += "add" }; override fun start(c: String, t: Treatment, u: String) { log += "start" }
        override fun finish(c: String, t: Treatment, u: String) {}; override fun cancel(c: String, t: Treatment, r: String, u: String) {}
        override fun changePrice(c: String, t: Treatment, n: Long, r: String, u: String) {}; override fun addNote(c: String, note: TreatmentNote) {}
    }

    @Test
    fun addOnlyDoesNotStart() {
        val d = PlanItemDraft("exam", emptyMap(), emptyList(), FindingScope.FULL_MOUTH, priceAmount = 50.0, draftState = DraftState.READY)
        val c = TreatmentController(repo, "c", ClinicRole.OWNER, "u", { "t" }, { 1L })
        TreatmentBatch.addAll(listOf(d)) { c.addToPlan("p", it, false) }
        assertEquals(listOf("add"), log)
    }
}
