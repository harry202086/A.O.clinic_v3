package com.aoclinic.app.feature.patients

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class WorkspaceCommonSectionsTest {
    @get:Rule
    val rule = createComposeRule()

    @Composable
    private fun Frame(role: ClinicRole) {
        val r = TreatmentScreen.build(listOf(Treatment("t", "p", "endo_rct", scope = FindingScope.TOOTH, teeth = listOf(16), listAmount = 120L, doctorId = "u", createdBy = "u")), role).planned[0]
        WorkspaceContent(r, false, role, ToothNotation.PALMER, {}) { s -> WorkspaceCommonSections(r, false, s, emptyList(), {}) }
    }

    @Test
    fun assistantHasNoPriceChip() {
        rule.setContent { AOClinicTheme(darkTheme = false) { Frame(ClinicRole.ASSISTANT) } }
        rule.onNodeWithText("Price").assertDoesNotExist()
    }
}
