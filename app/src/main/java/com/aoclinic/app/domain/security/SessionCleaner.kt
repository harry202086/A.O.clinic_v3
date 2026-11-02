package com.aoclinic.app.domain.security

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
    suspend fun signOutAndWipe(reason: SignOutReason, force: Boolean = false): CleanerResult
}
