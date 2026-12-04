package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class TreatmentRowCardCurrencyTest {
    @get:Rule
    val rule = createComposeRule()
    private val row = TreatmentScreen.build(listOf(Treatment("t", "p", "veneer", scope = FindingScope.TOOTH, teeth = listOf(36),
        listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u")), ClinicRole.OWNER).planned[0]

    private fun show(ar: Boolean) = rule.setContent { AOClinicTheme(darkTheme = false) { TreatmentRowCard(row, ar, {}, {}, {}, {}) } }

    @Test
    fun englishShowsEgpAndNotation() {
        show(false)
        rule.onNodeWithText("100 EGP").assertExists()
        rule.onNodeWithText("36", substring = true).assertDoesNotExist()
    }
    @Test
    fun arabicShowsPounds() {
        show(true)
        rule.onNodeWithText("100 ج.م").assertExists()
    }
}
