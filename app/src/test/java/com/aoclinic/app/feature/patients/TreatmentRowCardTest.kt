package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.Treatment
import com.aoclinic.app.domain.model.TreatmentScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class TreatmentRowCardTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun showsNameAndStartWorks() {
        val t = Treatment("t", "p", "veneer", scope = FindingScope.TOOTH, listAmount = 100L,
            finalAmount = 100L, doctorId = "u", createdBy = "u")
        val row = TreatmentScreen.build(listOf(t), ClinicRole.OWNER).planned[0]
        var started = false
        rule.setContent {
            AOClinicTheme(darkTheme = false) { TreatmentRowCard(row, false, { started = true }, {}, {}, {}) }
        }
        rule.onNodeWithText("Veneer").assertIsDisplayed()
        rule.onNodeWithText("Start").performClick()
        assertTrue(started)
    }
}
