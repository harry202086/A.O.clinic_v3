package com.aoclinic.app.data.repository

import com.aoclinic.app.domain.model.CATALOG_VERSION
import com.aoclinic.app.domain.model.PriceCellUpdate
import com.aoclinic.app.domain.model.PriceFamily
import com.aoclinic.app.domain.model.PriceRow
import com.aoclinic.app.domain.model.PriceSyncEvent
import com.aoclinic.app.domain.model.canonicalKey
import com.aoclinic.app.domain.model.keyToDocId
import com.aoclinic.app.domain.repository.PriceRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class PriceRepositoryImpl(
    private val firestore: FirebaseFirestore
) : PriceRepository {

    private val _rows = MutableStateFlow<Map<String, PriceRow>>(emptyMap())
    override val rows: StateFlow<Map<String, PriceRow>> = _rows.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    override val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _syncEvents = MutableSharedFlow<PriceSyncEvent>(extraBufferCapacity = 64)
    override val syncEvents: SharedFlow<PriceSyncEvent> = _syncEvents.asSharedFlow()

    private var listenerRegistration: ListenerRegistration? = null
    private var activeClinicId: String? = null

    @Synchronized
    override fun startObserving(clinicId: String) {
        if (activeClinicId == clinicId && listenerRegistration != null) return
        stopObserving()
        activeClinicId = clinicId

        val query = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("price_rows")

        listenerRegistration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                _rows.value = emptyMap()
                _isLoaded.value = false
                return@addSnapshotListener
            }
            val map = snapshot?.documents?.mapNotNull { doc ->
                doc.toPriceRow()?.let { doc.id to it }
            }?.toMap() ?: emptyMap()

            _rows.value = map
            _isLoaded.value = true
        }
    }

    @Synchronized
    override fun stopObserving() {
        listenerRegistration?.remove()
        listenerRegistration = null
        activeClinicId = null
        _rows.value = emptyMap()
        _isLoaded.value = false
    }

    override fun setPrice(
        clinicId: String,
        family: PriceFamily,
        selections: Map<String, String>,
        price: Double?,
        base: Double?,
        perTooth: Double?,
        byUid: String
    ) {
        val canonical = canonicalKey(family.id, selections, family.dimensionIds)
        val docId = keyToDocId(canonical)
        val oldRow = _rows.value[docId]

        if (oldRow != null && oldRow.active && oldRow.price == price && oldRow.base == base && oldRow.perTooth == perTooth) {
            return
        }

        val docRef = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("price_rows")
            .document(docId)

        val eventsCol = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("price_events")

        val now = System.currentTimeMillis()

        val data = hashMapOf<String, Any>(
            "familyId" to family.id,
            "key" to canonical,
            "active" to true,
            "catalogVersion" to CATALOG_VERSION,
            "updatedAt" to now,
            "updatedBy" to byUid
        )

        if (price != null) data["price"] = price
        if (base != null) data["base"] = base
        if (perTooth != null) data["perTooth"] = perTooth

        try {
            val task = docRef.set(data)
            task.addOnFailureListener { err ->
                val reason = extractErrorReason(err)
                _syncEvents.tryEmit(PriceSyncEvent.Rejected(reason))
            }

            val eventData = hashMapOf<String, Any?>(
                "rowId" to docId,
                "familyId" to family.id,
                "key" to canonical,
                "oldPrice" to oldRow?.price,
                "newPrice" to price,
                "at" to now,
                "by" to byUid
            )
            eventsCol.add(eventData)

            val newRow = PriceRow(
                familyId = family.id,
                key = canonical,
                price = price,
                base = base,
                perTooth = perTooth,
                active = true,
                updatedAt = now,
                updatedBy = byUid
            )
            _rows.value = _rows.value + (docId to newRow)
        } catch (e: Exception) {
            val reason = extractErrorReason(e)
            _syncEvents.tryEmit(PriceSyncEvent.Rejected(reason))
        }
    }

    override fun setPriceBatch(
        clinicId: String,
        family: PriceFamily,
        updates: List<PriceCellUpdate>,
        byUid: String
    ) {
        if (updates.isEmpty()) return

        val priceRowsCol = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("price_rows")
        val priceEventsCol = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("price_events")

        val now = System.currentTimeMillis()
        val batch = firestore.batch()
        var updatedRows = _rows.value
        var hasBatchOperations = false

        for (update in updates) {
            val canonical = canonicalKey(family.id, update.selections, family.dimensionIds)
            val docId = keyToDocId(canonical)
            val oldRow = _rows.value[docId]

            val isNoChange = oldRow != null &&
                    oldRow.active &&
                    oldRow.price == update.price &&
                    oldRow.base == update.base &&
                    oldRow.perTooth == update.perTooth

            if (isNoChange) continue

            val docRef = priceRowsCol.document(docId)
            val data = hashMapOf<String, Any>(
                "familyId" to family.id,
                "key" to canonical,
                "active" to true,
                "catalogVersion" to CATALOG_VERSION,
                "updatedAt" to now,
                "updatedBy" to byUid
            )
            if (update.price != null) data["price"] = update.price
            if (update.base != null) data["base"] = update.base
            if (update.perTooth != null) data["perTooth"] = update.perTooth

            batch.set(docRef, data)

            val eventDocRef = priceEventsCol.document()
            val eventData = hashMapOf<String, Any?>(
                "rowId" to docId,
                "familyId" to family.id,
                "key" to canonical,
                "oldPrice" to oldRow?.price,
                "newPrice" to update.price,
                "at" to now,
                "by" to byUid
            )
            batch.set(eventDocRef, eventData)

            val newRow = PriceRow(
                familyId = family.id,
                key = canonical,
                price = update.price,
                base = update.base,
                perTooth = update.perTooth,
                active = true,
                updatedAt = now,
                updatedBy = byUid
            )
            updatedRows = updatedRows + (docId to newRow)
            hasBatchOperations = true
        }

        if (hasBatchOperations) {
            val task = batch.commit()
            task.addOnFailureListener { err ->
                val reason = extractErrorReason(err)
                _syncEvents.tryEmit(PriceSyncEvent.Rejected(reason))
            }
            _rows.value = updatedRows
        }
    }

    override fun setActive(
        clinicId: String,
        family: PriceFamily,
        selections: Map<String, String>,
        active: Boolean,
        byUid: String
    ) {
        val canonical = canonicalKey(family.id, selections, family.dimensionIds)
        val docId = keyToDocId(canonical)
        val oldRow = _rows.value[docId]

        if (oldRow?.active == active) return

        val docRef = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("price_rows")
            .document(docId)

        val now = System.currentTimeMillis()

        val data = mapOf<String, Any>(
            "familyId" to family.id,
            "key" to canonical,
            "active" to active,
            "catalogVersion" to CATALOG_VERSION,
            "updatedAt" to now,
            "updatedBy" to byUid
        )

        try {
            val task = docRef.set(data, SetOptions.merge())
            task.addOnFailureListener { err ->
                val reason = extractErrorReason(err)
                _syncEvents.tryEmit(PriceSyncEvent.Rejected(reason))
            }

            val updatedRow = oldRow?.copy(
                active = active,
                updatedAt = now,
                updatedBy = byUid
            ) ?: PriceRow(
                familyId = family.id,
                key = canonical,
                active = active,
                updatedAt = now,
                updatedBy = byUid
            )

            _rows.value = _rows.value + (docId to updatedRow)
        } catch (e: Exception) {
            val reason = extractErrorReason(e)
            _syncEvents.tryEmit(PriceSyncEvent.Rejected(reason))
        }
    }

    override fun setActiveBatch(
        clinicId: String,
        family: PriceFamily,
        selectionsList: List<Map<String, String>>,
        active: Boolean,
        byUid: String
    ) {
        if (selectionsList.isEmpty()) return

        val priceRowsCol = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("price_rows")

        val now = System.currentTimeMillis()
        val batch = firestore.batch()
        var updatedRows = _rows.value
        var hasBatchOperations = false

        for (selections in selectionsList) {
            val canonical = canonicalKey(family.id, selections, family.dimensionIds)
            val docId = keyToDocId(canonical)
            val oldRow = _rows.value[docId]

            if (oldRow?.active == active) continue

            val docRef = priceRowsCol.document(docId)
            val data = mapOf<String, Any>(
                "familyId" to family.id,
                "key" to canonical,
                "active" to active,
                "catalogVersion" to CATALOG_VERSION,
                "updatedAt" to now,
                "updatedBy" to byUid
            )

            batch.set(docRef, data, SetOptions.merge())

            val newRow = oldRow?.copy(
                active = active,
                updatedAt = now,
                updatedBy = byUid
            ) ?: PriceRow(
                familyId = family.id,
                key = canonical,
                active = active,
                updatedAt = now,
                updatedBy = byUid
            )
            updatedRows = updatedRows + (docId to newRow)
            hasBatchOperations = true
        }

        if (hasBatchOperations) {
            val task = batch.commit()
            task.addOnFailureListener { err ->
                val reason = extractErrorReason(err)
                _syncEvents.tryEmit(PriceSyncEvent.Rejected(reason))
            }
            _rows.value = updatedRows
        }
    }

    private fun extractErrorReason(e: Throwable): String {
        var current: Throwable? = e
        while (current != null) {
            if (current is FirebaseFirestoreException) {
                return current.code.name
            }
            current = current.cause
        }
        return e::class.java.simpleName.ifBlank { "Error" }
    }

    private fun DocumentSnapshot.toPriceRow(): PriceRow? {
        if (!exists()) return null
        return try {
            PriceRow(
                familyId = getString("familyId") ?: "",
                key = getString("key") ?: "",
                price = getDouble("price"),
                base = getDouble("base"),
                perTooth = getDouble("perTooth"),
                active = getBoolean("active") ?: true,
                updatedAt = getLong("updatedAt") ?: 0L,
                updatedBy = getString("updatedBy") ?: ""
            )
        } catch (e: Exception) {
            null
        }
    }
}
