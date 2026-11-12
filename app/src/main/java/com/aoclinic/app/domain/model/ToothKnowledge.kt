package com.aoclinic.app.domain.model

enum class ToothClass {
    INCISOR,
    CANINE,
    PREMOLAR,
    MOLAR,
    THIRD_MOLAR,
    PRIMARY_INCISOR,
    PRIMARY_CANINE,
    PRIMARY_MOLAR
}

enum class ToothArch {
    UPPER,
    LOWER
}

data class ClassResult(
    val classCode: String?,
    val plausible: Boolean
)

data class ToothAnatomyInfo(
    val typicalCanals: List<String>,
    val allowedCanals: List<String>,
    val commonExtra: List<String>,
    val rootOf: Map<String, String>
)

data class CanalValidation(
    val valid: Boolean,
    val impossible: Set<String>,
    val unusual: Set<String>,
    val conflicts: List<String>
)

enum class DimensionVerdict {
    ALLOWED,
    UNUSUAL,
    IMPOSSIBLE
}

object ToothKnowledge {

    fun slot(fdi: Int): Int = fdi % 10

    fun quadrant(fdi: Int): Int {
        val q = (fdi / 10) % 4
        return if (q == 0) 4 else q
    }

    fun archOf(fdi: Int): ToothArch {
        val q = fdi / 10
        return if (q in setOf(1, 2, 5, 6)) ToothArch.UPPER else ToothArch.LOWER
    }

    fun toothType(fdi: Int): ToothClass {
        val s = slot(fdi)
        val isPrimary = fdi >= 50
        return if (isPrimary) {
            when {
                s in 1..2 -> ToothClass.PRIMARY_INCISOR
                s == 3 -> ToothClass.PRIMARY_CANINE
                else -> ToothClass.PRIMARY_MOLAR
            }
        } else {
            when {
                s in 1..2 -> ToothClass.INCISOR
                s == 3 -> ToothClass.CANINE
                s in 4..5 -> ToothClass.PREMOLAR
                s in 6..7 -> ToothClass.MOLAR
                else -> ToothClass.THIRD_MOLAR
            }
        }
    }

    fun isAnterior(fdi: Int): Boolean {
        val type = toothType(fdi)
        return type in setOf(
            ToothClass.INCISOR,
            ToothClass.CANINE,
            ToothClass.PRIMARY_INCISOR,
            ToothClass.PRIMARY_CANINE
        )
    }

    fun isPosterior(fdi: Int): Boolean {
        return !isAnterior(fdi)
    }

    fun surfaceDisplayKey(fdi: Int, code: String): String {
        return when (code.uppercase()) {
            "O" -> if (isAnterior(fdi)) "surface_incisal" else "surface_occlusal_only"
            "B" -> "surface_buccal"
            "L" -> "surface_lingual"
            "M" -> "surface_mesial"
            "D" -> "surface_distal"
            else -> code
        }
    }

    fun classify(fdi: Int, surfaces: Set<String>): ClassResult {
        if (surfaces.isEmpty()) return ClassResult(null, true)

        val norm = surfaces.map { it.uppercase() }.toSet()
        val hasO = "O" in norm
        val hasM = "M" in norm
        val hasD = "D" in norm
        val hasB = "B" in norm
        val hasL = "L" in norm
        val hasProximal = hasM || hasD

        return if (isPosterior(fdi)) {
            when {
                hasO && !hasProximal -> ClassResult("I", true)
                hasO && hasProximal -> ClassResult("II", true)
                hasProximal -> ClassResult("II", true)
                hasB || hasL -> ClassResult("V", true)
                else -> ClassResult("I", true)
            }
        } else {
            when {
                hasProximal && !hasO -> ClassResult("III", true)
                hasProximal && hasO -> ClassResult("IV", true)
                hasO -> ClassResult("VI", true)
                hasB || hasL -> ClassResult("V", true)
                else -> ClassResult("V", true)
            }
        }
    }
}

object ToothAnatomy {

