package com.aoclinic.app.domain.model

import kotlin.math.max
import kotlin.math.min

enum class ToothDentition {
    PERMANENT,
    PRIMARY
}

data class ToothInfo(
    val fdi: Int,
    val dentition: ToothDentition,
    val quadrant: Int,
    val indexInQuadrant: Int,
    val isUpper: Boolean
)

enum class ToothNotation {
    PALMER,
    FDI,
    UNIVERSAL
}

data class PalmerLabel(
    val quadrant: Int,
    val number: String
)

object ToothNumbering {

    val PERMANENT_UPPER_ARCH_ORDER = listOf(
        18, 17, 16, 15, 14, 13, 12, 11,
        21, 22, 23, 24, 25, 26, 27, 28
    )

    val PERMANENT_LOWER_ARCH_ORDER = listOf(
        48, 47, 46, 45, 44, 43, 42, 41,
        31, 32, 33, 34, 35, 36, 37, 38
    )

    val PRIMARY_UPPER_ARCH_ORDER = listOf(
        55, 54, 53, 52, 51,
        61, 62, 63, 64, 65
    )

    val PRIMARY_LOWER_ARCH_ORDER = listOf(
        85, 84, 83, 82, 81,
        71, 72, 73, 74, 75
    )

    private val PERMANENT_UNIVERSAL_MAP = mapOf(
        18 to "1", 17 to "2", 16 to "3", 15 to "4", 14 to "5", 13 to "6", 12 to "7", 11 to "8",
        21 to "9", 22 to "10", 23 to "11", 24 to "12", 25 to "13", 26 to "14", 27 to "15", 28 to "16",
        38 to "17", 37 to "18", 36 to "19", 35 to "20", 34 to "21", 33 to "22", 32 to "23", 31 to "24",
        41 to "25", 42 to "26", 43 to "27", 44 to "28", 45 to "29", 46 to "30", 47 to "31", 48 to "32"
    )

    private val PRIMARY_UNIVERSAL_MAP = mapOf(
        55 to "A", 54 to "B", 53 to "C", 52 to "D", 51 to "E",
        61 to "F", 62 to "G", 63 to "H", 64 to "I", 65 to "J",
        75 to "K", 74 to "L", 73 to "M", 72 to "N", 71 to "O",
        81 to "P", 82 to "Q", 83 to "R", 84 to "S", 85 to "T"
    )

    fun allPermanent(): List<ToothInfo> {
        val list = mutableListOf<ToothInfo>()
        PERMANENT_UPPER_ARCH_ORDER.forEach { fdi ->
            val q = fdi / 10
            val idx = fdi % 10
            list.add(ToothInfo(fdi, ToothDentition.PERMANENT, q, idx, isUpper = true))
        }
        PERMANENT_LOWER_ARCH_ORDER.forEach { fdi ->
            val q = fdi / 10
            val idx = fdi % 10
            list.add(ToothInfo(fdi, ToothDentition.PERMANENT, q, idx, isUpper = false))
        }
        return list
    }

    fun allPrimary(): List<ToothInfo> {
        val list = mutableListOf<ToothInfo>()
        PRIMARY_UPPER_ARCH_ORDER.forEach { fdi ->
            val q = fdi / 10
            val idx = fdi % 10
            val normalizedQ = when (q) { 5 -> 1; 6 -> 2; else -> q }
            list.add(ToothInfo(fdi, ToothDentition.PRIMARY, normalizedQ, idx, isUpper = true))
        }
        PRIMARY_LOWER_ARCH_ORDER.forEach { fdi ->
            val q = fdi / 10
            val idx = fdi % 10
            val normalizedQ = when (q) { 8 -> 4; 7 -> 3; else -> q }
            list.add(ToothInfo(fdi, ToothDentition.PRIMARY, normalizedQ, idx, isUpper = false))
        }
        return list
    }

