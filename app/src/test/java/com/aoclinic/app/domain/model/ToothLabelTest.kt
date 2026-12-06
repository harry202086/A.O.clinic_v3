package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ToothLabelTest {

    @Test
    fun testUpperRightFirstMolarEnglish() {
        val label = ToothLabel.long(16, false)
        assertEquals("Upper Right 1st Molar", label)
    }

    @Test
    fun testLowerLeftCentralIncisorArabic() {
        val label = ToothLabel.long(31, true)
        assertEquals("الفك السفلي، الأيسر، قاطع مركزي", label)
    }

    @Test
    fun testPrimaryUpperRightCentralIncisorEnglish() {
        val label = ToothLabel.long(51, false)
        assertEquals("Upper Right Central Incisor", label)
    }
}
