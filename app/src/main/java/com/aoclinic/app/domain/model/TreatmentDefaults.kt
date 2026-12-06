package com.aoclinic.app.domain.model

data class TreatmentSuggestion(
    val familyId: String,
    val selections: Map<String, String>,
    val optional: Boolean = false
)

object TreatmentDefaults {
    fun suggest(typeId: String, severityId: String?, surfaces: List<String>, fdi: Int, hasExistingRct: Boolean): List<TreatmentSuggestion> {
        val group = toothGroupOf(fdi) ?: return emptyList()
        val toothAll = group.name.lowercase()
        val tooth3 = toothAll.takeIf { it in setOf("anterior", "premolar", "molar") }
        val primary = toothAll.takeIf { it.startsWith("primary") }
        val extent = when (surfaces.distinct().size) { 0, 1 -> "one_surface"; 2 -> "two_surfaces"; else -> "three_plus" }
        fun filling() = TreatmentSuggestion("filling_direct", mapOf("fill_material" to "composite", "fill_extent" to extent))
        fun extraction(kind: String) = TreatmentSuggestion("extraction", mapOf("extraction_type" to kind, "tooth_all" to toothAll))
        fun endo(familyId: String): List<TreatmentSuggestion> {
            if (primary != null) return listOf(TreatmentSuggestion("pedo_pulpectomy", mapOf("tooth_primary" to primary)))
            if (tooth3 == null) return emptyList()
            val list = mutableListOf(TreatmentSuggestion(familyId, mapOf("tooth3" to tooth3)))
            if (tooth3 != "anterior") {
                list.add(TreatmentSuggestion("build_up", mapOf("buildup_material" to "composite"), true))
                list.add(TreatmentSuggestion("crown_single", mapOf("crown_material" to "pfm"), true))
            }
            return list
        }
        val deep = severityId == "deep"
        return when (typeId) {
            "caries", "secondary_caries" -> when {
                deep && primary != null -> listOf(TreatmentSuggestion("pedo_pulpotomy", mapOf("tooth_primary" to primary)))
                deep && tooth3 != null -> listOf(TreatmentSuggestion("vpt_direct_cap", mapOf("tooth3" to tooth3)))
                else -> listOf(filling())
            }
            "defective_restoration", "pulpitis_reversible" -> listOf(filling())
            "pulpitis_irreversible", "asymptomatic_irreversible_pulpitis", "symptomatic_irreversible_pulpitis", "pulp_necrosis", "previously_initiated" -> endo("endo_rct")
            "previously_treated" -> endo("endo_retreat")
            "periapical_lesion", "symptomatic_apical_periodontitis", "asymptomatic_apical_periodontitis", "acute_apical_abscess", "chronic_apical_abscess", "condensing_osteitis" -> endo(if (hasExistingRct) "endo_retreat" else "endo_rct")
            "fracture" -> if (severityId == "crown_root" || severityId == "root") listOf(extraction("simple")) else listOf(filling())
            "mobility" -> if (severityId == "g3") listOf(extraction("simple")) else emptyList()
            "retained_root" -> listOf(extraction("retained_root"))
            "impacted" -> listOf(TreatmentSuggestion("impacted_extraction", emptyMap()))
            "calculus" -> listOf(TreatmentSuggestion("scaling_polish", emptyMap()))
            "perio_pocket" -> listOf(TreatmentSuggestion("deep_scaling", emptyMap()))
            "missing" -> listOf(
                TreatmentSuggestion("bridge_unit", mapOf("crown_material" to "pfm"), true),
                TreatmentSuggestion("partial_denture", mapOf("partial_material" to "acrylic"), true)
            )
            "normal" -> emptyList()
            else -> emptyList()
        }
    }

    fun suggestMain(findings: List<NewFinding>, existingRctTeeth: Set<Int>): TreatmentSuggestion? {
        val order = listOf("endo_retreat", "endo_rct", "pedo_pulpectomy", "impacted_extraction", "extraction", "pedo_pulpotomy", "vpt_direct_cap", "filling_direct", "deep_scaling", "scaling_polish")
        val all = findings.flatMap { f ->
            val fdi = f.teeth.firstOrNull()
            if (fdi == null) emptyList()
            else suggest(f.typeId, f.severityId, f.surfaces, fdi, fdi in existingRctTeeth).filter { !it.optional }
        }
        return all.minByOrNull { s -> order.indexOf(s.familyId).let { if (it < 0) order.size else it } }
    }
}
