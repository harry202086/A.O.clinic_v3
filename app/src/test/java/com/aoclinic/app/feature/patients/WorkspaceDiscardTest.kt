package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class WorkspaceDiscardTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun bothButtonsCallBack() {
        var discarded = 0
        var kept = 0
        rule.setContent { AOClinicTheme(darkTheme = false) { DiscardConfirm({ discarded++ }, { kept++ }) } }
        rule.onNodeWithText("Discard").performClick()
        rule.onNodeWithText("Keep editing").performClick()
        assertEquals(1, discarded)
        assertEquals(1, kept)
    }
}
