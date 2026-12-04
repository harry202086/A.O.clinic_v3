package com.aoclinic.app.domain.model

enum class DraftState {
    READY,
    NEEDS_SELECTION,
    NO_PRICE,
    INACTIVE
}

data class PlanItemDraft(
    val familyId: String,
    val selections: Map<String, String>,
    val teeth: List<Int>,
    val scope: FindingScope,
    val arch: String? = null,
    val quadrant: Int? = null,
    val unitsCount: Int? = null,
    val priceAmount: Double? = null,
    val priceBreakdown: String? = null,
    val draftState: DraftState,
    val manualPrice: Double? = null,
    val manualPriceReason: String? = null,
    val note: String? = null,
    val findingIds: List<String> = emptyList()
)

object PlanBuilder {

    private val NO_TOOTH_FAMILIES = setOf(
        "exam",
        "xray",
        "scaling_polish"
    )

    fun buildDrafts(
        family: PriceFamily,
        teeth: List<Int>,
        selections: Map<String, String>,
        rows: Map<String, PriceRow>,
        isArabic: Boolean,
        ctx: PlanContext? = null,
        findingIds: List<String> = emptyList()
    ): List<PlanItemDraft> {
        val drafts = mutableListOf<PlanItemDraft>()
        val effectiveTeeth = if (ctx != null) {
            PlanRules.applicability(family.id, teeth, ctx).applicable
        } else {
            teeth
        }

        when {
            // 1. Families without any tooth (exam, xray, scaling_polish)
            family.id in NO_TOOTH_FAMILIES -> {
                val draft = createAndResolveDraft(
                    family = family,
                    selections = selections,
                    teeth = emptyList(),
                    scope = FindingScope.FULL_MOUTH,
                    arch = null,
                    quadrant = null,
                    unitsCount = 1,
                    rows = rows,
                    isArabic = isArabic,
                    findingIds = findingIds
                )
                drafts.add(draft)
            }

            // 2. deep_scaling: quadrant per distinct quadrant, or FULL_MOUTH units=4 when no teeth
            family.id == "deep_scaling" -> {
                if (effectiveTeeth.isNotEmpty()) {
                    val distinctQuads = effectiveTeeth.map {
                        val q = (it / 10) % 4
                        if (q == 0) 4 else q
                    }.distinct().sorted()

                    distinctQuads.forEach { qVal ->
                        val draft = createAndResolveDraft(
                            family = family,
                            selections = selections,
                            teeth = emptyList(),
                            scope = FindingScope.QUADRANT,
                            arch = null,
                            quadrant = qVal,
                            unitsCount = 1,
                            rows = rows,
                            isArabic = isArabic,
                            findingIds = findingIds
                        )
                        drafts.add(draft)
                    }
                } else {
                    val draft = createAndResolveDraft(
                        family = family,
                        selections = selections,
                        teeth = emptyList(),
                        scope = FindingScope.FULL_MOUTH,
                        arch = null,
                        quadrant = null,
                        unitsCount = 4,
                        rows = rows,
                        isArabic = isArabic,
                        findingIds = findingIds
                    )
                    drafts.add(draft)
                }
            }

            // 3. complete_denture: scope ARCH
            family.id == "complete_denture" -> {
                val archSelectionStr = selections["arch"] ?: "upper"
                val archesToCreate = if (archSelectionStr.contains("upper") && archSelectionStr.contains("lower")) {
                    listOf("UPPER", "LOWER")
                } else if (archSelectionStr.equals("lower", ignoreCase = true)) {
                    listOf("LOWER")
                } else if (archSelectionStr.equals("upper,lower", ignoreCase = true)) {
                    listOf("UPPER", "LOWER")
                } else {
                    listOf(if (archSelectionStr.equals("lower", ignoreCase = true)) "LOWER" else "UPPER")
                }

                archesToCreate.forEach { archVal ->
                    val selMap = selections.toMutableMap()
                    selMap["arch"] = archVal.lowercase()
                    val draft = createAndResolveDraft(
                        family = family,
                        selections = selMap,
                        teeth = emptyList(),
                        scope = FindingScope.ARCH,
                        arch = archVal,
                        quadrant = null,
                        unitsCount = 1,
                        rows = rows,
                        isArabic = isArabic,
                        findingIds = findingIds
                    )
                    drafts.add(draft)
                }
            }

            // 4. GROUPED families (bridge_unit, partial_denture)
            family.id == "bridge_unit" || family.id == "partial_denture" -> {
                val units = if (family.id == "partial_denture") {
                    selections["missing_count"]?.toIntOrNull() ?: effectiveTeeth.size.coerceAtLeast(1)
                } else {
                    effectiveTeeth.size.coerceAtLeast(1)
                }

                val selMap = selections.filterKeys { it != "missing_count" }

                val draft = createAndResolveDraft(
                    family = family,
                    selections = selMap,
                    teeth = effectiveTeeth,
                    scope = FindingScope.TOOTH,
                    arch = null,
                    quadrant = null,
                    unitsCount = units,
                    rows = rows,
                    isArabic = isArabic,
                    findingIds = findingIds
                )
                drafts.add(draft)
            }

            // 5. denture_repair: one joint treatment, no teeth
            family.id == "denture_repair" -> {
                val draft = createAndResolveDraft(
                    family = family,
                    selections = selections,
                    teeth = emptyList(),
                    scope = FindingScope.FULL_MOUTH,
                    arch = null,
                    quadrant = null,
                    unitsCount = 1,
                    rows = rows,
                    isArabic = isArabic,
                    findingIds = findingIds
                )
                drafts.add(draft)
            }

            // 6. Default: ONE draft per tooth (includes TOOTH and TOOTH_ADDON families)
            else -> {
                effectiveTeeth.forEach { fdi ->
                    val draftSelections = selections.toMutableMap()

                    // Auto-fill tooth-group dimension if present and not already selected
                    val toothDimId = family.dimensionIds.firstOrNull { it.startsWith("tooth") }
                    if (toothDimId != null && !draftSelections.containsKey(toothDimId)) {
                        val group = toothGroupOf(fdi)
                        if (group != null) {
                            val groupValId = group.name.lowercase()
                            val dim = PriceCatalog.dimensionById(toothDimId)
                            if (dim != null && dim.values.any { it.id == groupValId }) {
                                draftSelections[toothDimId] = groupValId
                            }
                        }
                    }

                    val draft = createAndResolveDraft(
                        family = family,
                        selections = draftSelections,
                        teeth = listOf(fdi),
                        scope = FindingScope.TOOTH,
                        arch = null,
                        quadrant = null,
                        unitsCount = 1,
                        rows = rows,
                        isArabic = isArabic,
                        findingIds = findingIds
                    )
                    drafts.add(draft)
                }
            }
        }

        return drafts
    }