    fun palmerLabel(fdi: Int): PalmerLabel {
        val rawQ = fdi / 10
        val idx = fdi % 10
        val isPrimary = fdi >= 50
        val normalizedQ = if (isPrimary) {
            when (rawQ) {
                5 -> 1
                6 -> 2
                7 -> 3
                8 -> 4
                else -> rawQ
            }
        } else rawQ

        val numberStr = if (isPrimary) {
            when (idx) {
                1 -> "A"
                2 -> "B"
                3 -> "C"
                4 -> "D"
                5 -> "E"
                else -> idx.toString()
            }
        } else idx.toString()

        return PalmerLabel(quadrant = normalizedQ, number = numberStr)
    }

    fun display(fdi: Int, notation: ToothNotation): String {
        return when (notation) {
            ToothNotation.FDI -> fdi.toString()
            ToothNotation.UNIVERSAL -> {
                PERMANENT_UNIVERSAL_MAP[fdi] ?: PRIMARY_UNIVERSAL_MAP[fdi] ?: fdi.toString()
            }
            ToothNotation.PALMER -> {
                palmerLabel(fdi).number
            }
        }
    }
}

sealed class ToothScope {
    data object None : ToothScope()
    data class Teeth(val fdis: Set<Int>) : ToothScope()
    data class Quadrant(val q: Int, val dentition: ToothDentition) : ToothScope()
    data class Arch(val isUpper: Boolean, val dentition: ToothDentition) : ToothScope()
    data class FullMouth(val dentition: ToothDentition) : ToothScope()
}

enum class SelectionMode {
    SINGLE,
    MULTI
}

