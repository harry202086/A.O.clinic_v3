package com.aoclinic.app.domain.security

import kotlinx.coroutines.flow.StateFlow

enum class SignOutReason {
    Explicit,
    PinFailed,
    ForgotPin,
    Suspended
}

enum class CleanerResult {
    Done,
    NeedsConfirmation
}

interface SessionCleaner {
    val isSigningOut: StateFlow<Boolean>
    suspend fun signOutAndWipe(reason: SignOutReason, force: Boolean = false): CleanerResult
}