    fun anatomyOf(fdi: Int): ToothAnatomyInfo {
        val s = ToothKnowledge.slot(fdi)
        val isPrimary = fdi >= 50
        val isUpper = ToothKnowledge.archOf(fdi) == ToothArch.UPPER

        val typical = mutableListOf<String>()
        val allowed = mutableListOf<String>()
        val commonExtra = mutableListOf<String>()
        val rootOf = mutableMapOf<String, String>()

        if (isUpper && !isPrimary) {
            when (s) {
                1 -> { typical.addAll(listOf("S")); allowed.addAll(listOf("S")) }
                2 -> { typical.addAll(listOf("S")); allowed.addAll(listOf("S", "S2")) }
                3 -> { typical.addAll(listOf("S")); allowed.addAll(listOf("S")) }
                4 -> {
                    typical.addAll(listOf("B", "P"))
                    allowed.addAll(listOf("B", "P", "MB", "DB"))
                    rootOf["B"] = "root_buccal"; rootOf["P"] = "root_palatal"
                    rootOf["MB"] = "root_buccal"; rootOf["DB"] = "root_buccal"
                }
                5 -> {
                    typical.addAll(listOf("S"))
                    allowed.addAll(listOf("S", "B", "P"))
                    rootOf["B"] = "root_buccal"; rootOf["P"] = "root_palatal"
                }
                6 -> {
                    typical.addAll(listOf("MB", "DB", "P"))
                    allowed.addAll(listOf("MB", "MB2", "DB", "DB2", "P", "P2"))
                    commonExtra.add("MB2")
                    rootOf["MB"] = "root_mb"; rootOf["MB2"] = "root_mb"
                    rootOf["DB"] = "root_db"; rootOf["DB2"] = "root_db"
                    rootOf["P"] = "root_p"; rootOf["P2"] = "root_p"
                }
                7 -> {
                    typical.addAll(listOf("MB", "DB", "P"))
                    allowed.addAll(listOf("MB", "MB2", "DB", "P"))
                    commonExtra.add("MB2")
                    rootOf["MB"] = "root_mb"; rootOf["MB2"] = "root_mb"
                    rootOf["DB"] = "root_db"; rootOf["P"] = "root_p"
                }
                8 -> {
                    typical.addAll(listOf("MB", "DB", "P"))
                    allowed.addAll(listOf("MB", "MB2", "DB", "P", "S"))
                    rootOf["MB"] = "root_mb"; rootOf["MB2"] = "root_mb"
                    rootOf["DB"] = "root_db"; rootOf["P"] = "root_p"
                }
            }
        } else if (!isUpper && !isPrimary) {
            when (s) {
                1, 2 -> {
                    typical.addAll(listOf("S"))
                    allowed.addAll(listOf("S", "B", "L"))
                    commonExtra.addAll(listOf("B", "L"))
                }
                3, 4, 5 -> {
                    typical.addAll(listOf("S"))
                    allowed.addAll(listOf("S", "B", "L"))
                }
                6 -> {
                    typical.addAll(listOf("MB", "ML", "D"))
                    allowed.addAll(listOf("MB", "ML", "MM", "D", "DB", "DL"))
                    rootOf["MB"] = "root_mesial"; rootOf["ML"] = "root_mesial"; rootOf["MM"] = "root_mesial"
                    rootOf["D"] = "root_distal"; rootOf["DB"] = "root_distal"; rootOf["DL"] = "root_distal"
                }
                7 -> {
                    typical.addAll(listOf("MB", "ML", "D"))
                    allowed.addAll(listOf("MB", "ML", "MM", "D", "DB", "DL", "C"))
                    rootOf["MB"] = "root_mesial"; rootOf["ML"] = "root_mesial"; rootOf["MM"] = "root_mesial"
                    rootOf["D"] = "root_distal"; rootOf["DB"] = "root_distal"; rootOf["DL"] = "root_distal"
                    rootOf["C"] = "root_c"
                }
                8 -> {
                    typical.addAll(listOf("MB", "ML", "D"))
                    allowed.addAll(listOf("MB", "ML", "D", "DB", "DL", "C", "S"))
                    rootOf["MB"] = "root_mesial"; rootOf["ML"] = "root_mesial"
                    rootOf["D"] = "root_distal"; rootOf["DB"] = "root_distal"; rootOf["DL"] = "root_distal"
                    rootOf["C"] = "root_c"
                }
            }
        } else {
            if (isUpper) {
                if (s in 1..3) {
                    typical.addAll(listOf("S")); allowed.addAll(listOf("S"))
                } else {
                    typical.addAll(listOf("MB", "DB", "P"))
                    allowed.addAll(listOf("MB", "MB2", "DB", "P"))
                    rootOf["MB"] = "root_mb"; rootOf["MB2"] = "root_mb"
                    rootOf["DB"] = "root_db"; rootOf["P"] = "root_p"
                }
            } else {
                if (s in 1..3) {
                    typical.addAll(listOf("S")); allowed.addAll(listOf("S"))
                } else {
                    typical.addAll(listOf("MB", "ML", "D"))
                    allowed.addAll(listOf("MB", "ML", "D", "DB", "DL"))
                    rootOf["MB"] = "root_mesial"; rootOf["ML"] = "root_mesial"
                    rootOf["D"] = "root_distal"; rootOf["DB"] = "root_distal"; rootOf["DL"] = "root_distal"
                }
            }
        }

        allowed.forEach { c ->
            if (!rootOf.containsKey(c)) {
                rootOf[c] = "root_single"
            }
        }

        return ToothAnatomyInfo(
            typicalCanals = typical,
            allowedCanals = allowed,
            commonExtra = commonExtra,
            rootOf = rootOf
        )
    }

