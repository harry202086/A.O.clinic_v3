package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.LedgerEntry
import com.aoclinic.app.domain.model.PaymentMethod
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface LedgerSyncEvent {
    data class Rejected(val reason: String?) : LedgerSyncEvent
}

interface LedgerRepository {
    val entries: StateFlow<List<LedgerEntry>>
    val syncEvents: SharedFlow<LedgerSyncEvent>

    fun observePatient(clinicId: String, patientId: String)
    fun stopObserving()

    fun addPayment(
        clinicId: String,
        patientId: String,
        amount: Double,
        method: PaymentMethod,
        note: String?,
        byUid: String
    )

    fun reverseCharge(
        clinicId: String,
        patientId: String,
        chargeId: String,
        reason: String,
        byUid: String
    )

    fun recalculateBalance(
        clinicId: String,
        patientId: String,
        byUid: String
    )
}
