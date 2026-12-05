package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class WorkspaceSessionsTest {
    @get:Rule
    val rule = createComposeRule()

    class FakeSessionRepo : SessionRepository {
        override val sessions = MutableStateFlow<List<TreatmentSession>>(emptyList())
        override fun observePatient(clinicId: String, patientId: String) {}
        override fun stopObserving() {}
        override fun add(clinicId: String, session: TreatmentSession) {}
        override fun update(clinicId: String, session: TreatmentSession) {
            sessions.value = sessions.value.map { if (it.id == session.id) session else it }
        }
        override fun delete(clinicId: String, patientId: String, sessionId: String) {
            sessions.value = sessions.value.filter { it.id != sessionId }
        }
    }

    @Test
    fun showsSessionsAndHistory() {
        val sessionRepo = FakeSessionRepo()
        val sessionsList = listOf(
            TreatmentSession(
                id = "s1",
                patientId = "p1",
                treatmentId = "t1",
                sessionNo = 1,
                sessionDate = 1000L,
                done = "First step done",
                createdBy = "u1"
            ),
            TreatmentSession(
                id = "s2",
                patientId = "p1",
                treatmentId = "t1",
                sessionNo = 2,
                sessionDate = 2000L,
                done = "Second step done",
                createdBy = "u1"
            )
        )
        sessionRepo.sessions.value = sessionsList
        val t1 = Treatment("t1", "p1", "veneer", scope = FindingScope.TOOTH, teeth = listOf(16), listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u")
        val row = TreatmentScreen.build(listOf(t1), ClinicRole.OWNER).planned[0]

        rule.setContent {
            AOClinicTheme(darkTheme = false) {
                WorkspaceSessions(
                    row = row,
                    clinicId = "c1",
                    patientId = "p1",
                    uid = "u1",
                    sessions = sessionsList,
                    sessionRepo = sessionRepo
                )
            }
        }
        rule.onNodeWithText("First step done", substring = true).assertExists()
        rule.onNodeWithText("Second step done", substring = true).assertExists()
    }

    @Test
    fun historyShowsRelatedTreatment() {
        val t1 = Treatment("t1", "p1", "veneer", scope = FindingScope.TOOTH, teeth = listOf(16), listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u")
        val t2 = Treatment("t2", "p1", "crown_single", scope = FindingScope.TOOTH, teeth = listOf(16), listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u")
        val row = TreatmentScreen.build(listOf(t1), ClinicRole.OWNER).planned[0]
        rule.setContent { AOClinicTheme(darkTheme = false) { WorkspaceHistory(row = row, allTreatments = listOf(t1, t2), sessions = emptyList(), notation = ToothNotation.PALMER) } }
        rule.onNodeWithText("Single crown").assertExists()
    }

    @Test
    fun editsSession() {
        val sessionRepo = FakeSessionRepo()
        val sessionsList = listOf(
            TreatmentSession(
                id = "s1",
                patientId = "p1",
                treatmentId = "t1",
                sessionNo = 1,
                sessionDate = 1000L,
                done = "First step done",
                createdBy = "u1"
            )
        )
        sessionRepo.sessions.value = sessionsList
        val t1 = Treatment("t1", "p1", "veneer", scope = FindingScope.TOOTH, teeth = listOf(16), listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u")
        val row = TreatmentScreen.build(listOf(t1), ClinicRole.OWNER).planned[0]

        rule.setContent {
            AOClinicTheme(darkTheme = false) {
                WorkspaceSessions(
                    row = row,
                    clinicId = "c1",
                    patientId = "p1",
                    uid = "u1",
                    sessions = sessionsList,
                    sessionRepo = sessionRepo
                )
            }
        }
        rule.onNodeWithText("Edit").performClick()
        rule.onNodeWithText("First step done").assertExists()
    }

    @Test
    fun opensAddSessionSheetAndShowsCanalName() {
        val sessionRepo = FakeSessionRepo()
        val t1 = Treatment("t1", "p1", "endo_rct", scope = FindingScope.TOOTH, teeth = listOf(16), listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u")
        val row = TreatmentScreen.build(listOf(t1), ClinicRole.OWNER).planned[0]

        rule.setContent {
            AOClinicTheme(darkTheme = false) {
                WorkspaceSessions(
                    row = row,
                    clinicId = "c1",
                    patientId = "p1",
                    uid = "u1",
                    sessions = emptyList(),
                    sessionRepo = sessionRepo
                )
            }
        }
        rule.onNodeWithText("New session").performClick()
        rule.onNodeWithText("MB").assertExists()
    }
}
