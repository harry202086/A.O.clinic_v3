package com.aoclinic.app.domain.model

object ToothDentitionRules {

    fun showPermanent(ageYears: Int): Boolean = ageYears >= 6

    fun showPrimary(ageYears: Int, keepPrimary: Boolean): Boolean = ageYears < 13 || keepPrimary

    fun primaryOnly(ageYears: Int): Boolean = ageYears < 6

    private val PERM_ERUPTION = intArrayOf(7, 8, 11, 10, 11, 6, 12, 17)
    private val PRIM_ERUPTION = intArrayOf(1, 1, 2, 2, 3)
    private val PRIM_EXFOLIATION = intArrayOf(7, 8, 11, 10, 11)

    val UPPER_PERM = listOf(18, 17, 16, 15, 14, 13, 12, 11, 21, 22, 23, 24, 25, 26, 27, 28)
    val LOWER_PERM = listOf(48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38)
    val UPPER_PRIM = listOf(55, 54, 53, 52, 51, 61, 62, 63, 64, 65)
    val LOWER_PRIM = listOf(85, 84, 83, 82, 81, 71, 72, 73, 74, 75)

    fun isPresent(fdi: Int, ageYears: Int, overrides: Set<Int> = emptySet()): Boolean {
        if (fdi in overrides) return true
        val u = fdi % 10
        if (u !in 1..8) return false
        val isPrimary = fdi >= 50
        return if (!isPrimary) {
            ageYears >= PERM_ERUPTION[u - 1]
        } else {
            if (u > 5) return false
            ageYears >= PRIM_ERUPTION[u - 1] && ageYears < PRIM_EXFOLIATION[u - 1]
        }
    }

    fun quadrantIndex(fdi: Int): Int {
        val q = (fdi / 10) % 4
        return if (q == 0) 4 else q
    }

    fun isMirroredHorizontally(fdi: Int): Boolean {
        val q = quadrantIndex(fdi)
        return q == 2 || q == 3
    }
}
