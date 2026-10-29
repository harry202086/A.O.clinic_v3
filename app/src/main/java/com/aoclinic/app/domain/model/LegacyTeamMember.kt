package com.aoclinic.app.domain.model

data class LegacyTeamMember(
    val uid: String,
    val email: String?,
    val name: String?,
    val legacyRole: String,
    val active: Boolean
)
