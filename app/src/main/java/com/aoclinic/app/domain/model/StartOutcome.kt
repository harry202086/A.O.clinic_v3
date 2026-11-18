package com.aoclinic.app.domain.model

sealed class StartOutcome {
    data class Started(val procedureIds: List<String>) : StartOutcome()
    data class AlreadyOpen(val existingProcedureId: String?) : StartOutcome()
    object NeedsPrice : StartOutcome()
    data class InvalidItem(val reason: String) : StartOutcome()
    object Unauthorized : StartOutcome()
    data class Failed(val reason: String) : StartOutcome()
}
