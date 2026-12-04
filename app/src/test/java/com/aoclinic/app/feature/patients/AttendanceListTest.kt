package com.aoclinic.app.feature.patients

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.domain.model.*
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class AttendanceListTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun showsDayAndHidesAmountsWhenNotAllowed() {
        val t = Treatment("t", "p", "veneer", scope = FindingScope.TOOTH, teeth = listOf(36), status = TreatmentStatus.DONE, doctorId = "u", createdBy = "u")
        val days = listOf(AttendanceDay(LocalDate.of(2026, 1, 10), listOf(t), 500.0))
        var amounts by mutableStateOf(true)
        rule.setContent { AttendanceList(days, false, amounts) }
        rule.onNodeWithText("Saturday 10 Jan 2026").assertExists()
        rule.onNodeWithText("Veneer", substring = true).assertExists()
        rule.onNodeWithText(": 6", substring = true).assertExists()
        rule.onNodeWithText("Paid: 500 EGP").assertExists()
        amounts = false
        rule.waitForIdle()
        rule.onNodeWithText("Paid", substring = true).assertDoesNotExist()
    }

    @Test
    fun showsComplaintUnderItsDay() {
        val t = Treatment("t", "p", "veneer", scope = FindingScope.TOOTH, teeth = listOf(36), status = TreatmentStatus.DONE, doctorId = "u", createdBy = "u")
        val days = listOf(AttendanceDay(LocalDate.of(2026, 1, 10), listOf(t), 500.0))
        rule.setContent { AttendanceList(days, false, true, complaints = mapOf(LocalDate.of(2026, 1, 10) to "pain on the left")) }
        rule.onNodeWithText("pain on the left", substring = true).assertExists()
        rule.onNodeWithText("Complaint", substring = true).assertExists()
    }
}
