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

    val PERMANENT_UPPER_ARCH_ORDER = ToothDentitionRules.UPPER_PERM
    val PERMANENT_LOWER_ARCH_ORDER = ToothDentitionRules.LOWER_PERM
    val PRIMARY_UPPER_ARCH_ORDER = ToothDentitionRules.UPPER_PRIM
    val PRIMARY_LOWER_ARCH_ORDER = ToothDentitionRules.LOWER_PRIM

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
            val q = ToothDentitionRules.quadrantIndex(fdi)
            val idx = fdi % 10
            list.add(ToothInfo(fdi, ToothDentition.PERMANENT, q, idx, isUpper = true))
        }
        PERMANENT_LOWER_ARCH_ORDER.forEach { fdi ->
            val q = ToothDentitionRules.quadrantIndex(fdi)
            val idx = fdi % 10
            list.add(ToothInfo(fdi, ToothDentition.PERMANENT, q, idx, isUpper = false))
        }
        return list
    }

    fun allPrimary(): List<ToothInfo> {
        val list = mutableListOf<ToothInfo>()
        PRIMARY_UPPER_ARCH_ORDER.forEach { fdi ->
            val q = ToothDentitionRules.quadrantIndex(fdi)
            val idx = fdi % 10
            list.add(ToothInfo(fdi, ToothDentition.PRIMARY, q, idx, isUpper = true))
        }
        PRIMARY_LOWER_ARCH_ORDER.forEach { fdi ->
            val q = ToothDentitionRules.quadrantIndex(fdi)
            val idx = fdi % 10
            list.add(ToothInfo(fdi, ToothDentition.PRIMARY, q, idx, isUpper = false))
        }
        return list
    }

    fun palmerLabel(fdi: Int): PalmerLabel {
        val idx = fdi % 10
        val isPrimary = fdi >= 50
        val normalizedQ = ToothDentitionRules.quadrantIndex(fdi)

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
    data class Quadrant(val q: Int) : ToothScope()
    data class Arch(val isUpper: Boolean) : ToothScope()
    data object FullMouth : ToothScope()
}

