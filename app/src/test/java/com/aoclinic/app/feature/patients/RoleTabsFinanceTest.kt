package com.aoclinic.app.feature.patients

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.LedgerEntry
import com.aoclinic.app.domain.model.LedgerType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class RoleTabsFinanceTest {
    @get:Rule
    val rule = createComposeRule()

    private val entries = listOf(
        LedgerEntry(id = "c1", patientId = "p", type = LedgerType.CHARGE, amount = 1000.0, description = "Veneer", createdAt = 1L),
        LedgerEntry(id = "y1", patientId = "p", type = LedgerType.PAYMENT, amount = 400.0, createdAt = 2L)
    )

    @Test
    fun roleRules() {
        val all = listOf("a" to 0, "b" to 2, "c" to 1, "d" to 3, "e" to 4)
        assertEquals(0, defaultTabFor(ClinicRole.OWNER))
        assertEquals(3, defaultTabFor(ClinicRole.ASSISTANT))
        assertEquals(listOf(3, 4), visibleTabs(ClinicRole.ASSISTANT, all).map { it.second })
        assertEquals(listOf(0, 2, 1, 3, 4), visibleTabs(ClinicRole.OWNER, all).map { it.second })
    }

    @Test
    fun assistantFinanceHidesChargesAndDiscounts() {
        val c = ApplicationProvider.getApplicationContext<Context>()
        rule.setContent { AOClinicTheme(darkTheme = false) { FinanceTab(entries, 0.0, ClinicRole.ASSISTANT, false, {}, {}, {}) } }
        rule.onNodeWithText("600 EGP").assertExists()
        rule.onNodeWithText(c.getString(R.string.finance_paid)).assertExists()
        rule.onNodeWithText(c.getString(R.string.ledger_payment)).assertExists()
        rule.onNodeWithText(c.getString(R.string.finance_charged)).assertDoesNotExist()
        rule.onNodeWithText(c.getString(R.string.ledger_charge)).assertDoesNotExist()
        rule.onNodeWithText("Veneer", substring = true).assertDoesNotExist()
    }

    @Test
    fun ownerFinanceStillShowsCharges() {
        val c = ApplicationProvider.getApplicationContext<Context>()
        rule.setContent { AOClinicTheme(darkTheme = false) { FinanceTab(entries, 0.0, ClinicRole.OWNER, false, {}, {}, {}) } }
        rule.onNodeWithText(c.getString(R.string.finance_charged)).assertExists()
        rule.onNodeWithText(c.getString(R.string.ledger_charge)).assertExists()
        rule.onNodeWithText("Veneer", substring = true).assertExists()
    }
}
