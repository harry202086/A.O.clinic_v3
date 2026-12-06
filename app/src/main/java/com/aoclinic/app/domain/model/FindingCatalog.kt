package com.aoclinic.app.domain.model

enum class FindingGroup {
    CONDITION,
    EXISTING
}

enum class FindingKind {
    OBSERVATION,
    DIAGNOSIS,
    EXISTING
}

data class FindingSeverityOption(
    val id: String,
    val name: Bilingual
)

data class FindingSeveritySet(
    val id: String,
    val options: List<FindingSeverityOption>
)

data class FindingType(
    val id: String,
    val group: FindingGroup,
    val name: Bilingual,
    val allowsSurfaces: Boolean,
    val severitySet: FindingSeveritySet?,
    val allowedScopes: Set<FindingScope>,
    val toothState: ToothState,
    val noteRequired: Boolean = false,
    val kind: FindingKind = FindingKind.OBSERVATION
)

object FindingCatalog {

    const val CATALOG_VERSION = 1

    // Severity Sets
    val SEVERITY_DEPTH = FindingSeveritySet(
        id = "depth",
        options = listOf(
            FindingSeverityOption("initial", Bilingual("Initial", "أولي")),
            FindingSeverityOption("moderate", Bilingual("Moderate", "متوسط")),
            FindingSeverityOption("deep", Bilingual("Deep", "عميق"))
        )
    )

    val SEVERITY_FRACTURE_LEVEL = FindingSeveritySet(
        id = "fracture_level",
        options = listOf(
            FindingSeverityOption("enamel", Bilingual("Enamel", "مينا")),
            FindingSeverityOption("crown", Bilingual("Crown", "تاج")),
            FindingSeverityOption("crown_root", Bilingual("Crown and root", "تاج وجذر")),
            FindingSeverityOption("root", Bilingual("Root", "جذر"))
        )
    )

    val SEVERITY_GRADE = FindingSeveritySet(
        id = "grade",
        options = listOf(
            FindingSeverityOption("g1", Bilingual("Grade 1", "درجة 1")),
            FindingSeverityOption("g2", Bilingual("Grade 2", "درجة 2")),
            FindingSeverityOption("g3", Bilingual("Grade 3", "درجة 3"))
        )
    )

    val SEVERITY_WEAR_LEVEL = FindingSeveritySet(
        id = "wear_level",
        options = listOf(
            FindingSeverityOption("mild", Bilingual("Mild", "خفيف")),
            FindingSeverityOption("moderate", Bilingual("Moderate", "متوسط")),
            FindingSeverityOption("severe", Bilingual("Severe", "شديد"))
        )
    )

    private val SCOPE_TOOTH_ONLY = setOf(FindingScope.TOOTH)
    private val SCOPE_ALL = setOf(FindingScope.TOOTH, FindingScope.QUADRANT, FindingScope.ARCH, FindingScope.FULL_MOUTH)