data class ToothSelectionState(
    val selected: Set<Int> = emptySet()
) {
    fun toggle(
        fdi: Int,
        absentFdis: Set<Int> = emptySet(),
        ageYears: Int = 18,
        overrides: Set<Int> = emptySet(),
        onOverrideAdded: ((Int) -> Unit)? = null
    ): ToothSelectionState {
        val isPres = ToothDentitionRules.isPresent(fdi, ageYears, overrides)
        if (!isPres) {
            onOverrideAdded?.invoke(fdi)
            return copy(selected = selected + fdi)
        }
        val newSet = if (fdi in selected) selected - fdi else selected + fdi
        return copy(selected = newSet)
    }

    fun selectQuadrant(
        q: Int,
        isPrimary: Boolean = false,
        absentFdis: Set<Int> = emptySet(),
        ageYears: Int = 18,
        overrides: Set<Int> = emptySet(),
        selectableTeeth: SelectableTeeth? = null
    ): ToothSelectionState {
        val quadTeeth = if (selectableTeeth != null) {
            selectableTeeth.all.filter { ToothDentitionRules.quadrantIndex(it) == q }
        } else {
            val quadList = if (!isPrimary) {
                when (q) {
                    1 -> ToothDentitionRules.UPPER_PERM.filter { it in 11..18 }
                    2 -> ToothDentitionRules.UPPER_PERM.filter { it in 21..28 }
                    3 -> ToothDentitionRules.LOWER_PERM.filter { it in 31..38 }
                    4 -> ToothDentitionRules.LOWER_PERM.filter { it in 41..48 }
                    else -> emptyList()
                }
            } else {
                when (q) {
                    1 -> ToothDentitionRules.UPPER_PRIM.filter { it in 51..55 }
                    2 -> ToothDentitionRules.UPPER_PRIM.filter { it in 61..65 }
                    3 -> ToothDentitionRules.LOWER_PRIM.filter { it in 71..75 }
                    4 -> ToothDentitionRules.LOWER_PRIM.filter { it in 81..85 }
                    else -> emptyList()
                }
            }
            quadList.filter { fdi ->
                ToothDentitionRules.isPresent(fdi, ageYears, overrides) && fdi !in absentFdis
            }.toSet()
        }
        return copy(selected = selected + quadTeeth)
    }

    fun selectArch(
        isUpper: Boolean,
        isPrimary: Boolean = false,
        absentFdis: Set<Int> = emptySet(),
        ageYears: Int = 18,
        overrides: Set<Int> = emptySet(),
        selectableTeeth: SelectableTeeth? = null
    ): ToothSelectionState {
        val archTeeth = if (selectableTeeth != null) {
            if (!isPrimary) {
                if (isUpper) selectableTeeth.upperPerm else selectableTeeth.lowerPerm
            } else {
                if (isUpper) selectableTeeth.upperPrim else selectableTeeth.lowerPrim
            }
        } else {
            val fullList = if (!isPrimary) {
                if (isUpper) ToothDentitionRules.UPPER_PERM else ToothDentitionRules.LOWER_PERM
            } else {
                if (isUpper) ToothDentitionRules.UPPER_PRIM else ToothDentitionRules.LOWER_PRIM
            }
            fullList.filter { fdi ->
                ToothDentitionRules.isPresent(fdi, ageYears, overrides) && fdi !in absentFdis
            }.toSet()
        }
        return copy(selected = selected + archTeeth)
    }

    fun selectFullMouth(
        isPrimary: Boolean = false,
        absentFdis: Set<Int> = emptySet(),
        ageYears: Int = 18,
        overrides: Set<Int> = emptySet(),
        selectableTeeth: SelectableTeeth? = null
    ): ToothSelectionState {
        val fullTeeth = if (selectableTeeth != null) {
            if (!isPrimary) {
                selectableTeeth.upperPerm + selectableTeeth.lowerPerm
            } else {
                selectableTeeth.upperPrim + selectableTeeth.lowerPrim
            }
        } else {
            val fullList = if (!isPrimary) {
                ToothDentitionRules.UPPER_PERM + ToothDentitionRules.LOWER_PERM
            } else {
                ToothDentitionRules.UPPER_PRIM + ToothDentitionRules.LOWER_PRIM
            }
            fullList.filter { fdi ->
                ToothDentitionRules.isPresent(fdi, ageYears, overrides) && fdi !in absentFdis
            }.toSet()
        }
        return copy(selected = selected + fullTeeth)
    }

    fun selectRange(
        fromFdi: Int,
        toFdi: Int,
        absentFdis: Set<Int> = emptySet(),
        ageYears: Int = 18,
        overrides: Set<Int> = emptySet(),
        selectableTeeth: SelectableTeeth? = null
    ): ToothSelectionState {
        val rows = listOf(
            ToothDentitionRules.UPPER_PERM,
            ToothDentitionRules.LOWER_PERM,
            ToothDentitionRules.UPPER_PRIM,
            ToothDentitionRules.LOWER_PRIM
        )
        val matchingRow = rows.firstOrNull { fromFdi in it && toFdi in it } ?: return this

        val idxA = matchingRow.indexOf(fromFdi)
        val idxB = matchingRow.indexOf(toFdi)
        val start = min(idxA, idxB)
        val end = max(idxA, idxB)

        val rangeTeeth = matchingRow.subList(start, end + 1).filter { fdi ->
            if (selectableTeeth != null) {
                fdi in selectableTeeth.all
            } else {
                ToothDentitionRules.isPresent(fdi, ageYears, overrides) && fdi !in absentFdis
            }
        }.toSet()

        return copy(selected = selected + rangeTeeth)
    }

    fun clear(): ToothSelectionState {
        return copy(selected = emptySet())
    }

    fun scope(): ToothScope {
        if (selected.isEmpty()) return ToothScope.None
        return ToothScope.Teeth(selected)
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
    ACCEPTED,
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
    val itemCount: Int = 0,
    val hasNote: Boolean = false,
    val surfaces: Map<Surface, SurfaceState> = emptyMap()
)
