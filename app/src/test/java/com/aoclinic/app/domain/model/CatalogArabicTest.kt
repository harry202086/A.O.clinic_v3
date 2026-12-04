package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogArabicTest {
    private fun has(b: Bilingual) = b.ar.any { it in '\u0600'..'\u06FF' } || b.ar in setOf("PMMA", "PFM")

    @Test
    fun everyLabelHasArabic() {
        val all = PriceCatalog.GROUPS.map { it.name } + PriceCatalog.FAMILIES.map { it.name } +
            PriceCatalog.DIMENSIONS.values.flatMap { listOf(it.label) + it.values.map { v -> v.label } }
        assertEquals(emptyList<String>(), all.filter { !has(it) }.map { it.en })
    }
}
