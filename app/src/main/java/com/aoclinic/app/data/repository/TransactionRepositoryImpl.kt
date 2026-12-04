package com.aoclinic.app.data.repository

import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.MoneyTx
import com.aoclinic.app.domain.model.TransactionMapper
import com.aoclinic.app.domain.model.TxKind
import com.aoclinic.app.domain.repository.PostOutcome
import com.aoclinic.app.domain.repository.TransactionRepository
import com.aoclinic.app.domain.repository.TxSyncEvent
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class TransactionRepositoryImpl(
    private val firestore: FirebaseFirestore
) : TransactionRepository {

    private val _entries = MutableStateFlow<List<MoneyTx>>(emptyList())
    override val entries: StateFlow<List<MoneyTx>> = _entries.asStateFlow()

    private val _syncEvents = MutableSharedFlow<TxSyncEvent>(extraBufferCapacity = 64)
    override val syncEvents: SharedFlow<TxSyncEvent> = _syncEvents.asSharedFlow()

    private var listenerRegistration: ListenerRegistration? = null

    override fun observeDay(clinicId: String, dayKey: String, paymentsOnly: Boolean) {
        stopObserving()
        var query: Query = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("transactions")
            .whereEqualTo("dayKey", dayKey)

        if (paymentsOnly) {
            query = query.whereEqualTo("kind", TxKind.PAYMENT.name)
        }

        query = query.orderBy("createdAtMs", Query.Direction.DESCENDING)

        listenerRegistration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                _syncEvents.tryEmit(TxSyncEvent.Rejected(error.message))
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    TransactionMapper.fromMap(doc.id, data)
                }
                _entries.value = list
            }
        }
    }

    override fun observePatient(clinicId: String, patientId: String, paymentsOnly: Boolean) {
        stopObserving()
        var query: Query = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("transactions")
            .whereEqualTo("patientId", patientId)

        if (paymentsOnly) {
            query = query.whereEqualTo("kind", TxKind.PAYMENT.name)
        }

        query = query.orderBy("createdAtMs", Query.Direction.DESCENDING)

        listenerRegistration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                _syncEvents.tryEmit(TxSyncEvent.Rejected(error.message))
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    TransactionMapper.fromMap(doc.id, data)
                }
                _entries.value = list
            }
        }
    }

    override fun stopObserving() {
        listenerRegistration?.remove()
        listenerRegistration = null
        _entries.value = emptyList()
    }

    override fun post(clinicId: String, tx: MoneyTx, role: ClinicRole): PostOutcome {
        if (role != ClinicRole.OWNER && tx.kind != TxKind.PAYMENT) {
            return PostOutcome.Unauthorized
        }

        if (_entries.value.any { it.id == tx.id }) {
            return PostOutcome.Duplicate
        }

        val clinicRef = firestore.collection("clinics_v3").document(clinicId)
        val txRef = clinicRef.collection("transactions").document(tx.id)
        val batch = firestore.batch()

        batch.set(txRef, TransactionMapper.toMap(tx))

        val patientId = tx.patientId
        if (patientId != null) {
            val patientRef = clinicRef.collection("patients").document(patientId)
            batch.update(
                patientRef,
                mapOf(
                    "balance" to FieldValue.increment(tx.balanceEffect),
                    "lastTxId" to tx.id,
                    "updatedAt" to tx.createdAtMs
                )
            )
        }

        batch.commit().addOnFailureListener { error ->
            _syncEvents.tryEmit(TxSyncEvent.Rejected(error.message))
        }

        return PostOutcome.Posted
    }
}
