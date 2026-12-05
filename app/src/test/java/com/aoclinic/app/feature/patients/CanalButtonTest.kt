package com.aoclinic.app.feature.patients

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.*
import org.junit.*
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class CanalButtonTest {
    @get:Rule
    val rule = createComposeRule()

    @Composable
    private fun Card(familyId: String, onCanals: () -> Unit) = TreatmentRowCard(
        TreatmentScreen.build(listOf(Treatment("t", "p", familyId, scope = FindingScope.TOOTH, teeth = listOf(16), listAmount = 100L, finalAmount = 100L, doctorId = "u", createdBy = "u")), ClinicRole.OWNER).planned[0],
        false, {}, {}, {}, {}, onCanals = onCanals
    )

    @Test
    fun endoRowOpensCanals() {
        var opened = false
        rule.setContent { AOClinicTheme(darkTheme = false) { Card("endo_rct") { opened = true } } }
        rule.onNodeWithText("Canals").performClick()
        assertTrue(opened)
    }

    @Test
    fun fillingRowHasNoCanalsButton() {
        rule.setContent { AOClinicTheme(darkTheme = false) { Card("filling_direct") {} } }
        rule.onNodeWithText("Canals").assertDoesNotExist()
    }
}
