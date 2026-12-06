package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.*
import kotlinx.coroutines.flow.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class TreatmentsPanelEmptyTest {
    @get:Rule
    val rule = createComposeRule()
    private val repo = object : TreatmentRepository {
        override val treatments = MutableStateFlow(emptyList<Treatment>())
        override val notes = MutableStateFlow(emptyList<TreatmentNote>())
        override val syncEvents = MutableSharedFlow<TreatmentSyncEvent>()
        override fun observePatient(c: String, p: String) {}; override fun stopObserving() {}
        override fun add(c: String, t: Treatment) {}; override fun start(c: String, t: Treatment, u: String) {}
        override fun finish(c: String, t: Treatment, u: String) {}; override fun cancel(c: String, t: Treatment, r: String, u: String) {}
        override fun changePrice(c: String, t: Treatment, n: Long, r: String, u: String) {}; override fun addNote(c: String, note: TreatmentNote) {}
    }
    private val sessionsRepo = object : SessionRepository {
        override val sessions = MutableStateFlow(emptyList<TreatmentSession>())
        override fun observePatient(c: String, p: String) {}
        override fun stopObserving() {}
        override fun add(c: String, session: TreatmentSession) {}
        override fun update(c: String, session: TreatmentSession) {}
        override fun delete(clinicId: String, patientId: String, sessionId: String) {}
    }
    @Test
    fun hintShownWhenAsked() {
        rule.setContent { TreatmentsPanel("c", "p", ClinicRole.OWNER, "u", false, {}, repo = repo, sessionsRepo = sessionsRepo, showEmpty = true) }
        rule.onNodeWithText("No treatments yet", substring = true).assertIsDisplayed()
    }
    @Test
    fun hiddenByDefault() {
        rule.setContent { TreatmentsPanel("c", "p", ClinicRole.OWNER, "u", false, {}, repo = repo, sessionsRepo = sessionsRepo) }
        rule.onNodeWithText("No treatments yet", substring = true).assertDoesNotExist()
    }
}
