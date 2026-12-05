package com.aoclinic.app.domain.model

import com.aoclinic.app.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class CatalogArabicTest {
    private fun has(s: String) = s.any { Character.UnicodeBlock.of(it) == Character.UnicodeBlock.ARABIC } || s in setOf("PMMA", "PFM")

    @Test
    @Config(qualifiers = "ar")
    fun everyLabelHasArabic() {
        val ctx = RuntimeEnvironment.getApplication()
        val ids = PriceCatalog.GROUPS.map { it.nameRes } + PriceCatalog.FAMILIES.map { it.nameRes } +
            PriceCatalog.DIMENSIONS.values.flatMap { listOf(it.labelRes) + it.values.map { v -> v.labelRes } }
        assertEquals(emptyList<String>(), ids.map { ctx.getString(it) }.filter { !has(it) })
    }
}
