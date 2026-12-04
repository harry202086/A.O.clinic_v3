package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.domain.model.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class TreatmentsSectionViewTest {
    @get:Rule
    val rule = createComposeRule()
    private fun t(id: String, s: TreatmentStatus) = Treatment(id, "p", "veneer", scope = FindingScope.TOOTH,
        status = s, listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u")
    private fun show(v: TreatmentView) = rule.setContent {
        val l = listOf(t("a", TreatmentStatus.PLANNED), t("b", TreatmentStatus.IN_PROGRESS), t("c", TreatmentStatus.DONE))
        TreatmentsSection(TreatmentScreen.build(l, ClinicRole.OWNER), false, {}, {}, {}, {}, view = v)
    }
    @Test
    fun todayShowsOnlyInProgress() {
        show(TreatmentView.TODAY)
        rule.onNodeWithText("In progress (", substring = true).assertExists()
        rule.onNodeWithText("Planned (", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Done (", substring = true).assertDoesNotExist()
    }
    @Test
    fun planShowsPlannedOnly() {
        show(TreatmentView.PLAN)
        rule.onNodeWithText("Planned (", substring = true).assertExists()
        rule.onNodeWithText("Done (", substring = true).assertDoesNotExist()
        rule.onNodeWithText("In progress (", substring = true).assertDoesNotExist()
    }
    @Test
    fun historyShowsClosedOnly() {
        show(TreatmentView.HISTORY)
        rule.onNodeWithText("Done (", substring = true).assertExists()
        rule.onNodeWithText("Planned (", substring = true).assertDoesNotExist()
        rule.onNodeWithText("In progress (", substring = true).assertDoesNotExist()
    }
}