    val TYPES: List<FindingType> = listOf(
        // CONDITION Types (20)
        FindingType("caries", FindingGroup.CONDITION, Bilingual("Caries", "نخر"), allowsSurfaces = true, severitySet = SEVERITY_DEPTH, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.CARIES),
        FindingType("secondary_caries", FindingGroup.CONDITION, Bilingual("Recurrent caries", "نخر حول حشو"), allowsSurfaces = true, severitySet = SEVERITY_DEPTH, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.CARIES),
        FindingType("defective_restoration", FindingGroup.CONDITION, Bilingual("Defective restoration", "حشو معيب"), allowsSurfaces = true, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.FILLED),
        FindingType("fracture", FindingGroup.CONDITION, Bilingual("Fracture", "كسر"), allowsSurfaces = false, severitySet = SEVERITY_FRACTURE_LEVEL, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.FRACTURED),
        FindingType("wear", FindingGroup.CONDITION, Bilingual("Tooth wear", "تآكل"), allowsSurfaces = false, severitySet = SEVERITY_WEAR_LEVEL, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.OTHER),
        FindingType("sensitivity", FindingGroup.CONDITION, Bilingual("Sensitivity", "حساسية"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.OTHER),
        FindingType("pulpitis_reversible", FindingGroup.CONDITION, Bilingual("Reversible pulpitis", "التهاب لب عكوس"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.OTHER, kind = FindingKind.DIAGNOSIS),
        FindingType("pulpitis_irreversible", FindingGroup.CONDITION, Bilingual("Irreversible pulpitis", "التهاب لب غير عكوس"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.OTHER, kind = FindingKind.DIAGNOSIS),
        FindingType("pulp_necrosis", FindingGroup.CONDITION, Bilingual("Pulp necrosis", "نخر لب"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.OTHER, kind = FindingKind.DIAGNOSIS),
        FindingType("periapical_lesion", FindingGroup.CONDITION, Bilingual("Periapical lesion or abscess", "آفة حول الذروة أو خراج"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.OTHER, kind = FindingKind.DIAGNOSIS),
        FindingType("mobility", FindingGroup.CONDITION, Bilingual("Mobility", "حركة"), allowsSurfaces = false, severitySet = SEVERITY_GRADE, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.OTHER),
        FindingType("perio_pocket", FindingGroup.CONDITION, Bilingual("Periodontal pocket", "جيب لثوي"), allowsSurfaces = true, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.OTHER, kind = FindingKind.DIAGNOSIS),
        FindingType("recession", FindingGroup.CONDITION, Bilingual("Gingival recession", "انحسار لثة"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.OTHER),
        FindingType("gingivitis", FindingGroup.CONDITION, Bilingual("Gingival inflammation", "التهاب لثة"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_ALL, toothState = ToothState.OTHER, kind = FindingKind.DIAGNOSIS),
        FindingType("calculus", FindingGroup.CONDITION, Bilingual("Calculus", "جير"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_ALL, toothState = ToothState.OTHER),
        FindingType("impacted", FindingGroup.CONDITION, Bilingual("Impacted tooth", "سن مدفون"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.IMPACTED),
        FindingType("unerupted", FindingGroup.CONDITION, Bilingual("Unerupted tooth", "سن لم يبزغ"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.OTHER),
        FindingType("retained_root", FindingGroup.CONDITION, Bilingual("Retained root", "جذر متبقٍ"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.OTHER),
        FindingType("missing", FindingGroup.CONDITION, Bilingual("Missing tooth", "سن مفقود"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.MISSING),
        FindingType("extracted", FindingGroup.CONDITION, Bilingual("Extracted tooth", "سن مخلوع"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.EXTRACTED),

        // EXISTING Types (8)
        FindingType("existing_filling", FindingGroup.EXISTING, Bilingual("Existing filling", "حشو موجود"), allowsSurfaces = true, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.FILLED, kind = FindingKind.EXISTING),
        FindingType("existing_crown", FindingGroup.EXISTING, Bilingual("Existing crown", "تاج موجود"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.CROWN, kind = FindingKind.EXISTING),
        FindingType("existing_rct", FindingGroup.EXISTING, Bilingual("Previous root canal treatment", "عصب معالج سابقاً"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.ROOT_CANAL, kind = FindingKind.EXISTING),
        FindingType("existing_implant", FindingGroup.EXISTING, Bilingual("Implant", "زرعة"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.IMPLANT, kind = FindingKind.EXISTING),
        FindingType("bridge_abutment", FindingGroup.EXISTING, Bilingual("Bridge abutment", "دعامة جسر"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.BRIDGE_UNIT, kind = FindingKind.EXISTING),
        FindingType("bridge_pontic", FindingGroup.EXISTING, Bilingual("Bridge pontic", "وسيط جسر"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.BRIDGE_UNIT, kind = FindingKind.EXISTING),
        FindingType("existing_veneer", FindingGroup.EXISTING, Bilingual("Veneer", "فينير"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_TOOTH_ONLY, toothState = ToothState.CROWN, kind = FindingKind.EXISTING),
        FindingType("other", FindingGroup.EXISTING, Bilingual("Other", "أخرى"), allowsSurfaces = false, severitySet = null, allowedScopes = SCOPE_ALL, toothState = ToothState.OTHER, noteRequired = true, kind = FindingKind.OBSERVATION)
    )

    private val TYPE_MAP: Map<String, FindingType> = TYPES.associateBy { it.id }

    fun getType(id: String): FindingType? = TYPE_MAP[id]

    fun findingsForTooth(findings: List<Finding>, tooth: Int): List<Finding> =
        findings.filter { it.scope != FindingScope.TOOTH || tooth in it.teeth }

    fun diagnoses(): List<FindingType> = TYPES.filter { it.kind == FindingKind.DIAGNOSIS }

    fun activeDiagnosisIds(findings: List<Finding>, tooth: Int): Set<String> =
        findings.filter { it.status == FindingStatus.ACTIVE && tooth in it.teeth && it.typeId in diagnoses().map { d -> d.id } }
            .map { it.typeId }.toSet()

    // Tooth State Priorities (highest first)
    private val STATE_PRIORITY = listOf(
        ToothState.MISSING,
        ToothState.EXTRACTED,
        ToothState.IMPLANT,
        ToothState.BRIDGE_UNIT,
        ToothState.CROWN,
        ToothState.ROOT_CANAL,
        ToothState.FRACTURED,
        ToothState.IMPACTED,
        ToothState.CARIES,
        ToothState.FILLED,
        ToothState.OTHER
    )

    fun deriveToothVisuals(findings: List<Finding>): Map<Int, ToothVisual> {
        val activeToothFindings = findings.filter {
            it.status == FindingStatus.ACTIVE && it.scope == FindingScope.TOOTH
        }
        if (activeToothFindings.isEmpty()) return emptyMap()

        // Group active findings by tooth FDI
        val toothMap = mutableMapOf<Int, MutableList<Finding>>()
        activeToothFindings.forEach { finding ->
            finding.teeth.forEach { fdi ->
                toothMap.getOrPut(fdi) { mutableListOf() }.add(finding)
            }
        }

        val result = mutableMapOf<Int, ToothVisual>()

        toothMap.forEach { (fdi, toothFindings) ->
            // Determine tooth state based on priority
            val states = toothFindings.mapNotNull { f -> getType(f.typeId)?.toothState }
            val bestState = STATE_PRIORITY.firstOrNull { it in states } ?: ToothState.OTHER

            // Check if any finding has a non-blank note
            val hasNote = toothFindings.any { !it.note.isNullOrBlank() }

            // Build surfaces map
            val surfaceMap = mutableMapOf<Surface, SurfaceState>()
            toothFindings.forEach { f ->
                val type = getType(f.typeId)
                if (type != null && type.allowsSurfaces && f.surfaces.isNotEmpty()) {
                    val surfState = when (type.id) {
                        "caries", "secondary_caries" -> SurfaceState.CARIES
                        "existing_filling", "defective_restoration" -> SurfaceState.FILLED
                        else -> null
                    }
                    if (surfState != null) {
                        f.surfaces.forEach { code ->
                            val surfEnum = parseSurfaceCode(code)
                            if (surfEnum != null) {
                                surfaceMap[surfEnum] = surfState
                            }
                        }
                    }
                }
            }

            result[fdi] = ToothVisual(
                fdi = fdi,
                state = bestState,
                hasNote = hasNote,
                surfaces = surfaceMap
            )
        }

        return result
    }

    fun deriveRecordedPresent(findings: List<Finding>): Set<Int> {
        val result = mutableSetOf<Int>()
        findings.forEach { f ->
            if (f.status == FindingStatus.ACTIVE && f.typeId !in listOf("missing", "extracted", "unerupted")) {
                result.addAll(f.teeth)
            }
        }
        return result
    }

    private fun parseSurfaceCode(code: String): Surface? {
        return when (code.uppercase()) {
            "M" -> Surface.MESIAL
            "D" -> Surface.DISTAL
            "O" -> Surface.OCCLUSAL_INCISAL
            "B" -> Surface.BUCCAL_FACIAL
            "L" -> Surface.LINGUAL_PALATAL
            else -> null
        }
    }
}
