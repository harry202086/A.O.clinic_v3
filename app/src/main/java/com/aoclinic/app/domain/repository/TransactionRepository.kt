package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.MoneyTx
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface PostOutcome {
    object Posted : PostOutcome
    object Duplicate : PostOutcome
    object Unauthorized : PostOutcome
}

sealed interface TxSyncEvent {
    data class Rejected(val reason: String?) : TxSyncEvent
}

interface TransactionRepository {
    val entries: StateFlow<List<MoneyTx>>
    val syncEvents: SharedFlow<TxSyncEvent>

    fun observeDay(clinicId: String, dayKey: String, paymentsOnly: Boolean)
    fun observePatient(clinicId: String, patientId: String, paymentsOnly: Boolean)
    fun stopObserving()
    fun post(clinicId: String, tx: MoneyTx, role: ClinicRole): PostOutcome
}
