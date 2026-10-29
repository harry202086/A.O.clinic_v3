package com.aoclinic.app.domain.model

sealed class AuthResult {
    data object Success : AuthResult()
    data class Failure(val reason: AuthFailureReason) : AuthResult()
}
