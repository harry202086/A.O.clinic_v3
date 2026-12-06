package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.SessionRepository
import com.aoclinic.app.domain.repository.TreatmentRepository
import com.aoclinic.app.domain.repository.TreatmentSyncEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w411dp-h1600dp")
class EndoWorkspaceStepsTest {
    @get:Rule
    val rule = createComposeRule()

    class FakeSessionRepo : SessionRepository {
        val writes = mutableListOf<TreatmentSession>()
        override val sessions = MutableStateFlow<List<TreatmentSession>>(emptyList())
        override fun observePatient(clinicId: String, patientId: String) {}
        override fun stopObserving() {}
        override fun add(clinicId: String, session: TreatmentSession) { writes += session }
        override fun update(clinicId: String, session: TreatmentSession) { writes += session }
        override fun delete(clinicId: String, patientId: String, sessionId: String) {}
    }

    class FakeTreatmentRepo : TreatmentRepository {
        var finished = false
        override val treatments = MutableStateFlow(emptyList<Treatment>())
        override val notes = MutableStateFlow<List<TreatmentNote>>(emptyList())
        override val syncEvents = MutableSharedFlow<TreatmentSyncEvent>()
        override fun observePatient(clinicId: String, patientId: String) {}
        override fun stopObserving() {}
        override fun add(clinicId: String, treatment: Treatment) {}
        override fun start(clinicId: String, treatment: Treatment, byUid: String) {}
        override fun finish(clinicId: String, treatment: Treatment, byUid: String) { finished = true }
        override fun cancel(clinicId: String, treatment: Treatment, reason: String, byUid: String) {}
        override fun changePrice(clinicId: String, treatment: Treatment, newFinal: Long, reason: String, byUid: String) {}
        override fun addNote(clinicId: String, note: TreatmentNote) {}
    }

    private val tooth = Treatment("t", "p", "endo_rct", scope = FindingScope.TOOTH, teeth = listOf(16), listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u", status = TreatmentStatus.IN_PROGRESS)

    @Test
    fun testSaveVisitAndCompleteAll() {
        val sessionRepo = FakeSessionRepo()
        val treatmentRepo = FakeTreatmentRepo()

        rule.setContent {
            AOClinicTheme(darkTheme = false) {
                WorkspaceCanals(
                    treatment = tooth,
                    clinicId = "c",
                    patientId = "p",
                    uid = "u",
                    sessions = emptyList(),
                    sessionRepo = sessionRepo,
                    treatmentRepo = treatmentRepo
                )
            }
        }

        // Click Access and Cleaning & Shaping chips
        rule.onNodeWithText("Access", substring = true).performClick()
        rule.onNodeWithText("Cleaning", substring = true).performClick()

        // Click Save Visit (2/3)
        rule.onNodeWithText("Save Visit", substring = true).performClick()
        rule.waitForIdle()

        assertTrue(sessionRepo.writes.isNotEmpty())
        assertEquals("true", sessionRepo.writes.last().selections["step_access"])
        assertEquals("true", sessionRepo.writes.last().selections["step_cleaning"])
        assertTrue(!treatmentRepo.finished)

        // Click Complete All
        rule.onNodeWithText("Complete All", substring = true).performClick()
        rule.waitForIdle()

        assertTrue(treatmentRepo.finished)
    }
}