    private fun createAndResolveDraft(
        family: PriceFamily,
        selections: Map<String, String>,
        teeth: List<Int>,
        scope: FindingScope,
        arch: String?,
        quadrant: Int?,
        unitsCount: Int?,
        rows: Map<String, PriceRow>,
        isArabic: Boolean,
        findingIds: List<String> = emptyList()
    ): PlanItemDraft {
        val resolution = PriceResolver.resolve(
            family = family,
            selections = selections,
            rows = rows,
            toothNumbers = teeth,
            unitsCount = unitsCount ?: 1,
            isArabic = isArabic
        )

        return when (resolution) {
            is PriceResolution.Priced -> {
                PlanItemDraft(
                    familyId = family.id,
                    selections = selections,
                    teeth = teeth,
                    scope = scope,
                    arch = arch,
                    quadrant = quadrant,
                    unitsCount = unitsCount,
                    priceAmount = resolution.amount,
                    priceBreakdown = resolution.breakdown,
                    draftState = DraftState.READY,
                    findingIds = findingIds
                )
            }
            is PriceResolution.NeedsSelection -> {
                PlanItemDraft(
                    familyId = family.id,
                    selections = selections,
                    teeth = teeth,
                    scope = scope,
                    arch = arch,
                    quadrant = quadrant,
                    unitsCount = unitsCount,
                    priceAmount = null,
                    priceBreakdown = null,
                    draftState = DraftState.NEEDS_SELECTION,
                    findingIds = findingIds
                )
            }
            is PriceResolution.NoPrice -> {
                PlanItemDraft(
                    familyId = family.id,
                    selections = selections,
                    teeth = teeth,
                    scope = scope,
                    arch = arch,
                    quadrant = quadrant,
                    unitsCount = unitsCount,
                    priceAmount = null,
                    priceBreakdown = null,
                    draftState = DraftState.NO_PRICE,
                    findingIds = findingIds
                )
            }
            is PriceResolution.Inactive -> {
                PlanItemDraft(
                    familyId = family.id,
                    selections = selections,
                    teeth = teeth,
                    scope = scope,
                    arch = arch,
                    quadrant = quadrant,
                    unitsCount = unitsCount,
                    priceAmount = null,
                    priceBreakdown = null,
                    draftState = DraftState.INACTIVE,
                    findingIds = findingIds
                )
            }
        }
    }
}
