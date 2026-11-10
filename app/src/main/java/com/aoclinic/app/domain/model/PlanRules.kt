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
    val dentition: DentitionTarget,
    val teethRequired: Boolean
)

object FamilyRules {
    val DEFS: Map<String, FamilyRuleDef> = mapOf(
        "endo_rct" to FamilyRuleDef("endo_rct", DentitionTarget.PERMANENT, true),
        "endo_retreat" to FamilyRuleDef("endo_retreat", DentitionTarget.PERMANENT, true),
        "endo_apexification" to FamilyRuleDef("endo_apexification", DentitionTarget.PERMANENT, true),
        "endo_apexogenesis" to FamilyRuleDef("endo_apexogenesis", DentitionTarget.PERMANENT, true),
        "endo_revasc" to FamilyRuleDef("endo_revasc", DentitionTarget.PERMANENT, true),
        "vpt_direct_cap" to FamilyRuleDef("vpt_direct_cap", DentitionTarget.PERMANENT, true),
        "vpt_partial_pulpotomy" to FamilyRuleDef("vpt_partial_pulpotomy", DentitionTarget.PERMANENT, true),
        "vpt_adult_pulpotomy" to FamilyRuleDef("vpt_adult_pulpotomy", DentitionTarget.PERMANENT, true),
        "endo_emergency" to FamilyRuleDef("endo_emergency", DentitionTarget.PERMANENT, true),
        "apicoectomy" to FamilyRuleDef("apicoectomy", DentitionTarget.PERMANENT, true),
        "build_up" to FamilyRuleDef("build_up", DentitionTarget.PERMANENT, true),
        "post" to FamilyRuleDef("post", DentitionTarget.PERMANENT, true),
        "veneer" to FamilyRuleDef("veneer", DentitionTarget.PERMANENT, true),
        "indirect_restoration" to FamilyRuleDef("indirect_restoration", DentitionTarget.PERMANENT, true),
        "impacted_extraction" to FamilyRuleDef("impacted_extraction", DentitionTarget.PERMANENT, true),
        "crown_single" to FamilyRuleDef("crown_single", DentitionTarget.PERMANENT, true),
        "bridge_unit" to FamilyRuleDef("bridge_unit", DentitionTarget.PERMANENT, true),
        "partial_denture" to FamilyRuleDef("partial_denture", DentitionTarget.PERMANENT, true),

        "pedo_pulpotomy" to FamilyRuleDef("pedo_pulpotomy", DentitionTarget.PRIMARY, true),
        "pedo_pulpectomy" to FamilyRuleDef("pedo_pulpectomy", DentitionTarget.PRIMARY, true),

        "filling_direct" to FamilyRuleDef("filling_direct", DentitionTarget.BOTH, true),
        "extraction" to FamilyRuleDef("extraction", DentitionTarget.BOTH, true),

        "complete_denture" to FamilyRuleDef("complete_denture", DentitionTarget.NONE_TOOTH_FREE, false),
        "exam" to FamilyRuleDef("exam", DentitionTarget.NONE_TOOTH_FREE, false),
        "xray" to FamilyRuleDef("xray", DentitionTarget.NONE_TOOTH_FREE, false),
        "endo_extra_canal" to FamilyRuleDef("endo_extra_canal", DentitionTarget.NONE_TOOTH_FREE, false),
        "apicoectomy_extra_root" to FamilyRuleDef("apicoectomy_extra_root", DentitionTarget.NONE_TOOTH_FREE, false),
        "denture_repair" to FamilyRuleDef("denture_repair", DentitionTarget.NONE_TOOTH_FREE, false)
    )

    fun get(familyId: String): FamilyRuleDef = DEFS[familyId] ?: FamilyRuleDef(familyId, DentitionTarget.BOTH, true)
}

object PlanRules {

