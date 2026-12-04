package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aoclinic.app.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class FindingsCardPlanTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun tapToothFindingOpensPlan() {
        val got = mutableListOf<String>()
        val f = Finding("a", "p", FindingScope.TOOTH, listOf(11), typeId = "zz_a", recordedBy = "u")
        rule.setContent {
            FindingsCard(findings = listOf(f), effectiveRole = ClinicRole.OWNER, notation = ToothNotation.PALMER,
                isArabic = false, onSelectTooth = {}, onUpdateNote = { _, _ -> }, onResolveFinding = { _, _ -> },
                onCancelFinding = {}, onPlanFinding = { got += it.id })
        }
        rule.onNodeWithText("zz_a").performClick()
        assertEquals(listOf("a"), got)
    }
}
