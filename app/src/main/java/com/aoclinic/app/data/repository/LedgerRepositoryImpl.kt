package com.aoclinic.app.data.repository

import com.aoclinic.app.BuildConfig
import com.aoclinic.app.domain.model.LedgerEntry
import com.aoclinic.app.domain.model.LedgerMath
import com.aoclinic.app.domain.model.LedgerType
import com.aoclinic.app.domain.model.PaymentMethod
import com.aoclinic.app.domain.repository.LedgerRepository
import com.aoclinic.app.domain.repository.LedgerSyncEvent
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class LedgerRepositoryImpl(
    private val firestore: FirebaseFirestore
) : LedgerRepository {

    private val _entries = MutableStateFlow<List<LedgerEntry>>(emptyList())
    override val entries: StateFlow<List<LedgerEntry>> = _entries.asStateFlow()

    private val _syncEvents = MutableSharedFlow<LedgerSyncEvent>(extraBufferCapacity = 64)
    override val syncEvents: SharedFlow<LedgerSyncEvent> = _syncEvents.asSharedFlow()

    private var listenerRegistration: ListenerRegistration? = null

    override fun observePatient(clinicId: String, patientId: String) {
        stopObserving()
        val query = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("ledger")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)

        listenerRegistration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(LedgerSyncEvent.Rejected(error.message))
                }
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val typeStr = data["type"] as? String ?: "CHARGE"
                    val type = try { LedgerType.valueOf(typeStr) } catch (_: Exception) { LedgerType.CHARGE }
                    val methodStr = data["method"] as? String
                    val method = methodStr?.let { try { PaymentMethod.valueOf(it) } catch (_: Exception) { null } }

                    LedgerEntry(
                        id = doc.id,
                        patientId = data["patientId"] as? String ?: patientId,
                        type = type,
                        amount = (data["amount"] as? Number)?.toDouble() ?: 0.0,
                        listAmount = (data["listAmount"] as? Number)?.toDouble(),
                        discountAmount = (data["discountAmount"] as? Number)?.toDouble(),
                        discountReason = data["discountReason"] as? String,
                        method = method,
                        procedureId = data["procedureId"] as? String,
                        planItemId = data["planItemId"] as? String,
                        visitId = data["visitId"] as? String,
                        description = data["description"] as? String,
                        reason = data["reason"] as? String,
                        reverses = data["reverses"] as? String,
                        createdAt = (data["createdAt"] as? Number)?.toLong() ?: 0L,
                        createdBy = data["createdBy"] as? String ?: "",
                        schemaVersion = (data["schemaVersion"] as? Number)?.toInt() ?: 1
                    )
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

    override fun addPayment(
        clinicId: String,
        patientId: String,
        amount: Double,
        method: PaymentMethod,
        note: String?,
        byUid: String
    ) {
        val patientRef = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val ledgerRef = patientRef.collection("ledger").document()
        val entryId = ledgerRef.id
        val now = System.currentTimeMillis()

        val map = mutableMapOf<String, Any>(
            "id" to entryId,
            "patientId" to patientId,
            "type" to LedgerType.PAYMENT.name,
            "amount" to amount,
            "method" to method.name,
            "createdAt" to now,
            "createdBy" to byUid,
            "schemaVersion" to 1
        )
        val desc = note?.trim()?.take(200)
        if (!desc.isNullOrBlank()) {
            map["description"] = desc
        }

        val batch = firestore.batch()
        batch.set(ledgerRef, map)
        batch.update(
            patientRef,
            mapOf(
                "balance" to FieldValue.increment(-amount),
                "updatedAt" to now
            )
        )

        batch.commit().addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(LedgerSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun reverseCharge(
        clinicId: String,
        patientId: String,
        chargeId: String,
        reason: String,
        byUid: String
    ) {
        // Handled inside cancelProcedure batch or separately if needed
    }

    override fun recalculateBalance(clinicId: String, patientId: String, byUid: String) {
        val patientRef = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        patientRef.get().addOnSuccessListener { doc ->
            val storedBalance = (doc.get("balance") as? Number)?.toDouble() ?: 0.0
            val currentEntries = _entries.value
            val computedBalance = LedgerMath.balance(currentEntries)

            if (Math.abs(storedBalance - computedBalance) > 0.001) {
                val now = System.currentTimeMillis()
                patientRef.update(
                    mapOf(
                        "balance" to computedBalance,
                        "updatedAt" to now
                    )
                ).addOnFailureListener { error ->
                    if (BuildConfig.DEBUG) {
                        _syncEvents.tryEmit(LedgerSyncEvent.Rejected(error.message))
                    }
                }
            }
        }.addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(LedgerSyncEvent.Rejected(error.message))
            }
        }
    }
}
