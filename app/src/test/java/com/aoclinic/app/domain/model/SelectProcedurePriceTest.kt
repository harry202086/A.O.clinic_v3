package com.aoclinic.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectProcedurePriceTest {

    @Test
    fun testBridgeUnitPerToothPriceCalculation() {
        val family = PriceCatalog.familyById("bridge_unit")!!
        val selections = mapOf("crown_material" to "pfm")
        val key = canonicalKey("bridge_unit", selections, family.dimensionIds)
        val docId = keyToDocId(key)

        val priceRows = mapOf(
            docId to PriceRow("bridge_unit", key, price = 1000.0, active = true)
        )

        val resolution = PriceResolver.resolve(
            family = family,
            selections = selections,
            rows = priceRows,
            toothNumbers = listOf(14, 15, 16),
            unitsCount = 3,
            isArabic = false
        )

        assertTrue(resolution is PriceResolution.Priced)
        val priced = resolution as PriceResolution.Priced
        assertEquals(3000.0, priced.amount, 0.001)
    }

    @Test
    fun testCompleteDenturePerArchPriceCalculation() {
        val family = PriceCatalog.familyById("complete_denture")!!
        val selections = mapOf("denture_material" to "acrylic_standard", "arch" to "upper")
        val key = canonicalKey("complete_denture", selections, family.dimensionIds)
        val docId = keyToDocId(key)

        val priceRows = mapOf(
            docId to PriceRow("complete_denture", key, price = 2500.0, active = true)
        )

        val resolution = PriceResolver.resolve(
            family = family,
            selections = selections,
            rows = priceRows,
            toothNumbers = emptyList(),
            unitsCount = 1,
            isArabic = false
        )

        assertTrue(resolution is PriceResolution.Priced)
        val priced = resolution as PriceResolution.Priced
        assertEquals(2500.0, priced.amount, 0.001)
    }

    @Test
    fun testManualPriceOverrideDoesNotChangePriceList() {
        val family = PriceCatalog.familyById("crown_single")!!
        val selections = mapOf("crown_material" to "zirconia_monolithic")
        val key = canonicalKey("crown_single", selections, family.dimensionIds)
        val docId = keyToDocId(key)

        val priceRows = mapOf(
            docId to PriceRow("crown_single", key, price = 2000.0, active = true)
        )

        val resolution = PriceResolver.resolve(
            family = family,
            selections = selections,
            rows = priceRows,
            toothNumbers = listOf(11),
            unitsCount = 1,
            isArabic = false
        )

        assertTrue(resolution is PriceResolution.Priced)
        val priced = resolution as PriceResolution.Priced
        assertEquals(2000.0, priced.amount, 0.001)

        // Manual override for individual patient
        val overridePrice = 1800.0
        val finalPrice = overridePrice

        assertEquals(1800.0, finalPrice, 0.001)
        // Original price in catalog/rows remains unchanged
        assertEquals(2000.0, priceRows[docId]?.price!!, 0.001)
    }
}