data class ToothSelectionState(
    val selected: Set<Int> = emptySet(),
    val mode: SelectionMode = SelectionMode.MULTI,
    val mixedDentition: Boolean = false
) {
    fun toggle(fdi: Int, absentFdis: Set<Int> = emptySet()): ToothSelectionState {
        if (mode == SelectionMode.SINGLE) {
            val newSet = setOf(fdi)
            return copy(selected = newSet, mixedDentition = checkMixed(newSet))
        }
        val newSet = if (fdi in selected) selected - fdi else selected + fdi
        return copy(selected = newSet, mixedDentition = checkMixed(newSet))
    }

    fun selectQuadrant(q: Int, dentition: ToothDentition, absentFdis: Set<Int> = emptySet()): ToothSelectionState {
        val quadTeeth = if (dentition == ToothDentition.PERMANENT) {
            when (q) {
                1 -> 11..18
                2 -> 21..28
                3 -> 31..38
                4 -> 41..48
                else -> emptyList()
            }.toSet()
        } else {
            when (q) {
                1 -> 51..55
                2 -> 61..65
                3 -> 71..75
                4 -> 81..85
                else -> emptyList()
            }.toSet()
        }
        val validTeeth = quadTeeth - absentFdis
        val newSet = if (mode == SelectionMode.SINGLE) validTeeth.take(1).toSet() else selected + validTeeth
        return copy(selected = newSet, mixedDentition = checkMixed(newSet))
    }

    fun selectArch(isUpper: Boolean, dentition: ToothDentition, absentFdis: Set<Int> = emptySet()): ToothSelectionState {
        val archTeeth = if (dentition == ToothDentition.PERMANENT) {
            if (isUpper) (11..18).toSet() + (21..28).toSet()
            else (41..48).toSet() + (31..38).toSet()
        } else {
            if (isUpper) (51..55).toSet() + (61..65).toSet()
            else (81..85).toSet() + (71..75).toSet()
        }
        val validTeeth = archTeeth - absentFdis
        val newSet = if (mode == SelectionMode.SINGLE) validTeeth.take(1).toSet() else selected + validTeeth
        return copy(selected = newSet, mixedDentition = checkMixed(newSet))
    }

    fun selectFullMouth(dentition: ToothDentition, absentFdis: Set<Int> = emptySet()): ToothSelectionState {
        val fullTeeth = if (dentition == ToothDentition.PERMANENT) {
            (11..18).toSet() + (21..28).toSet() + (31..38).toSet() + (41..48).toSet()
        } else {
            (51..55).toSet() + (61..65).toSet() + (71..75).toSet() + (81..85).toSet()
        }
        val validTeeth = fullTeeth - absentFdis
        val newSet = if (mode == SelectionMode.SINGLE) validTeeth.take(1).toSet() else selected + validTeeth
        return copy(selected = newSet, mixedDentition = checkMixed(newSet))
    }

    fun selectRange(fromFdi: Int, toFdi: Int, absentFdis: Set<Int> = emptySet()): ToothSelectionState {
        val orders = listOf(
            ToothNumbering.PERMANENT_UPPER_ARCH_ORDER,
            ToothNumbering.PERMANENT_LOWER_ARCH_ORDER,
            ToothNumbering.PRIMARY_UPPER_ARCH_ORDER,
            ToothNumbering.PRIMARY_LOWER_ARCH_ORDER
        )

        val matchingOrder = orders.firstOrNull { fromFdi in it && toFdi in it }
        if (matchingOrder == null) {
            return this
        }

        val idxA = matchingOrder.indexOf(fromFdi)
        val idxB = matchingOrder.indexOf(toFdi)
        val start = min(idxA, idxB)
        val end = max(idxA, idxB)

        val rangeTeeth = matchingOrder.subList(start, end + 1).toSet() - absentFdis
        val newSet = if (mode == SelectionMode.SINGLE) rangeTeeth.take(1).toSet() else selected + rangeTeeth
        return copy(selected = newSet, mixedDentition = checkMixed(newSet))
    }

    fun clear(): ToothSelectionState {
        return copy(selected = emptySet(), mixedDentition = false)
    }

    fun scope(dentition: ToothDentition = ToothDentition.PERMANENT): ToothScope {
        if (selected.isEmpty()) return ToothScope.None

        val fullMouthTeeth = if (dentition == ToothDentition.PERMANENT) {
            (11..18).toSet() + (21..28).toSet() + (31..38).toSet() + (41..48).toSet()
        } else {
            (51..55).toSet() + (61..65).toSet() + (71..75).toSet() + (81..85).toSet()
        }
        if (selected == fullMouthTeeth) return ToothScope.FullMouth(dentition)

        val upperArchTeeth = if (dentition == ToothDentition.PERMANENT) {
            (11..18).toSet() + (21..28).toSet()
        } else {
            (51..55).toSet() + (61..65).toSet()
        }
        if (selected == upperArchTeeth) return ToothScope.Arch(true, dentition)

        val lowerArchTeeth = if (dentition == ToothDentition.PERMANENT) {
            (41..48).toSet() + (31..38).toSet()
        } else {
            (81..85).toSet() + (71..75).toSet()
        }
        if (selected == lowerArchTeeth) return ToothScope.Arch(false, dentition)

        for (q in 1..4) {
            val quadTeeth = if (dentition == ToothDentition.PERMANENT) {
                when (q) { 1 -> 11..18; 2 -> 21..28; 3 -> 31..38; 4 -> 41..48; else -> emptyList() }.toSet()
            } else {
                when (q) { 1 -> 51..55; 2 -> 61..65; 3 -> 71..75; 4 -> 81..85; else -> emptyList() }.toSet()
            }
            if (selected == quadTeeth) return ToothScope.Quadrant(q, dentition)
        }

        return ToothScope.Teeth(selected)
    }

    private fun checkMixed(set: Set<Int>): Boolean {
        val hasPermanent = set.any { it < 50 }
        val hasPrimary = set.any { it >= 50 }
        return hasPermanent && hasPrimary
    }
}

enum class ToothState {
    HEALTHY,
    MISSING,
    CARIES,
    FILLED,
    ROOT_CANAL,
    CROWN,
    EXTRACTED,
    IMPLANT,
    BRIDGE_UNIT,
    IMPACTED,
    FRACTURED,
    OTHER
}

enum class TreatmentState {
    PLANNED,
    IN_PROGRESS,
    COMPLETED
}

enum class Surface {
    MESIAL,
    DISTAL,
    OCCLUSAL_INCISAL,
    BUCCAL_FACIAL,
    LINGUAL_PALATAL
}

enum class SurfaceState {
    NONE,
    CARIES,
    FILLED
}

data class ToothVisual(
    val fdi: Int,
    val state: ToothState = ToothState.HEALTHY,
    val treatment: TreatmentState? = null,
    val hasNote: Boolean = false,
    val surfaces: Map<Surface, SurfaceState> = emptyMap()
)
