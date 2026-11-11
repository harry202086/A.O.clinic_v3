package com.aoclinic.app.data.repository

import com.aoclinic.app.BuildConfig
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.PlanItemStatus
import com.aoclinic.app.domain.model.PlanStatus
import com.aoclinic.app.domain.model.PriceSource
import com.aoclinic.app.domain.model.TreatmentPlan
import com.aoclinic.app.domain.repository.PlanRepository
import com.aoclinic.app.domain.repository.PlanSyncEvent
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class PlanRepositoryImpl(
    private val firestore: FirebaseFirestore
) : PlanRepository {

    private val _plans = MutableStateFlow<List<TreatmentPlan>>(emptyList())
    override val plans: StateFlow<List<TreatmentPlan>> = _plans.asStateFlow()

    private val _items = MutableStateFlow<List<PlanItem>>(emptyList())
    override val items: StateFlow<List<PlanItem>> = _items.asStateFlow()

    private val _syncEvents = MutableSharedFlow<PlanSyncEvent>(extraBufferCapacity = 64)
    override val syncEvents: SharedFlow<PlanSyncEvent> = _syncEvents.asSharedFlow()

    private var plansListener: ListenerRegistration? = null
    private var itemsListener: ListenerRegistration? = null
    private var currentClinicId: String? = null
    private var currentPatientId: String? = null

    override fun observePatient(clinicId: String, patientId: String) {
        if (currentClinicId == clinicId && currentPatientId == patientId && plansListener != null && itemsListener != null) {
            return
        }
        stopObserving()

        currentClinicId = clinicId
        currentPatientId = patientId

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        plansListener = patientRef.collection("plans").addSnapshotListener { snapshot, error ->
            if (error != null) {
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(PlanSyncEvent.Rejected(error.code.name))
                }
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        val id = doc.getString("id") ?: doc.id
                        val pId = doc.getString("patientId") ?: patientId
                        val title = doc.getString("title") ?: "Treatment plan"
                        val statusStr = doc.getString("status") ?: "ACTIVE"
                        val status = try { PlanStatus.valueOf(statusStr) } catch (_: Exception) { PlanStatus.ACTIVE }
                        val createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: System.currentTimeMillis()
                        val createdBy = doc.getString("createdBy") ?: ""
                        val updatedAt = (doc.get("updatedAt") as? Number)?.toLong()
                        val updatedBy = doc.getString("updatedBy")

                        TreatmentPlan(
                            id = id,
                            patientId = pId,
                            title = title,
                            status = status,
                            createdAt = createdAt,
                            createdBy = createdBy,
                            updatedAt = updatedAt,
                            updatedBy = updatedBy
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
                _plans.value = list.sortedByDescending { it.createdAt }
            }
        }

        itemsListener = patientRef.collection("plan_items").addSnapshotListener { snapshot, error ->
            if (error != null) {
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(PlanSyncEvent.Rejected(error.code.name))
                }
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        val id = doc.getString("id") ?: doc.id
                        val pId = doc.getString("patientId") ?: patientId
                        val planId = doc.getString("planId") ?: ""
                        val familyId = doc.getString("familyId") ?: ""

                        @Suppress("UNCHECKED_CAST")
                        val selections = (doc.get("selections") as? Map<*, *>)?.entries?.associate {
                            (it.key as? String ?: "") to (it.value as? String ?: "")
                        } ?: emptyMap()

                        @Suppress("UNCHECKED_CAST")
                        val teeth = (doc.get("teeth") as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()

                        val scopeStr = doc.getString("scope") ?: "TOOTH"
                        val scope = try { FindingScope.valueOf(scopeStr) } catch (_: Exception) { FindingScope.TOOTH }

                        val arch = doc.getString("arch")
                        val quadrant = (doc.get("quadrant") as? Number)?.toInt()
                        val unitsCount = (doc.get("unitsCount") as? Number)?.toInt()
                        val priceAmount = (doc.get("priceAmount") as? Number)?.toDouble()
                        val priceBreakdown = doc.getString("priceBreakdown")

                        val sourceStr = doc.getString("priceSource") ?: "RESOLVER"
                        val priceSource = try { PriceSource.valueOf(sourceStr) } catch (_: Exception) { PriceSource.RESOLVER }

                        val priceReason = doc.getString("priceReason")
                        val note = doc.getString("note")

                        val statusStr = doc.getString("status") ?: "PROPOSED"
                        val status = try { PlanItemStatus.valueOf(statusStr) } catch (_: Exception) { PlanItemStatus.PROPOSED }

                        val statusReason = doc.getString("statusReason")
                        val statusAt = (doc.get("statusAt") as? Number)?.toLong()
                        val statusBy = doc.getString("statusBy")
                        val createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: System.currentTimeMillis()
                        val createdBy = doc.getString("createdBy") ?: ""
                        val updatedAt = (doc.get("updatedAt") as? Number)?.toLong()
                        val updatedBy = doc.getString("updatedBy")

                        @Suppress("UNCHECKED_CAST")
                        val findingIds = (doc.get("findingIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

                        PlanItem(
                            id = id,
                            patientId = pId,
                            planId = planId,
                            familyId = familyId,
                            selections = selections,
                            teeth = teeth,
                            scope = scope,
                            arch = arch,
                            quadrant = quadrant,
                            unitsCount = unitsCount,
                            priceAmount = priceAmount,
                            priceBreakdown = priceBreakdown,
                            priceSource = priceSource,
                            priceReason = priceReason,
                            note = note,
                            status = status,
                            statusReason = statusReason,
                            statusAt = statusAt,
                            statusBy = statusBy,
                            createdAt = createdAt,
                            createdBy = createdBy,
                            updatedAt = updatedAt,
                            updatedBy = updatedBy,
                            findingIds = findingIds
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
                _items.value = list.sortedByDescending { it.createdAt }
            }
        }
    }

    override fun stopObserving() {
        plansListener?.remove()
        itemsListener?.remove()
        plansListener = null
        itemsListener = null
        currentClinicId = null
        currentPatientId = null
        _plans.value = emptyList()
        _items.value = emptyList()
    }

    override fun addItems(
        clinicId: String,
        patientId: String,
        drafts: List<PlanItemDraft>,
        byUid: String,
        planTitle: String
    ) {
        if (drafts.isEmpty()) return

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        // Check if there is an active plan in memory or we create one
        val activePlan = _plans.value.firstOrNull { it.status == PlanStatus.ACTIVE }
        val planId = if (activePlan != null) {
            activePlan.id
        } else {
            val newPlanRef = patientRef.collection("plans").document()
            val newPlanId = newPlanRef.id
            val planMap = mapOf(
                "id" to newPlanId,
                "patientId" to patientId,
                "title" to planTitle,
                "status" to PlanStatus.ACTIVE.name,
                "createdAt" to now,
                "createdBy" to byUid,
                "updatedAt" to now,
                "updatedBy" to byUid,
                "schemaVersion" to 1
            )
            batch.set(newPlanRef, planMap)
            newPlanId
        }

        val itemsRef = patientRef.collection("plan_items")

        for (draft in drafts) {
            val itemRef = itemsRef.document()
            val itemId = itemRef.id

            val map = mutableMapOf<String, Any>()
            map["id"] = itemId
            map["patientId"] = patientId
            map["planId"] = planId
            map["familyId"] = draft.familyId
            map["selections"] = draft.selections
            map["scope"] = draft.scope.name
            map["status"] = PlanItemStatus.PROPOSED.name
            map["createdAt"] = now
            map["createdBy"] = byUid
            map["updatedAt"] = now
            map["updatedBy"] = byUid
            map["schemaVersion"] = 1

            if (draft.teeth.isNotEmpty()) {
                map["teeth"] = draft.teeth
            }
            if (draft.arch != null) {
                map["arch"] = draft.arch
            }
            if (draft.quadrant != null) {
                map["quadrant"] = draft.quadrant
            }
            if (draft.unitsCount != null) {
                map["unitsCount"] = draft.unitsCount
            }
            val finalPrice = draft.manualPrice ?: draft.priceAmount
            if (finalPrice != null) {
                map["priceAmount"] = finalPrice
            }
            if (draft.priceBreakdown != null) {
                map["priceBreakdown"] = draft.priceBreakdown
            }
            if (draft.manualPrice != null) {
                map["priceSource"] = PriceSource.MANUAL.name
                if (!draft.manualPriceReason.isNullOrBlank()) {
                    map["priceReason"] = draft.manualPriceReason!!.trim().take(500)
                }
            } else {
                map["priceSource"] = PriceSource.RESOLVER.name
            }
            if (!draft.note.isNullOrBlank()) {
                map["note"] = draft.note!!.trim().take(500)
            }
            if (draft.findingIds.isNotEmpty()) {
                map["findingIds"] = draft.findingIds
            }

            batch.set(itemRef, map)
        }

        batch.commit().addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(PlanSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun setStatus(
        clinicId: String,
        patientId: String,
        itemId: String,
        status: PlanItemStatus,
        reason: String?,
        byUid: String
    ) {
        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("plan_items")
            .document(itemId)

        val now = System.currentTimeMillis()
        val map = mutableMapOf<String, Any>()
        map["status"] = status.name
        map["statusAt"] = now
        map["statusBy"] = byUid
        map["updatedAt"] = now
        map["updatedBy"] = byUid

        val trimmed = reason?.trim()?.take(500)
        if (!trimmed.isNullOrBlank()) {
            map["statusReason"] = trimmed
        }

        docRef.update(map).addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(PlanSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun setManualPrice(
        clinicId: String,
        patientId: String,
        itemId: String,
        amount: Double,
        reason: String,
        byUid: String
    ) {
        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("plan_items")
            .document(itemId)

        val now = System.currentTimeMillis()
        val map = mutableMapOf<String, Any>()
        map["priceAmount"] = amount
        map["priceSource"] = PriceSource.MANUAL.name
        map["priceReason"] = reason.trim().take(500)
        map["priceBreakdown"] = FieldValue.delete()
        map["updatedAt"] = now
        map["updatedBy"] = byUid

        docRef.update(map).addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(PlanSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun updateNote(
        clinicId: String,
        patientId: String,
        itemId: String,
        note: String?,
        byUid: String
    ) {
        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("plan_items")
            .document(itemId)

        val now = System.currentTimeMillis()
        val map = mutableMapOf<String, Any>()
        map["updatedAt"] = now
        map["updatedBy"] = byUid

        val trimmed = note?.trim()?.take(500)
        if (trimmed.isNullOrBlank()) {
            map["note"] = FieldValue.delete()
        } else {
            map["note"] = trimmed
        }

        docRef.update(map).addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(PlanSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun setStatusBatch(
        clinicId: String,
        patientId: String,
        itemIds: List<String>,
        status: PlanItemStatus,
        reason: String?,
        byUid: String
    ) {
        if (itemIds.isEmpty()) return

        val collectionRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("plan_items")

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        val trimmed = reason?.trim()?.take(500)

        for (id in itemIds) {
            val docRef = collectionRef.document(id)
            val map = mutableMapOf<String, Any>()
            map["status"] = status.name
            map["statusAt"] = now
            map["statusBy"] = byUid
            map["updatedAt"] = now
            map["updatedBy"] = byUid
            if (!trimmed.isNullOrBlank()) {
                map["statusReason"] = trimmed
            }
            batch.update(docRef, map)
        }

        batch.commit().addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(PlanSyncEvent.Rejected(error.message))
            }
        }
    }
}
