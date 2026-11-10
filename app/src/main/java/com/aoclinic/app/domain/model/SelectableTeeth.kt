package com.aoclinic.app.domain.model

data class SelectableTeeth(
    val upperPerm: Set<Int>,
    val lowerPerm: Set<Int>,
    val upperPrim: Set<Int>,
    val lowerPrim: Set<Int>
) {
    val all: Set<Int> = upperPerm + lowerPerm + upperPrim + lowerPrim
    val byRow: Map<List<Int>, Set<Int>> = mapOf(
        ToothDentitionRules.UPPER_PERM to upperPerm,
        ToothDentitionRules.LOWER_PERM to lowerPerm,
        ToothDentitionRules.UPPER_PRIM to upperPrim,
        ToothDentitionRules.LOWER_PRIM to lowerPrim
    )

    companion object {
        fun compute(
            ageYears: Int,
            overrides: Set<Int>,
            visuals: Map<Int, ToothVisual>,
            showPermanent: Boolean = ToothDentitionRules.showPermanent(ageYears),
            showPrimary: Boolean = ToothDentitionRules.showPrimary(ageYears, false)
        ): SelectableTeeth {
            fun isSelectable(fdi: Int): Boolean {
                if (!ToothDentitionRules.isPresent(fdi, ageYears, overrides)) return false
                val vState = visuals[fdi]?.state
                return vState != ToothState.MISSING && vState != ToothState.EXTRACTED
            }

            val upperPerm = if (showPermanent) ToothDentitionRules.UPPER_PERM.filter { isSelectable(it) }.toSet() else emptySet()
            val lowerPerm = if (showPermanent) ToothDentitionRules.LOWER_PERM.filter { isSelectable(it) }.toSet() else emptySet()
            val upperPrim = if (showPrimary) ToothDentitionRules.UPPER_PRIM.filter { isSelectable(it) }.toSet() else emptySet()
            val lowerPrim = if (showPrimary) ToothDentitionRules.LOWER_PRIM.filter { isSelectable(it) }.toSet() else emptySet()

            return SelectableTeeth(
                upperPerm = upperPerm,
                lowerPerm = lowerPerm,
                upperPrim = upperPrim,
                lowerPrim = lowerPrim
            )
        }
    }
}