    fun applicability(
        familyId: String,
        teeth: List<Int>,
        ctx: PlanContext
    ): ApplicabilityResult {
        val def = FamilyRules.get(familyId)
        if (def.dentition == DentitionTarget.NONE_TOOTH_FREE) {
            return ApplicabilityResult(applicable = teeth, notApplicable = emptyList())
        }

        val applicable = mutableListOf<Int>()
        val notApplicable = mutableListOf<NotApplicableTooth>()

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

        // Tooth-level flags
        for (fdi in teeth) {
            val tf = ctx.facts[fdi] ?: continue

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

            // 3. vpt_not_suitable
            if (familyId.startsWith("vpt_")) {
                if ("pulpitis_irreversible" in tf.activeFindingTypes ||
                    "pulp_necrosis" in tf.activeFindingTypes ||
                    "periapical_lesion" in tf.activeFindingTypes
                ) {
                    flags.add(RuleFlag("vpt_not_suitable", RuleLevel.WARN))
                }
            }

            // 4. vpt_on_rct
            if (familyId.startsWith("vpt_")) {
                if (endoPlannedOrCompleted) {
                    flags.add(RuleFlag("vpt_on_rct", RuleLevel.WARN))
                }
            }

            // 5. pedo_pulpotomy_necrotic
            if (familyId == "pedo_pulpotomy") {
                if ("pulp_necrosis" in tf.activeFindingTypes || "periapical_lesion" in tf.activeFindingTypes) {
                    flags.add(RuleFlag("pedo_pulpotomy_necrotic", RuleLevel.WARN))
                }
            }

            // 6. apico_without_lesion
            if (familyId == "apicoectomy") {
                if ("periapical_lesion" !in tf.activeFindingTypes && !tf.hasExistingRct && "endo_rct" !in tf.completedFamilies) {
                    flags.add(RuleFlag("apico_without_lesion", RuleLevel.WARN))
                }
            }

            // 7. impacted_without_finding
            if (familyId == "impacted_extraction") {
                if (!tf.isImpacted) {
                    flags.add(RuleFlag("impacted_without_finding", RuleLevel.WARN))
                }
            }

            // 8. filling_on_crown
            if (familyId == "filling_direct") {
                if (tf.hasExistingCrown || "crown_single" in tf.completedFamilies) {
                    flags.add(RuleFlag("filling_on_crown", RuleLevel.WARN))
                }
            }

            // 9. crown_needs_rct
            if (familyId in listOf("crown_single", "build_up", "post", "indirect_restoration")) {
                val pulpCompromised = "pulpitis_irreversible" in tf.activeFindingTypes ||
                        "pulp_necrosis" in tf.activeFindingTypes ||
                        "periapical_lesion" in tf.activeFindingTypes
                if (pulpCompromised && !endoPlannedOrCompleted) {
                    flags.add(RuleFlag("crown_needs_rct", RuleLevel.WARN))
                }
            }

            // 10. crown_needs_caries_tx
            if (familyId == "crown_single") {
                val hasCaries = "caries" in tf.activeFindingTypes || "secondary_caries" in tf.activeFindingTypes
                val hasFillingOrEndo = "filling_direct" in tf.plannedFamilies.keys ||
                        "filling_direct" in tf.completedFamilies ||
                        endoPlannedOrCompleted
                if (hasCaries && !hasFillingOrEndo) {
                    flags.add(RuleFlag("crown_needs_caries_tx", RuleLevel.WARN))
                }
            }

            // 11. post_without_rct
            if (familyId == "post") {
                if (!endoPlannedOrCompleted) {
                    flags.add(RuleFlag("post_without_rct", RuleLevel.WARN))
                }
            }

            // 12. veneer_posterior
            if (familyId == "veneer") {
                val slot = fdi % 10
                if (slot in 6..8) {
                    flags.add(RuleFlag("veneer_posterior", RuleLevel.WARN))
                }
            }

            // 13. conflict_extraction
            if (familyId != "extraction") {
                if ("extraction" in tf.plannedFamilies.keys) {
                    flags.add(RuleFlag("conflict_extraction", RuleLevel.WARN))
                }
            }

            // 14. sequence_rct_first
            if (familyId in listOf("crown_single", "build_up", "post", "indirect_restoration")) {
                val endoStatuses = tf.plannedFamilies["endo_rct"].orEmpty() + tf.plannedFamilies["endo_retreat"].orEmpty()
                if (PlanItemStatus.PROPOSED in endoStatuses || PlanItemStatus.ACCEPTED in endoStatuses) {
                    flags.add(RuleFlag("sequence_rct_first", RuleLevel.INFO))
                }
            }

            // 15. extraction_replacement_hint
            if (familyId == "extraction") {
                flags.add(RuleFlag("extraction_replacement_hint", RuleLevel.INFO))
            }
        }

        // Global / Selection-level flags

        // 16. immature_only
        if (familyId in listOf("endo_apexification", "endo_apexogenesis", "endo_revasc")) {
            if (ageYears >= 18) {
                flags.add(RuleFlag("immature_only", RuleLevel.WARN))
            }
        }

        // 17. bridge_no_pontic & bridge_not_contiguous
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

        // 18. partial_teeth_present
        if (familyId == "partial_denture") {
            val hasPresent = teeth.any { ctx.facts[it]?.isAbsent == false }
            if (hasPresent) {
                flags.add(RuleFlag("partial_teeth_present", RuleLevel.WARN))
            }
        }

        // 19. complete_denture_many_teeth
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

        // 20. Price flags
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
