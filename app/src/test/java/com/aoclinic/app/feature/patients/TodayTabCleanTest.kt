package com.aoclinic.app.feature.patients

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.ToothNotation
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class TodayTabCleanTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun showsBalanceWithoutOldCards() {
        val c = ApplicationProvider.getApplicationContext<Context>()
        rule.setContent {
            AOClinicTheme(darkTheme = false) {
                TodayTab(null, emptyList(), emptyList(), emptyList(), emptyList(), 0.0, ClinicRole.OWNER, ToothNotation.PALMER,
                    false, {}, {}, {}, {}, {}, {}, {})
            }
        }
        rule.onNodeWithText(c.getString(R.string.balance_settled)).assertExists()
        rule.onNodeWithText(c.getString(R.string.today_start_from_plan)).assertExists()
        rule.onNodeWithText(c.getString(R.string.today_work), substring = true).assertDoesNotExist()
        rule.onNodeWithText(c.getString(R.string.handover_button)).assertDoesNotExist()
    }
}
