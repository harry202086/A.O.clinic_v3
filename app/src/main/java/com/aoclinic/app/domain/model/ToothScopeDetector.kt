package com.aoclinic.app.domain.model

sealed class SelectionScope {
    data object FullMouth : SelectionScope()
    data class Arch(val isUpper: Boolean) : SelectionScope()
    data class Quadrant(val q: Int) : SelectionScope()
    data class Teeth(val fdis: Set<Int>) : SelectionScope()
}

object ToothScopeDetector {

    fun detect(
        selected: Set<Int>,
        presentNonAbsentByRow: Map<List<Int>, Set<Int>>,
        quadrantOf: (Int) -> Int = { ToothDentitionRules.quadrantIndex(it) }
    ): SelectionScope {
        if (selected.isEmpty()) return SelectionScope.Teeth(emptySet())

        val allDisplayedPresent = presentNonAbsentByRow.values.flatten().toSet()

        // 1. FULL_MOUTH: selected equals union of ALL present, non-absent teeth of displayed rows (size >= 8)
        if (allDisplayedPresent.size >= 8 && selected == allDisplayedPresent) {
            return SelectionScope.FullMouth
        }

        // 2. ARCH(UPPER) and ARCH(LOWER)
        val upperPresent = (presentNonAbsentByRow[ToothDentitionRules.UPPER_PERM].orEmpty() +
                presentNonAbsentByRow[ToothDentitionRules.UPPER_PRIM].orEmpty())
        if (upperPresent.isNotEmpty() && selected == upperPresent) {
            return SelectionScope.Arch(isUpper = true)
        }

        val lowerPresent = (presentNonAbsentByRow[ToothDentitionRules.LOWER_PERM].orEmpty() +
                presentNonAbsentByRow[ToothDentitionRules.LOWER_PRIM].orEmpty())
        if (lowerPresent.isNotEmpty() && selected == lowerPresent) {
            return SelectionScope.Arch(isUpper = false)
        }

        // 3. QUADRANT(q)
        for (q in 1..4) {
            val quadPresent = allDisplayedPresent.filter { quadrantOf(it) == q }.toSet()
            if (quadPresent.isNotEmpty() && selected == quadPresent) {
                return SelectionScope.Quadrant(q)
            }
        }

        // 4. Otherwise TOOTH
        return SelectionScope.Teeth(selected)
    }
}
