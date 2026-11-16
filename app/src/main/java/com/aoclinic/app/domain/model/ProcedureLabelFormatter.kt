package com.aoclinic.app.domain.model

object ProcedureLabelFormatter {

    fun format(
        familyId: String,
        selections: Map<String, String>,
        teeth: List<Int>,
        scope: FindingScope,
        arch: String?,
        quadrant: Int?,
        notation: ToothNotation,
        isArabic: Boolean
    ): String {
        val toothLabel = formatScopeOrTeeth(teeth, scope, arch, quadrant, notation, isArabic)
        val family = PriceCatalog.familyById(familyId)
        val familyName = family?.name?.forLocale(isArabic) ?: if (isArabic) "إجراء" else "Procedure"

        val dimLabels = mutableListOf<String>()
        for ((dimKey, valId) in selections.entries.sortedBy { PriceCatalog.dimensionById(it.key)?.label?.forLocale(isArabic).orEmpty() }) {
            if (valId.isBlank()) continue
            val dim = PriceCatalog.dimensionById(dimKey)
            if (dim != null) {
                val dimVal = dim.values.find { it.id == valId }
                if (dimVal != null) {
                    dimLabels.add(dimVal.label.forLocale(isArabic))
                }
            }
        }

        val dimText = if (dimLabels.isNotEmpty()) dimLabels.joinToString(", ") else ""

        val parts = mutableListOf<String>()
        if (toothLabel.isNotBlank()) parts.add(toothLabel)
        parts.add(familyName)
        if (dimText.isNotBlank()) parts.add(dimText)

        return parts.joinToString(" - ")
    }

    fun formatProcedure(procedure: Procedure, notation: ToothNotation, isArabic: Boolean): String {
        return format(
            familyId = procedure.familyId,
            selections = procedure.selections,
            teeth = procedure.teeth,
            scope = procedure.scope,
            arch = procedure.arch,
            quadrant = procedure.quadrant,
            notation = notation,
            isArabic = isArabic
        )
    }

    fun formatPlanItem(item: PlanItem, notation: ToothNotation, isArabic: Boolean): String {
        return format(
            familyId = item.familyId,
            selections = item.selections,
            teeth = item.teeth,
            scope = item.scope,
            arch = item.arch,
            quadrant = item.quadrant,
            notation = notation,
            isArabic = isArabic
        )
    }

    private fun formatScopeOrTeeth(
        teeth: List<Int>,
        scope: FindingScope,
        arch: String?,
        quadrant: Int?,
        notation: ToothNotation,
        isArabic: Boolean
    ): String {
        if (teeth.isNotEmpty()) {
            if (notation == ToothNotation.PALMER) {
                val qMap = if (isArabic) {
                    mapOf(
                        1 to "علوي أيمن",
                        2 to "علوي أيسر",
                        3 to "سفلي أيسر",
                        4 to "سفلي أيمن"
                    )
                } else {
                    mapOf(
                        1 to "Upper right",
                        2 to "Upper left",
                        3 to "Lower left",
                        4 to "Lower right"
                    )
                }

                val groups = mutableListOf<String>()
                for (q in 1..4) {
                    val qTeeth = teeth.filter { ToothDentitionRules.quadrantIndex(it) == q }.sorted()
                    if (qTeeth.isEmpty()) continue
                    val qName = qMap[q] ?: ""
                    val teethStr = formatPalmerGroup(qTeeth)
                    groups.add("$qName $teethStr")
                }
                return groups.joinToString(" | ")
            } else {
                return teeth.joinToString(", ") { ToothNumbering.display(it, notation) }
            }
        } else {
            return when (scope) {
                FindingScope.FULL_MOUTH -> if (isArabic) "الفم بالكامل" else "Full mouth"
                FindingScope.ARCH -> {
                    if (arch == "UPPER") {
                        if (isArabic) "القوس العلوي" else "Upper arch"
                    } else {
                        if (isArabic) "القوس السفلي" else "Lower arch"
                    }
                }
                FindingScope.QUADRANT -> {
                    val qNum = quadrant ?: 1
                    if (isArabic) "الربع $qNum" else "Quadrant $qNum"
                }
                FindingScope.TOOTH -> ""
            }
        }
    }

    private fun formatPalmerGroup(fdis: List<Int>): String {
        val sortedFdis = fdis.sortedWith(Comparator { a, b ->
            val uA = a % 10
            val uB = b % 10
            if (uA != uB) uA.compareTo(uB) else a.compareTo(b)
        })

        val result = mutableListOf<String>()
        var i = 0
        while (i < sortedFdis.size) {
            var j = i
            while (j + 1 < sortedFdis.size && (sortedFdis[j + 1] % 10 == sortedFdis[j] % 10 + 1) && ((sortedFdis[j + 1] >= 50) == (sortedFdis[j] >= 50))) {
                j++
            }
            if (j >= i + 2) {
                val startLabel = ToothNumbering.display(sortedFdis[i], ToothNotation.PALMER)
                val endLabel = ToothNumbering.display(sortedFdis[j], ToothNotation.PALMER)
                result.add("$startLabel–$endLabel")
                i = j + 1
            } else {
                result.add(ToothNumbering.display(sortedFdis[i], ToothNotation.PALMER))
                i++
            }
        }
        return result.joinToString(", ")
    }
}
