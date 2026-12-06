package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.Treatment
import com.aoclinic.app.domain.model.TreatmentNote
import com.aoclinic.app.domain.model.TreatmentSession
import com.aoclinic.app.domain.repository.SessionRepository
import com.aoclinic.app.domain.repository.TreatmentRepository
import com.aoclinic.app.domain.repository.TreatmentSyncEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class TreatmentsPanelTest {

    @get:Rule
    val rule = createComposeRule()

    private class Fake(list: List<Treatment>) : TreatmentRepository {
        val log = mutableListOf<String>()
        override val treatments = MutableStateFlow(list)
        override val notes = MutableStateFlow<List<TreatmentNote>>(emptyList())
        override val syncEvents = MutableSharedFlow<TreatmentSyncEvent>()
        override fun observePatient(c: String, p: String) { log += "open" }
        override fun stopObserving() {}
        override fun add(c: String, t: Treatment) {}
        override fun start(c: String, t: Treatment, u: String) { log += "start" }
        override fun finish(c: String, t: Treatment, u: String) {}
        override fun cancel(c: String, t: Treatment, r: String, u: String) {}
        override fun changePrice(c: String, t: Treatment, n: Long, r: String, u: String) {}
        override fun addNote(c: String, note: TreatmentNote) {}
    }

    private class FakeSessions : SessionRepository {
        override val sessions = MutableStateFlow<List<TreatmentSession>>(emptyList())
        override fun observePatient(clinicId: String, patientId: String) {}
        override fun stopObserving() {}
        override fun add(clinicId: String, session: TreatmentSession) {}
        override fun update(clinicId: String, session: TreatmentSession) {}
        override fun delete(clinicId: String, patientId: String, sessionId: String) {}
    }

    private fun show(f: Fake) = rule.setContent {
        TreatmentsPanel("c", "p", ClinicRole.OWNER, "u", false, {}, repo = f, sessionsRepo = FakeSessions())
    }

    @Test
    fun emptyShowsNothing() {
        val f = Fake(emptyList())
        show(f)
        rule.onNodeWithText("Start").assertDoesNotExist()
        assertEquals(listOf("open"), f.log)
    }

    @Test
    fun startReachesRepository() {
        val t = Treatment("t", "p", "veneer", scope = FindingScope.TOOTH, listAmount = 100L,
            finalAmount = 100L, doctorId = "u", createdBy = "u")
        val f = Fake(listOf(t))
        show(f)
        rule.onNodeWithText("Veneer").assertIsDisplayed()
        rule.onNodeWithText("Start").performClick()
        assertEquals(listOf("open", "start"), f.log)
    }
}
