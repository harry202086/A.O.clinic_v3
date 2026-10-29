package com.aoclinic.app.domain.model

data class AuthSession(
    val uid: String,
    val email: String?,
    val isEmailVerified: Boolean
)
