package com.aoclinic.app.feature.patients

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w411dp-h1600dp")
class WorkspaceCanalsSaveTest {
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

    private val tooth = Treatment("t", "p", "endo_rct", scope = FindingScope.TOOTH, teeth = listOf(16), listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u")

    @Test
    fun saveCreatesTodaysSession() {
        val repo = FakeSessionRepo()
        rule.setContent { AOClinicTheme(darkTheme = false) { WorkspaceCanals(tooth, "c", "p", "u", emptyList(), repo) } }
        rule.onNodeWithText("Save", substring = true).assertIsDisplayed().assertHasClickAction().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        assertTrue("writes=" + repo.writes, repo.writes.size == 1)
        assertEquals("t", repo.writes[0].treatmentId)
        assertTrue(repo.writes[0].canalSnapshot.isNotEmpty())
        assertEquals(1, repo.writes[0].sessionNo)
    }

    @Test
    fun saveUpdatesTodaysSession() {
        val repo = FakeSessionRepo()
        val session = TreatmentSession(id = "s1", patientId = "p", treatmentId = "t", teeth = listOf(16), sessionNo = 1, sessionDate = System.currentTimeMillis(), done = "", createdBy = "u")
        rule.setContent { AOClinicTheme(darkTheme = false) { WorkspaceCanals(tooth, "c", "p", "u", listOf(session), repo) } }
        rule.onNodeWithText("Save", substring = true).assertIsDisplayed().assertHasClickAction().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        assertTrue("writes=" + repo.writes, repo.writes.size == 1)
        assertEquals("s1", repo.writes[0].id)
        assertTrue(repo.writes[0].canalSnapshot.isNotEmpty())
    }
}
