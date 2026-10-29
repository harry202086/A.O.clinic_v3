package com.aoclinic.app.domain.model

sealed class ClinicResolution {
    data class Ready(val member: ClinicMember) : ClinicResolution()
    data class Suspended(val member: ClinicMember) : ClinicResolution()
    data class ImportAvailable(val legacyClinicId: String) : ClinicResolution()
    data object WaitingForOwner : ClinicResolution()
    data object NoClinic : ClinicResolution()
    data class Failure(val reason: AuthFailureReason) : ClinicResolution()
}
