package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class PriceChangeDialogTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun confirmNeedsReasonThenReturnsValues() {
        var got: Pair<Long, String>? = null
        rule.setContent {
            PriceChangeDialog(100L, 100L, false, {}, { p, r -> got = p to r })
        }
        rule.onNodeWithText("Confirm").assertIsNotEnabled()
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("promo")
        rule.onNodeWithText("Confirm").assertIsEnabled().performClick()
        assertEquals(100L to "promo", got)
    }
}
