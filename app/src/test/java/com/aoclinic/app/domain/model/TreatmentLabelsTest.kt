package com.aoclinic.app.domain.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "ar")
class TreatmentLabelsTest {

    @get:Rule
    val rule = createComposeRule()

    private val veneer = Treatment(
        "t", "p", "veneer", mapOf("veneer_material" to "porcelain"),
        FindingScope.TOOTH, doctorId = "u", createdBy = "u"
    )

    private fun capture(block: @Composable () -> String): String {
        var got = ""
        rule.setContent { AOClinicTheme(darkTheme = false) { got = block() } }
        return got
    }

    @Test
    fun familyLabelInArabic() {
        assertEquals("فينير", capture { TreatmentLabels.family("veneer") })
    }

    @Test
    fun unknownFamilyFallsBackToId() {
        assertEquals("zzz", capture { TreatmentLabels.family("zzz") })
    }

    @Test
    fun selectionsInArabic() {
        assertEquals("الخامة: بورسلين", capture { TreatmentLabels.selections(veneer) })
    }

    @Test
    @Config(qualifiers = "en")
    fun selectionsInEnglish() {
        assertEquals("Material: Porcelain", capture { TreatmentLabels.selections(veneer) })
    }
}
