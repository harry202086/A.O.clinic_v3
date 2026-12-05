package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.CanalRepository
import com.aoclinic.app.domain.repository.TreatmentSyncEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.*
import org.junit.Assert.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class CanalSheetTest {
    @get:Rule
    val rule = createComposeRule()

    private val tooth = Treatment("t", "p", "endo_rct", scope = FindingScope.TOOTH, teeth = listOf(16), listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u")

    class FakeCanals : CanalRepository {
        override val canals = MutableStateFlow<List<TreatmentCanals>>(emptyList())
        override val syncEvents = MutableSharedFlow<TreatmentSyncEvent>()
        var saved: TreatmentCanals? = null
        override fun observePatient(clinicId: String, patientId: String) {}
        override fun stopObserving() {}
        override fun save(clinicId: String, canals: TreatmentCanals, byUid: String) { saved = canals }
    }

    @Test
    fun saveSendsCanalsToRepo() {
        val repo = FakeCanals()
        rule.setContent { AOClinicTheme(darkTheme = false) { CanalSheet(tooth, "c", "p", "u", false, {}, repo) } }
        rule.onNodeWithText("Save").performClick()
        assertEquals("t", repo.saved?.treatmentId)
    }
}
