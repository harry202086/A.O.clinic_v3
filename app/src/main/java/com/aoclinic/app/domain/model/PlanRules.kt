package com.aoclinic.app.domain.model

enum class RuleLevel {
    HIDDEN,
    WARN,
    INFO
}

data class RuleFlag(
    val code: String,
    val level: RuleLevel,
    val args: List<String> = emptyList()
)

enum class DentitionTarget {
    PERMANENT,
    PRIMARY,
    BOTH,
    NONE_TOOTH_FREE
}

enum class FamilyKind {
    TOOTH,
    TOOTH_ADDON,
    ARCH,
    GENERAL
}

data class NotApplicableTooth(
    val fdi: Int,
    val reasonCode: String
)

data class ApplicabilityResult(
    val applicable: List<Int>,
    val notApplicable: List<NotApplicableTooth>
)

data class ToothFacts(
    val fdi: Int,
    val isPrimaryTooth: Boolean,
    val isAbsent: Boolean,
    val isImpacted: Boolean,
    val isUnerupted: Boolean,
    val isRetainedRoot: Boolean,
    val hasExistingCrown: Boolean,
    val hasExistingRct: Boolean,
    val hasExistingImplant: Boolean,
    val hasBridgeUnit: Boolean,
    val activeFindingTypes: Set<String>,
    val plannedFamilies: Map<String, Set<PlanItemStatus>>,
    val completedFamilies: Set<String>
)

data class MedicalContext(
    val dummy: Unit = Unit
)

data class PlanContext(
    val ageYears: Int,
    val facts: Map<Int, ToothFacts>,
    val selectableTeeth: SelectableTeeth
) {
    companion object {
        fun build(
            ageYears: Int,
            findings: List<Finding>,
            planItems: List<PlanItem>,
            overrides: Set<Int> = emptySet(),
            visuals: Map<Int, ToothVisual> = emptyMap()
        ): PlanContext {
            val selectable = SelectableTeeth.compute(ageYears, overrides, visuals)

            val activeFindings = findings.filter { it.status == FindingStatus.ACTIVE }
            val activeFindingsByTooth = mutableMapOf<Int, MutableSet<String>>()
            activeFindings.forEach { f ->
                if (f.scope == FindingScope.TOOTH) {
                    f.teeth.forEach { t ->
                        activeFindingsByTooth.getOrPut(t) { mutableSetOf() }.add(f.typeId)
                    }
                }
            }

            val validPlanItems = planItems.filter {
                it.status != PlanItemStatus.CANCELLED && it.status != PlanItemStatus.DECLINED
            }
            val plannedFamiliesByTooth = mutableMapOf<Int, MutableMap<String, MutableSet<PlanItemStatus>>>()
            val completedFamiliesByTooth = mutableMapOf<Int, MutableSet<String>>()

            validPlanItems.forEach { item ->
                item.teeth.forEach { t ->
                    val familyMap = plannedFamiliesByTooth.getOrPut(t) { mutableMapOf() }
                    familyMap.getOrPut(item.familyId) { mutableSetOf() }.add(item.status)
                    if (item.status == PlanItemStatus.COMPLETED) {
                        completedFamiliesByTooth.getOrPut(t) { mutableSetOf() }.add(item.familyId)
                    }
                }
            }

            val allFdis = ToothDentitionRules.UPPER_PERM + ToothDentitionRules.LOWER_PERM +
                    ToothDentitionRules.UPPER_PRIM + ToothDentitionRules.LOWER_PRIM

            val factsMap = allFdis.associateWith { fdi ->
                val fTypes = activeFindingsByTooth[fdi].orEmpty()
                val isPrimary = fdi >= 50
                val isAbsent = "missing" in fTypes || "extracted" in fTypes
                val isImpacted = "impacted" in fTypes
                val isUnerupted = "unerupted" in fTypes
                val isRetainedRoot = "retained_root" in fTypes
                val hasCrown = "existing_crown" in fTypes || "existing_veneer" in fTypes
                val hasRct = "existing_rct" in fTypes
                val hasImplant = "existing_implant" in fTypes
                val hasBridge = "bridge_abutment" in fTypes || "bridge_pontic" in fTypes

                ToothFacts(
                    fdi = fdi,
                    isPrimaryTooth = isPrimary,
                    isAbsent = isAbsent,
                    isImpacted = isImpacted,
                    isUnerupted = isUnerupted,
                    isRetainedRoot = isRetainedRoot,
                    hasExistingCrown = hasCrown,
                    hasExistingRct = hasRct,
                    hasExistingImplant = hasImplant,
                    hasBridgeUnit = hasBridge,
                    activeFindingTypes = fTypes,
                    plannedFamilies = plannedFamiliesByTooth[fdi].orEmpty(),
                    completedFamilies = completedFamiliesByTooth[fdi].orEmpty()
                )
            }

            return PlanContext(
                ageYears = ageYears,
                facts = factsMap,
                selectableTeeth = selectable
            )
        }
    }
}

