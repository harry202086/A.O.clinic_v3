package com.aoclinic.app.domain.model

object PriceResolver {

    fun resolve(
        family: PriceFamily,
        selections: Map<String, String>,
        rows: Map<String, PriceRow>,
        toothNumbers: List<Int> = emptyList(),
        unitsCount: Int = 1,
        isArabic: Boolean = false
    ): PriceResolution {
        val effectiveSelections = selections.toMutableMap()

        val toothDimId = family.dimensionIds.firstOrNull { it.startsWith("tooth") }
        if (toothDimId != null && !effectiveSelections.containsKey(toothDimId) && toothNumbers.isNotEmpty()) {
            val groups = toothNumbers.mapNotNull { toothGroupOf(it) }.distinct()
            if (groups.size == 1) {
                val groupValId = groups.first().name.lowercase()
                val dim = PriceCatalog.dimensionById(toothDimId)
                if (dim != null && dim.values.any { it.id == groupValId }) {
                    effectiveSelections[toothDimId] = groupValId
                }
            }
        }

        val missingDims = family.dimensionIds.filter { dimId ->
            effectiveSelections[dimId].isNullOrBlank()
        }
        if (missingDims.isNotEmpty()) {
            return PriceResolution.NeedsSelection(missingDims)
        }

        val canonical = canonicalKey(family.id, effectiveSelections, family.dimensionIds)
        val docId = keyToDocId(canonical)

        val row = rows[docId] ?: return PriceResolution.NoPrice(canonical)

        if (!row.active) {
            return PriceResolution.Inactive(canonical)
        }

        val familyName = family.name.forLocale(isArabic)

        return when (family.mode) {
            PricingMode.FIXED -> {
                val price = row.price ?: return PriceResolution.NoPrice(canonical)
                val breakdown = "$familyName: ${price.toInt()} EGP"
                PriceResolution.Priced(price, breakdown)
            }
            PricingMode.PER_TOOTH -> {
                val price = row.price ?: return PriceResolution.NoPrice(canonical)
                val toothCount = toothNumbers.size.coerceAtLeast(1)
                val amount = price * toothCount
                val breakdown = "$familyName ($toothCount x ${price.toInt()} EGP): ${amount.toInt()} EGP"
                PriceResolution.Priced(amount, breakdown)
            }
            PricingMode.PER_UNIT -> {
                val price = row.price ?: return PriceResolution.NoPrice(canonical)
                val units = unitsCount.coerceAtLeast(1)
                val amount = price * units
                val breakdown = "$familyName ($units x ${price.toInt()} EGP): ${amount.toInt()} EGP"
                PriceResolution.Priced(amount, breakdown)
            }
            PricingMode.PER_ARCH -> {
                val price = row.price ?: return PriceResolution.NoPrice(canonical)
                val arches = unitsCount.coerceAtLeast(1)
                val amount = price * arches
                val breakdown = "$familyName ($arches x ${price.toInt()} EGP): ${amount.toInt()} EGP"
                PriceResolution.Priced(amount, breakdown)
            }
            PricingMode.STAGED -> {
                val price = row.price ?: return PriceResolution.NoPrice(canonical)
                val breakdown = "$familyName: ${price.toInt()} EGP"
                PriceResolution.Priced(price, breakdown)
            }
            PricingMode.BASE_PLUS_PER_TOOTH -> {
                if (row.base == null && row.perTooth == null) {
                    return PriceResolution.NoPrice(canonical)
                }
                val base = row.base ?: 0.0
                val perTooth = row.perTooth ?: 0.0
                val toothCount = unitsCount.coerceAtLeast(1)
                val amount = base + (perTooth * toothCount)
                val breakdown = "$familyName (Base ${base.toInt()} + $toothCount x ${perTooth.toInt()} EGP): ${amount.toInt()} EGP"
                PriceResolution.Priced(amount, breakdown)
            }
        }
    }
}
