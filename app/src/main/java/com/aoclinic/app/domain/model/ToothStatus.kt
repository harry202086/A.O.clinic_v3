package com.aoclinic.app.domain.model

enum class ToothColorKey {
    MUTED_GREY,
    DANGER_RED,
    TEAL,
    ORANGE,
    GREEN,
    GREY,
    TEAL_40,
    ORANGE_40,
    GREEN_40,
    GREY_40,
    HEALTHY
}

enum class ToothSourceKind {
    MISSING,
    ACTIVE_DISEASE,
    TREATMENT_IN_PROGRESS,
    TREATMENT_PLANNED,
    TREATMENT_DONE,
    HEALTHY
}

data class ToothStatus(
    val state: ToothState,
    val colorKey: ToothColorKey,
    val label: Bilingual,
    val sourceKind: ToothSourceKind
) {
    companion object {

        private val SEVERITY_ORDER = listOf(
            // 1. periapical/abscess
            setOf("periapical_lesion", "acute_apical_abscess", "chronic_apical_abscess", "symptomatic_apical_periodontitis", "asymptomatic_apical_periodontitis", "condensing_osteitis"),
            // 2. pulp necrosis or irreversible pulpitis
            setOf("pulp_necrosis", "symptomatic_irreversible_pulpitis", "asymptomatic_irreversible_pulpitis", "pulpitis_irreversible"),
            // 3. caries or secondary caries
            setOf("caries", "secondary_caries"),
            // 4. fracture
            setOf("fracture"),
            // 5. defective restoration
            setOf("defective_restoration")
        )

        fun build(findings: List<Finding>, treatments: List<Treatment>, ageYears: Int = 30): Map<Int, ToothStatus> {
            val allTeeth = ToothDentitionRules.UPPER_PERM + ToothDentitionRules.LOWER_PERM + ToothDentitionRules.UPPER_PRIM + ToothDentitionRules.LOWER_PRIM
            val result = mutableMapOf<Int, ToothStatus>()

            for (fdi in allTeeth) {
                // Rule a) missing or extracted -> muted grey, label Missing
                val missingFinding = findings.firstOrNull {
                    it.status == FindingStatus.ACTIVE && fdi in it.teeth &&
                        (it.typeId in setOf("missing", "extracted") || FindingCatalog.getType(it.typeId)?.toothState in setOf(ToothState.MISSING, ToothState.EXTRACTED))
                }
                if (missingFinding != null) {
                    val isExtraction = missingFinding.typeId == "extracted" || FindingCatalog.getType(missingFinding.typeId)?.toothState == ToothState.EXTRACTED
                    result[fdi] = ToothStatus(
                        state = if (isExtraction) ToothState.EXTRACTED else ToothState.MISSING,
                        colorKey = ToothColorKey.MUTED_GREY,
                        label = Bilingual("Missing", "مفقود"),
                        sourceKind = ToothSourceKind.MISSING
                    )
                    continue
                }

                // Rule b) ACTIVE finding of kind DIAGNOSIS or CONDITION -> danger red
                val activeFindings = findings.filter { f ->
                    f.status == FindingStatus.ACTIVE && fdi in f.teeth &&
                        f.typeId !in setOf("missing", "extracted") &&
                        FindingCatalog.getType(f.typeId)?.toothState !in setOf(ToothState.MISSING, ToothState.EXTRACTED) &&
                        (FindingCatalog.getType(f.typeId)?.kind == FindingKind.DIAGNOSIS ||
                            FindingCatalog.getType(f.typeId)?.group == FindingGroup.CONDITION)
                }
                if (activeFindings.isNotEmpty()) {
                    val mostSevere = activeFindings.minByOrNull { f ->
                        val idx = SEVERITY_ORDER.indexOfFirst { f.typeId in it }
                        if (idx < 0) SEVERITY_ORDER.size else idx
                    }!!
                    val type = FindingCatalog.getType(mostSevere.typeId)
                    result[fdi] = ToothStatus(
                        state = type?.toothState ?: ToothState.CARIES,
                        colorKey = ToothColorKey.DANGER_RED,
                        label = type?.name ?: Bilingual(mostSevere.typeId, mostSevere.typeId),
                        sourceKind = ToothSourceKind.ACTIVE_DISEASE
                    )
                    continue
                }

                // Rule c) treatment IN_PROGRESS
                val activeTxs = treatments.filter { fdi in it.teeth && it.status != TreatmentStatus.CANCELLED }
                val inProgress = activeTxs.firstOrNull { it.status == TreatmentStatus.IN_PROGRESS }
                if (inProgress != null) {
                    result[fdi] = ToothStatus(
                        state = ToothState.HEALTHY,
                        colorKey = familyColorKey(inProgress.familyId, full = true),
                        label = familyLabel(inProgress.familyId),
                        sourceKind = ToothSourceKind.TREATMENT_IN_PROGRESS
                    )
                    continue
                }

                // Rule d) treatment PLANNED
                val planned = activeTxs.firstOrNull { it.status == TreatmentStatus.PLANNED }
                if (planned != null) {
                    result[fdi] = ToothStatus(
                        state = ToothState.HEALTHY,
                        colorKey = familyColorKey(planned.familyId, full = false),
                        label = familyLabel(planned.familyId),
                        sourceKind = ToothSourceKind.TREATMENT_PLANNED
                    )
                    continue
                }

                // Rule e) treatment DONE
                val done = activeTxs.firstOrNull { it.status == TreatmentStatus.DONE }
                if (done != null) {
                    result[fdi] = ToothStatus(
                        state = ToothState.HEALTHY,
                        colorKey = familyColorKey(done.familyId, full = true),
                        label = familyLabel(done.familyId),
                        sourceKind = ToothSourceKind.TREATMENT_DONE
                    )
                    continue
                }

                // Rule f) healthy
                result[fdi] = ToothStatus(
                    state = ToothState.HEALTHY,
                    colorKey = ToothColorKey.HEALTHY,
                    label = Bilingual("Healthy", "سليم"),
                    sourceKind = ToothSourceKind.HEALTHY
                )
            }

            return result
        }

        private fun familyColorKey(familyId: String, full: Boolean): ToothColorKey {
            val base = when {
                familyId in setOf("filling_direct", "build_up", "post") -> ToothColorKey.TEAL
                familyId in setOf("crown_single", "veneer", "bridge_unit", "indirect_restoration") -> ToothColorKey.ORANGE
                familyId in EndoCanals.families || familyId.startsWith("endo") || familyId.startsWith("vpt") || familyId.startsWith("pedo") -> ToothColorKey.GREEN
                familyId in setOf("extraction", "impacted_extraction") -> ToothColorKey.GREY
                else -> ToothColorKey.TEAL
            }
            return if (full) base else when (base) {
                ToothColorKey.TEAL -> ToothColorKey.TEAL_40
                ToothColorKey.ORANGE -> ToothColorKey.ORANGE_40
                ToothColorKey.GREEN -> ToothColorKey.GREEN_40
                ToothColorKey.GREY -> ToothColorKey.GREY_40
                else -> base
            }
        }

        private fun familyLabel(familyId: String): Bilingual {
            return when (familyId) {
                "filling_direct" -> Bilingual("Direct Filling", "حشو مباشر")
                "build_up" -> Bilingual("Core Build-Up", "بناء جدار")
                "post" -> Bilingual("Post", "وتد")
                "crown_single" -> Bilingual("Crown", "تاج")
                "veneer" -> Bilingual("Veneer", "فينير")
                "bridge_unit" -> Bilingual("Bridge Unit", "جسر")
                "indirect_restoration" -> Bilingual("Indirect Restoration", "تركيبة غير مباشرة")
                "endo_rct" -> Bilingual("Root Canal Treatment", "علاج عصب")
                "endo_retreat" -> Bilingual("Root Canal Retreatment", "إعادة علاج عصب")
                "extraction" -> Bilingual("Extraction", "خلع")
                "impacted_extraction" -> Bilingual("Surgical Extraction", "خلع جراحي")
                else -> {
                    val formatted = familyId.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
                    Bilingual(formatted, formatted)
                }
            }
        }
    }
}
