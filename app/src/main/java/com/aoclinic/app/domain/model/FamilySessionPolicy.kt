package com.aoclinic.app.domain.model

enum class SessionPolicy {
    SINGLE,
    MULTI
}

object FamilySessionPolicy {
    private val SINGLE_FAMILIES = setOf(
        "filling_direct",
        "extraction",
        "impacted_extraction",
        "scaling_polish",
        "deep_scaling",
        "vpt_direct_cap",
        "vpt_partial_pulpotomy",
        "vpt_adult_pulpotomy",
        "pedo_pulpotomy",
        "pedo_pulpectomy",
        "endo_emergency",
        "apicoectomy",
        "apicoectomy_extra_root",
        "endo_extra_canal",
        "build_up",
        "post",
        "denture_repair",
        "exam",
        "xray"
    )

    fun getPolicy(familyId: String): SessionPolicy {
        return if (familyId in SINGLE_FAMILIES) SessionPolicy.SINGLE else SessionPolicy.MULTI
    }
}