    fun validateCanals(fdi: Int, canals: Set<String>): CanalValidation {
        val info = anatomyOf(fdi)
        val impossible = canals.filter { it !in info.allowedCanals }.toSet()
        val unusual = canals.filter { it in info.allowedCanals && it !in info.typicalCanals && it !in info.commonExtra }.toSet()

        val conflicts = mutableListOf<String>()
        if ("S" in canals && ("B" in canals || "L" in canals || "S2" in canals)) {
            conflicts.add("S conflict with B/L/S2")
        }
        if ("C" in canals && ("MB" in canals || "ML" in canals)) {
            conflicts.add("C conflict with MB/ML")
        }

        val valid = impossible.isEmpty() && conflicts.isEmpty()

        return CanalValidation(
            valid = valid,
            impossible = impossible,
            unusual = unusual,
            conflicts = conflicts
        )
    }
}

object DimensionRules {

    fun allowed(familyId: String, dimensionId: String, valueId: String, fdi: Int): DimensionVerdict {
        val slot = ToothKnowledge.slot(fdi)
        val isAnterior = ToothKnowledge.isAnterior(fdi)

        when (familyId) {
            "filling_direct" -> {
                if (dimensionId == "fill_material") {
                    if (valueId == "amalgam") {
                        return if (isAnterior) DimensionVerdict.IMPOSSIBLE else DimensionVerdict.ALLOWED
                    }
                }
            }

            "crown_single", "bridge_unit" -> {
                if (dimensionId == "crown_material") {
                    if (valueId == "full_metal") {
                        return when {
                            slot in 1..3 -> DimensionVerdict.IMPOSSIBLE
                            slot in 4..5 && fdi < 50 -> DimensionVerdict.UNUSUAL
                            else -> DimensionVerdict.ALLOWED
                        }
                    }
                }
            }

            "indirect_restoration" -> {
                if (dimensionId == "indirect_coverage") {
                    when (valueId) {
                        "inlay", "onlay", "overlay" -> {
                            return if (isAnterior) DimensionVerdict.IMPOSSIBLE else DimensionVerdict.ALLOWED
                        }
                        "endocrown" -> {
                            return when {
                                isAnterior -> DimensionVerdict.IMPOSSIBLE
                                slot in 4..5 && fdi < 50 -> DimensionVerdict.UNUSUAL
                                else -> DimensionVerdict.ALLOWED
                            }
                        }
                    }
                }
            }

            "veneer" -> {
                if (dimensionId == "veneer_material") {
                    return DimensionVerdict.ALLOWED
                }
            }
        }

        return DimensionVerdict.ALLOWED
    }
}
