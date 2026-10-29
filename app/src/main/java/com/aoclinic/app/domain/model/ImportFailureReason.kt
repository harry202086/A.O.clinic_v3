package com.aoclinic.app.domain.model

enum class ImportFailureKind {
    Network,
    PermissionDenied,
    Unknown
}

sealed class ImportFailureReason {
    data class PreviewFailed(val kind: ImportFailureKind) : ImportFailureReason()
    data object PermissionDenied : ImportFailureReason()
    data object NotOwner : ImportFailureReason()
    data object Network : ImportFailureReason()
    data object Unknown : ImportFailureReason()
}
