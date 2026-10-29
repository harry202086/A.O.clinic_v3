package com.aoclinic.app.domain.model

data class ClinicMember(
    val uid: String,
    val clinicId: String,
    val email: String?,
    val name: String?,
    val role: ClinicRole,
    val status: MemberStatus,
    val canTreat: Boolean = false
)
