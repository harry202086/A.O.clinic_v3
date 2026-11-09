package com.aoclinic.app.core.ui.chart

import android.content.Context
import com.aoclinic.app.R
import com.aoclinic.app.domain.model.ToothDentitionRules
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering

object ToothSelectionFormatter {

    fun formatSelection(
        selectedFdis: Set<Int>,
        presentNonAbsentTeeth: Set<Int>,
        notation: ToothNotation,
        context: Context
    ): String {
        if (selectedFdis.isEmpty()) {
            return context.getString(R.string.selection_none)
        }

        if (presentNonAbsentTeeth.isNotEmpty() && selectedFdis.containsAll(presentNonAbsentTeeth)) {
            return context.getString(R.string.selection_scope_full)
        }

        val qMap = mapOf(
            1 to context.getString(R.string.quadrant_ur),
            2 to context.getString(R.string.quadrant_ul),
            3 to context.getString(R.string.quadrant_ll),
            4 to context.getString(R.string.quadrant_lr)
        )

        val groups = mutableListOf<String>()

        for (q in 1..4) {
            val qPresent = presentNonAbsentTeeth.filter { ToothDentitionRules.quadrantIndex(it) == q }.toSet()
            val qSelected = selectedFdis.filter { ToothDentitionRules.quadrantIndex(it) == q }.toSet()

            if (qSelected.isEmpty()) continue

            val isAllQ = qPresent.isNotEmpty() && qSelected.containsAll(qPresent)
            val teethStr = if (isAllQ) {
                context.getString(R.string.selection_all_in_quadrant)
            } else {
                formatTeethGroup(qSelected, notation)
            }

            if (notation == ToothNotation.PALMER) {
                val qName = qMap[q] ?: ""
                groups.add("$qName: $teethStr")
            } else {
                groups.add(teethStr)
            }
        }

        return if (notation == ToothNotation.PALMER) {
            groups.joinToString(" | ")
        } else {
            groups.joinToString(", ")
        }
    }

    private fun formatTeethGroup(fdis: Set<Int>, notation: ToothNotation): String {
        val sortedFdis = fdis.sortedWith(Comparator { a, b ->
            val uA = a % 10
            val uB = b % 10
            if (uA != uB) uA.compareTo(uB) else a.compareTo(b)
        })

        if (notation != ToothNotation.PALMER) {
            return compressNumbers(sortedFdis.map { it })
        }

        // Palmer consecutive compression by unit digit
        val result = mutableListOf<String>()
        var i = 0
        while (i < sortedFdis.size) {
            var j = i
            while (j + 1 < sortedFdis.size && (sortedFdis[j + 1] % 10 == sortedFdis[j] % 10 + 1) && ((sortedFdis[j + 1] >= 50) == (sortedFdis[j] >= 50))) {
                j++
            }
            if (j >= i + 2) {
                val startLabel = ToothNumbering.display(sortedFdis[i], notation)
                val endLabel = ToothNumbering.display(sortedFdis[j], notation)
                result.add("$startLabel–$endLabel")
                i = j + 1
            } else {
                result.add(ToothNumbering.display(sortedFdis[i], notation))
                i++
            }
        }
        return result.joinToString(", ")
    }

    private fun compressNumbers(fdis: List<Int>): String {
        val result = mutableListOf<String>()
        var i = 0
        while (i < fdis.size) {
            var j = i
            while (j + 1 < fdis.size && fdis[j + 1] == fdis[j] + 1) {
                j++
            }
            if (j >= i + 2) {
                result.add("${fdis[i]}–${fdis[j]}")
                i = j + 1
            } else {
                result.add(fdis[i].toString())
                i++
            }
        }
        return result.joinToString(", ")
    }
}
