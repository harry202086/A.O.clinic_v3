package com.aoclinic.app.domain.model

enum class ClinicalSection { CANALS, NOTES }

object SpecialtyCatalog {

    private val CANAL_FAMILIES = setOf(
        "endo_rct",
        "endo_retreat",
        "endo_apexification",
        "endo_apexogenesis",
        "endo_revasc",
        "endo_emergency"
    )

    fun specialtyOf(familyId: String, selections: Map<String, String> = emptyMap()): String? {
        val group = PriceCatalog.familyById(familyId)?.groupId ?: return null
        val material = selections["veneer_material"]
        if (familyId == "veneer" && material != null && material != "composite") return "prosth_fixed"
        return group
    }

    fun sectionOf(familyId: String): ClinicalSection =
        if (familyId in CANAL_FAMILIES) ClinicalSection.CANALS else ClinicalSection.NOTES

    fun canalFamilies(): Set<String> = CANAL_FAMILIES
}
