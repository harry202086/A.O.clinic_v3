package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.TreatmentRepository
import com.aoclinic.app.domain.repository.TreatmentSyncEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ToothFileTest {
    @get:Rule
    val rule = createComposeRule()

    class FakeTreatmentRepo : TreatmentRepository {
        override val treatments = MutableStateFlow<List<Treatment>>(
            listOf(
                Treatment(
                    id = "t1",
                    patientId = "p1",
                    familyId = "veneer",
                    scope = FindingScope.TOOTH,
                    teeth = listOf(16),
                    listAmount = 100L,
                    finalAmount = 100L,
                    doctorId = "u1",
                    createdBy = "u1"
                )
            )
        )
        override val notes = MutableStateFlow<List<TreatmentNote>>(emptyList())
        override val syncEvents = MutableSharedFlow<TreatmentSyncEvent>()
        override fun observePatient(clinicId: String, patientId: String) {}
        override fun stopObserving() {}
        override fun add(clinicId: String, treatment: Treatment) {}
        override fun start(clinicId: String, treatment: Treatment, byUid: String) {}
        override fun finish(clinicId: String, treatment: Treatment, byUid: String) {}
        override fun cancel(clinicId: String, treatment: Treatment, reason: String, byUid: String) {}
        override fun changePrice(clinicId: String, treatment: Treatment, newFinal: Long, reason: String, byUid: String) {}
        override fun addNote(clinicId: String, note: TreatmentNote) {}
    }

    @Test
    fun showsTreatmentWhenOnTooth() {
        val repo = FakeTreatmentRepo()
        rule.setContent {
            AOClinicTheme(darkTheme = false) {
                ToothFileScreen(
                    tooth = 16,
                    patientName = "John Doe",
                    clinicId = "c1",
                    patientId = "p1",
                    notation = ToothNotation.PALMER,
                    onClose = {},
                    repo = repo
                )
            }
        }
        rule.onNodeWithText("Veneer").assertExists()
    }

    @Test
    fun showsEmptyWhenNoTreatmentOnTooth() {
        val repo = FakeTreatmentRepo()
        rule.setContent {
            AOClinicTheme(darkTheme = false) {
                ToothFileScreen(
                    tooth = 36,
                    patientName = "John Doe",
                    clinicId = "c1",
                    patientId = "p1",
                    notation = ToothNotation.PALMER,
                    onClose = {},
                    repo = repo
                )
            }
        }
        rule.onNodeWithText("Nothing recorded on this tooth yet.").assertExists()
    }
}
