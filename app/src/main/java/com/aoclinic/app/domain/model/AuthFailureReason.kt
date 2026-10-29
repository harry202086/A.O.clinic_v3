package com.aoclinic.app.domain.model

enum class AuthFailureReason {
    InvalidCredentials,
    EmailAlreadyInUse,
    WeakPassword,
    TooManyRequests,
    Network,
    AccountDisabled,
    NoGoogleAccount,
    Cancelled,
    Unknown
}