data class FamilyRuleDef(
    val familyId: String,
    val kind: FamilyKind,
    val dentition: DentitionTarget,
    val teethRequired: Boolean
)

object FamilyRules {
    val DEFS: Map<String, FamilyRuleDef> = mapOf(
        "endo_rct" to FamilyRuleDef("endo_rct", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "endo_retreat" to FamilyRuleDef("endo_retreat", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "endo_apexification" to FamilyRuleDef("endo_apexification", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "endo_apexogenesis" to FamilyRuleDef("endo_apexogenesis", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "endo_revasc" to FamilyRuleDef("endo_revasc", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "vpt_direct_cap" to FamilyRuleDef("vpt_direct_cap", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "vpt_partial_pulpotomy" to FamilyRuleDef("vpt_partial_pulpotomy", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "vpt_adult_pulpotomy" to FamilyRuleDef("vpt_adult_pulpotomy", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "endo_emergency" to FamilyRuleDef("endo_emergency", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "apicoectomy" to FamilyRuleDef("apicoectomy", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "build_up" to FamilyRuleDef("build_up", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "post" to FamilyRuleDef("post", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "veneer" to FamilyRuleDef("veneer", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "indirect_restoration" to FamilyRuleDef("indirect_restoration", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "impacted_extraction" to FamilyRuleDef("impacted_extraction", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "crown_single" to FamilyRuleDef("crown_single", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "bridge_unit" to FamilyRuleDef("bridge_unit", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),
        "partial_denture" to FamilyRuleDef("partial_denture", FamilyKind.TOOTH, DentitionTarget.PERMANENT, true),

        "endo_extra_canal" to FamilyRuleDef("endo_extra_canal", FamilyKind.TOOTH_ADDON, DentitionTarget.PERMANENT, true),
        "apicoectomy_extra_root" to FamilyRuleDef("apicoectomy_extra_root", FamilyKind.TOOTH_ADDON, DentitionTarget.PERMANENT, true),

        "pedo_pulpotomy" to FamilyRuleDef("pedo_pulpotomy", FamilyKind.TOOTH, DentitionTarget.PRIMARY, true),
        "pedo_pulpectomy" to FamilyRuleDef("pedo_pulpectomy", FamilyKind.TOOTH, DentitionTarget.PRIMARY, true),

        "filling_direct" to FamilyRuleDef("filling_direct", FamilyKind.TOOTH, DentitionTarget.BOTH, true),
        "extraction" to FamilyRuleDef("extraction", FamilyKind.TOOTH, DentitionTarget.BOTH, true),

        "complete_denture" to FamilyRuleDef("complete_denture", FamilyKind.ARCH, DentitionTarget.NONE_TOOTH_FREE, false),
        "denture_repair" to FamilyRuleDef("denture_repair", FamilyKind.ARCH, DentitionTarget.NONE_TOOTH_FREE, false),

        "exam" to FamilyRuleDef("exam", FamilyKind.GENERAL, DentitionTarget.NONE_TOOTH_FREE, false),
        "xray" to FamilyRuleDef("xray", FamilyKind.GENERAL, DentitionTarget.NONE_TOOTH_FREE, false),
        "scaling_polish" to FamilyRuleDef("scaling_polish", FamilyKind.GENERAL, DentitionTarget.NONE_TOOTH_FREE, false),
        "deep_scaling" to FamilyRuleDef("deep_scaling", FamilyKind.GENERAL, DentitionTarget.NONE_TOOTH_FREE, false)
    )

    fun get(familyId: String): FamilyRuleDef = DEFS[familyId] ?: FamilyRuleDef(familyId, FamilyKind.TOOTH, DentitionTarget.BOTH, true)
}

object PlanRules {

    fun applicability(
        familyId: String,
        teeth: List<Int>,
        ctx: PlanContext,
        scope: FindingScope = FindingScope.TOOTH,
        selections: Map<String, String> = emptyMap()
    ): ApplicabilityResult {
        val def = FamilyRules.get(familyId)
        if (def.kind == FamilyKind.GENERAL) {
            return ApplicabilityResult(applicable = teeth, notApplicable = emptyList())
        }

        if (def.kind == FamilyKind.ARCH) {
            val hasPerm = teeth.any { it < 50 } || scope == FindingScope.ARCH || scope == FindingScope.FULL_MOUTH || scope == FindingScope.QUADRANT
            if (ctx.ageYears >= 12 && hasPerm) {
                return ApplicabilityResult(applicable = teeth, notApplicable = emptyList())
            } else {
                val notApp = teeth.map { NotApplicableTooth(it, "NO_PERMANENT_TEETH") }.ifEmpty { listOf(NotApplicableTooth(0, "NO_PERMANENT_TEETH")) }
                return ApplicabilityResult(applicable = emptyList(), notApplicable = notApp)
            }
        }

        val applicable = mutableListOf<Int>()
        val notApplicable = mutableListOf<NotApplicableTooth>()
        val implantExemptFamilies = setOf("crown_single", "bridge_unit", "partial_denture", "extraction")

        for (fdi in teeth) {
            val isPrimary = fdi >= 50
            if (def.dentition == DentitionTarget.PERMANENT && isPrimary) {
                notApplicable.add(NotApplicableTooth(fdi, "WRONG_DENTITION_PRIMARY"))
                continue
            }
            if (def.dentition == DentitionTarget.PRIMARY && !isPrimary) {
                notApplicable.add(NotApplicableTooth(fdi, "WRONG_DENTITION_PERMANENT"))
                continue
            }

            val fact = ctx.facts[fdi]
            val isAbsent = fact?.isAbsent == true || fdi !in ctx.selectableTeeth.all
            if (isAbsent && familyId != "bridge_unit" && familyId != "partial_denture") {
                notApplicable.add(NotApplicableTooth(fdi, "TOOTH_ABSENT"))
                continue
            }

            if (fact?.hasExistingImplant == true && familyId !in implantExemptFamilies) {
                notApplicable.add(NotApplicableTooth(fdi, "TOOTH_IS_IMPLANT"))
                continue
            }

            if (def.kind == FamilyKind.TOOTH_ADDON) {
                if (isPrimary) {
                    notApplicable.add(NotApplicableTooth(fdi, "WRONG_DENTITION_PRIMARY"))
                    continue
                }
                if (isAbsent) {
                    notApplicable.add(NotApplicableTooth(fdi, "TOOTH_ABSENT"))
                    continue
                }
                if (fact?.hasExistingImplant == true) {
                    notApplicable.add(NotApplicableTooth(fdi, "TOOTH_IS_IMPLANT"))
                    continue
                }
                if (fact?.isRetainedRoot == true) {
                    notApplicable.add(NotApplicableTooth(fdi, "TOOTH_ABSENT"))
                    continue
                }
            }

            var valueNotAllowed = false
            for ((dimId, valId) in selections) {
                if (DimensionRules.allowed(familyId, dimId, valId, fdi) == DimensionVerdict.IMPOSSIBLE) {
                    valueNotAllowed = true
                    break
                }
            }
            if (valueNotAllowed) {
                notApplicable.add(NotApplicableTooth(fdi, "VALUE_NOT_ALLOWED"))
                continue
            }

            applicable.add(fdi)
        }

        return ApplicabilityResult(applicable, notApplicable)
    }

    fun flags(
        familyId: String,
        selections: Map<String, String>,
        teeth: List<Int>,
        scope: FindingScope,
        ageYears: Int,
        priceInfo: Triple<Double?, Double?, String?>? = null,
        ctx: PlanContext,
        medical: MedicalContext = MedicalContext()
    ): List<RuleFlag> {
        val flags = mutableListOf<RuleFlag>()

        for (fdi in teeth) {
            val tf = ctx.facts[fdi] ?: continue

            for ((dimId, valId) in selections) {
                if (DimensionRules.allowed(familyId, dimId, valId, fdi) == DimensionVerdict.UNUSUAL) {
                    val dim = PriceCatalog.dimensionById(dimId)
                    val valObj = dim?.values?.firstOrNull { it.id == valId }
                    val label = valObj?.label?.en ?: valId
                    flags.add(RuleFlag("dimension_unusual", RuleLevel.WARN, listOf(label)))
                }
            }

            if (familyId == "indirect_restoration" && selections["indirect_coverage"] == "endocrown") {
                val hasRct = tf.hasExistingRct ||
                        "endo_rct" in tf.completedFamilies ||
                        "endo_retreat" in tf.completedFamilies ||
                        tf.plannedFamilies.containsKey("endo_rct") ||
                        tf.plannedFamilies.containsKey("endo_retreat")
                if (!hasRct) {
                    flags.add(RuleFlag("endocrown_without_rct", RuleLevel.WARN))
                }
            }

            val endoPlannedOrCompleted = "endo_rct" in tf.plannedFamilies.keys ||
                    "endo_retreat" in tf.plannedFamilies.keys ||
                    "endo_rct" in tf.completedFamilies ||
                    "endo_retreat" in tf.completedFamilies ||
                    tf.hasExistingRct

            // 1. already_rct
            if (familyId == "endo_rct") {
                val hasCompletedOrActiveEndo = tf.hasExistingRct ||
                        "endo_rct" in tf.completedFamilies ||
                        "endo_retreat" in tf.completedFamilies ||
                        tf.plannedFamilies["endo_rct"]?.any { it == PlanItemStatus.ACCEPTED || it == PlanItemStatus.IN_PROGRESS || it == PlanItemStatus.COMPLETED } == true ||
                        tf.plannedFamilies["endo_retreat"]?.any { it == PlanItemStatus.ACCEPTED || it == PlanItemStatus.IN_PROGRESS || it == PlanItemStatus.COMPLETED } == true
                if (hasCompletedOrActiveEndo) {
                    flags.add(RuleFlag("already_rct", RuleLevel.WARN))
                }
            }

            // 2. retreat_without_rct
            if (familyId == "endo_retreat") {
                val hasPrior = tf.hasExistingRct || "endo_rct" in tf.completedFamilies
                if (!hasPrior) {
                    flags.add(RuleFlag("retreat_without_rct", RuleLevel.WARN))
                }
            }

            // 3. addon_without_base
            if (familyId == "endo_extra_canal") {
                val hasBaseEndo = tf.hasExistingRct ||
                        "endo_rct" in tf.completedFamilies ||
                        "endo_retreat" in tf.completedFamilies ||
                        "endo_emergency" in tf.completedFamilies ||
                        tf.plannedFamilies.containsKey("endo_rct") ||
                        tf.plannedFamilies.containsKey("endo_retreat") ||
                        tf.plannedFamilies.containsKey("endo_emergency")
                if (!hasBaseEndo) {
                    flags.add(RuleFlag("addon_without_base", RuleLevel.WARN))
                }
            }
            if (familyId == "apicoectomy_extra_root") {
                val hasBaseApico = "apicoectomy" in tf.completedFamilies || tf.plannedFamilies.containsKey("apicoectomy")
                if (!hasBaseApico) {
                    flags.add(RuleFlag("addon_without_base", RuleLevel.WARN))
                }
            }

            // 4. vpt_not_suitable
            if (familyId.startsWith("vpt_")) {
                if ("pulpitis_irreversible" in tf.activeFindingTypes ||
                    "pulp_necrosis" in tf.activeFindingTypes ||
                    "periapical_lesion" in tf.activeFindingTypes
                ) {
                    flags.add(RuleFlag("vpt_not_suitable", RuleLevel.WARN))
                }
            }

            // 5. vpt_on_rct
            if (familyId.startsWith("vpt_")) {
                if (endoPlannedOrCompleted) {
                    flags.add(RuleFlag("vpt_on_rct", RuleLevel.WARN))
                }
            }

            // 6. pedo_pulpotomy_necrotic
            if (familyId == "pedo_pulpotomy") {
                if ("pulp_necrosis" in tf.activeFindingTypes || "periapical_lesion" in tf.activeFindingTypes) {
                    flags.add(RuleFlag("pedo_pulpotomy_necrotic", RuleLevel.WARN))
                }
            }

            // 7. apico_without_lesion
            if (familyId == "apicoectomy") {
                if ("periapical_lesion" !in tf.activeFindingTypes && !tf.hasExistingRct && "endo_rct" !in tf.completedFamilies) {
                    flags.add(RuleFlag("apico_without_lesion", RuleLevel.WARN))
                }
            }

            // 8. impacted_without_finding
            if (familyId == "impacted_extraction") {
                if (!tf.isImpacted) {
                    flags.add(RuleFlag("impacted_without_finding", RuleLevel.WARN))
                }
            }

            // 9. filling_on_crown
            if (familyId == "filling_direct") {
                if (tf.hasExistingCrown || "crown_single" in tf.completedFamilies) {
                    flags.add(RuleFlag("filling_on_crown", RuleLevel.WARN))
                }
            }

            // 10. crown_needs_rct
            if (familyId in listOf("crown_single", "build_up", "post", "indirect_restoration")) {
                val pulpCompromised = "pulpitis_irreversible" in tf.activeFindingTypes ||
                        "pulp_necrosis" in tf.activeFindingTypes ||
                        "periapical_lesion" in tf.activeFindingTypes
                if (pulpCompromised && !endoPlannedOrCompleted) {
                    flags.add(RuleFlag("crown_needs_rct", RuleLevel.WARN))
                }
            }

            // 11. crown_needs_caries_tx
            if (familyId == "crown_single") {
                val hasCaries = "caries" in tf.activeFindingTypes || "secondary_caries" in tf.activeFindingTypes
                val hasFillingOrEndo = "filling_direct" in tf.plannedFamilies.keys ||
                        "filling_direct" in tf.completedFamilies ||
                        endoPlannedOrCompleted
                if (hasCaries && !hasFillingOrEndo) {
                    flags.add(RuleFlag("crown_needs_caries_tx", RuleLevel.WARN))
                }
            }

            // 12. post_without_rct
            if (familyId == "post") {
                if (!endoPlannedOrCompleted) {
                    flags.add(RuleFlag("post_without_rct", RuleLevel.WARN))
                }
            }

            // 13. veneer_posterior
            if (familyId == "veneer") {
                val slot = fdi % 10
                if (slot in 6..8) {
                    flags.add(RuleFlag("veneer_posterior", RuleLevel.WARN))
                }
            }

            // 14. procedure_on_unerupted
            val isEndoOrVpt = familyId.startsWith("endo_") || familyId.startsWith("vpt_")
            val isRestorativeOrEndoFamily = isEndoOrVpt || familyId in listOf("filling_direct", "crown_single", "veneer", "post", "build_up", "indirect_restoration", "apicoectomy")
            if (isRestorativeOrEndoFamily && (tf.isUnerupted || tf.isImpacted)) {
                flags.add(RuleFlag("procedure_on_unerupted", RuleLevel.WARN))
            }

            // 15. procedure_on_retained_root
            if (isRestorativeOrEndoFamily && tf.isRetainedRoot) {
                flags.add(RuleFlag("procedure_on_retained_root", RuleLevel.WARN))
            }

            // 16. conflict_extraction
            if (familyId != "extraction") {
                if ("extraction" in tf.plannedFamilies.keys) {
                    flags.add(RuleFlag("conflict_extraction", RuleLevel.WARN))
                }
            }

            // 17. sequence_rct_first
            if (familyId in listOf("crown_single", "build_up", "post", "indirect_restoration")) {
                val endoStatuses = tf.plannedFamilies["endo_rct"].orEmpty() + tf.plannedFamilies["endo_retreat"].orEmpty()
                if (PlanItemStatus.PROPOSED in endoStatuses || PlanItemStatus.ACCEPTED in endoStatuses) {
                    flags.add(RuleFlag("sequence_rct_first", RuleLevel.INFO))
                }
            }

            // 18. extraction_replacement_hint
            if (familyId == "extraction") {
                flags.add(RuleFlag("extraction_replacement_hint", RuleLevel.INFO))
            }
        }

        // Global / Selection-level flags

        // 19. immature_only
        if (familyId in listOf("endo_apexification", "endo_apexogenesis", "endo_revasc")) {
            if (ageYears >= 18) {
                flags.add(RuleFlag("immature_only", RuleLevel.WARN))
            }
        }

        // 20. denture_young
        if (familyId in listOf("complete_denture", "denture_repair")) {
            if (ageYears < 18) {
                flags.add(RuleFlag("denture_young", RuleLevel.WARN))
            }
        }

        // 21. bridge_no_pontic & bridge_not_contiguous
        if (familyId == "bridge_unit") {
            val hasAbsent = teeth.any { ctx.facts[it]?.isAbsent == true }
            if (!hasAbsent) {
                flags.add(RuleFlag("bridge_no_pontic", RuleLevel.WARN))
            }

            if (teeth.size >= 2) {
                val isContiguousUpper = isContiguousInRow(teeth, ToothDentitionRules.UPPER_PERM)
                val isContiguousLower = isContiguousInRow(teeth, ToothDentitionRules.LOWER_PERM)
                if (!isContiguousUpper && !isContiguousLower) {
                    flags.add(RuleFlag("bridge_not_contiguous", RuleLevel.WARN))
                }
            }
        }

        // 22. partial_teeth_present
        if (familyId == "partial_denture") {
            val hasPresent = teeth.any { ctx.facts[it]?.isAbsent == false }
            if (hasPresent) {
                flags.add(RuleFlag("partial_teeth_present", RuleLevel.WARN))
            }
        }

        // 23. complete_denture_many_teeth
        if (familyId == "complete_denture") {
            val archSel = selections["arch"] ?: "upper"
            val presentCount = if (archSel.contains("lower")) {
                ctx.selectableTeeth.lowerPerm.size
            } else {
                ctx.selectableTeeth.upperPerm.size
            }
            if (presentCount > 4) {
                flags.add(RuleFlag("complete_denture_many_teeth", RuleLevel.WARN))
            }
        }

        // 24. Price flags
        if (priceInfo != null) {
            val (manualPrice, listPrice, listPriceFormatted) = priceInfo
            if (manualPrice != null) {
                if (manualPrice == 0.0) {
                    flags.add(RuleFlag("price_zero", RuleLevel.WARN))
                }
                if (listPrice != null && listPrice > 0.0) {
                    if (manualPrice > 2.0 * listPrice || manualPrice < 0.5 * listPrice) {
                        val fmt = listPriceFormatted ?: "${listPrice.toInt()} EGP"
                        flags.add(RuleFlag("price_far_from_list", RuleLevel.WARN, listOf(fmt)))
                    }
                }
            }
        }

        return flags.distinct()
    }

    private fun isContiguousInRow(teeth: List<Int>, row: List<Int>): Boolean {
        if (teeth.none { it in row }) return false
        val indices = teeth.mapNotNull { t -> row.indexOf(t).takeIf { it != -1 } }.sorted()
        if (indices.size != teeth.size) return false
        for (i in 0 until indices.size - 1) {
            if (indices[i + 1] != indices[i] + 1) return false
        }
        return true
    }
}
