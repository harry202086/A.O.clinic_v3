package com.aoclinic.app.data.repository

import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.LedgerType
import com.aoclinic.app.domain.model.NextStep
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.PlanItemStatus
import com.aoclinic.app.domain.model.PriceSource
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureKey
import com.aoclinic.app.domain.model.ProcedureLabelFormatter
import com.aoclinic.app.domain.model.ProcedureStatus
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.SessionStatus
import com.aoclinic.app.domain.model.StartGate
import com.aoclinic.app.domain.model.StartGateCheck
import com.aoclinic.app.domain.model.StartOutcome
import com.aoclinic.app.domain.model.StartResult
import com.aoclinic.app.domain.model.StartRules
import com.aoclinic.app.domain.model.TodayResolver
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.Visit
import com.aoclinic.app.domain.model.VisitStatus
import com.aoclinic.app.domain.repository.ContinueResult
import com.aoclinic.app.domain.repository.ExecutionRepository
import com.aoclinic.app.domain.repository.ExecutionSyncEvent
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.concurrent.TimeUnit

internal fun distributeDiscounts(
    listPrices: List<Double>,
    requestedDiscount: Double,
    role: ClinicRole
): List<Double>? {
    if (listPrices.isEmpty() || listPrices.any { it <= 0.0 }) return null
    val total = listPrices.sum()
    if (requestedDiscount <= 0.0) return List(listPrices.size) { 0.0 }
    if (requestedDiscount >= total) return null
    if (role == ClinicRole.DOCTOR && requestedDiscount > total * 0.10) return null

    val discounts = MutableList(listPrices.size) { 0.0 }
    var roundedTotal = java.math.BigDecimal.ZERO
    listPrices.forEachIndexed { index, price ->
        val share = java.math.BigDecimal.valueOf(requestedDiscount)
            .multiply(java.math.BigDecimal.valueOf(price))
            .divide(java.math.BigDecimal.valueOf(total), 12, java.math.RoundingMode.HALF_UP)
            .setScale(2, java.math.RoundingMode.HALF_UP)
        discounts[index] = share.toDouble()
        roundedTotal = roundedTotal.add(share)
    }
    val remainder = java.math.BigDecimal.valueOf(requestedDiscount).subtract(roundedTotal)
    discounts[discounts.lastIndex] += remainder.setScale(2, java.math.RoundingMode.HALF_UP).toDouble()

    if (listPrices.indices.any { index ->
            val discount = discounts[index]
            val price = listPrices[index]
            price - discount <= 0.0 || (role == ClinicRole.DOCTOR && discount > price * 0.10)
        }) return null
    return discounts
}

class ExecutionRepositoryImpl(
    private val firestore: FirebaseFirestore
) : ExecutionRepository {

    private val _visits = MutableStateFlow<List<Visit>>(emptyList())
    override val visits: StateFlow<List<Visit>> = _visits.asStateFlow()

    private val _procedures = MutableStateFlow<List<Procedure>>(emptyList())
    override val procedures: StateFlow<List<Procedure>> = _procedures.asStateFlow()

    private val _sessions = MutableStateFlow<List<Session>>(emptyList())
    override val sessions: StateFlow<List<Session>> = _sessions.asStateFlow()

    private val _syncEvents = MutableSharedFlow<ExecutionSyncEvent>(extraBufferCapacity = 64)
    override val syncEvents: SharedFlow<ExecutionSyncEvent> = _syncEvents.asSharedFlow()

    private val inFlightKeys = mutableSetOf<ProcedureKey>()

    private var visitsListener: ListenerRegistration? = null
    private var proceduresListener: ListenerRegistration? = null
    private var sessionsListener: ListenerRegistration? = null
    private var currentClinicId: String? = null
    private var currentPatientId: String? = null

    override fun observePatient(clinicId: String, patientId: String) {
        if (currentClinicId == clinicId && currentPatientId == patientId && visitsListener != null) {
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

        visitsListener = patientRef.collection("visits").addSnapshotListener { snapshot, error ->
            if (error != null) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.code.name))
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        val id = doc.getString("id") ?: doc.id
                        val pId = doc.getString("patientId") ?: patientId
                        val statusStr = doc.getString("status") ?: "OPEN"
                        val status = try { VisitStatus.valueOf(statusStr) } catch (_: Exception) { VisitStatus.OPEN }
                        val startedAt = (doc.get("startedAt") as? Number)?.toLong() ?: System.currentTimeMillis()
                        val startedBy = doc.getString("startedBy") ?: ""
                        val closedAt = (doc.get("closedAt") as? Number)?.toLong()
                        val closedBy = doc.getString("closedBy")
                        val doctorId = doc.getString("doctorId") ?: ""
                        val chiefComplaint = doc.getString("chiefComplaint")
                        val nextStepStr = doc.getString("nextStep") ?: "NONE"
                        val nextStep = try { NextStep.valueOf(nextStepStr) } catch (_: Exception) { NextStep.NONE }
                        val nextStepNote = doc.getString("nextStepNote")
                        val source = doc.getString("source") ?: "MANUAL"
                        val appointmentId = doc.getString("appointmentId")
                        val updatedAt = (doc.get("updatedAt") as? Number)?.toLong()
                        val updatedBy = doc.getString("updatedBy")

                        Visit(
                            id = id,
                            patientId = pId,
                            status = status,
                            startedAt = startedAt,
                            startedBy = startedBy,
                            closedAt = closedAt,
                            closedBy = closedBy,
                            doctorId = doctorId,
                            chiefComplaint = chiefComplaint,
                            nextStep = nextStep,
                            nextStepNote = nextStepNote,
                            source = source,
                            appointmentId = appointmentId,
                            updatedAt = updatedAt,
                            updatedBy = updatedBy
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
                _visits.value = list.sortedByDescending { it.startedAt }
            }
        }

        proceduresListener = patientRef.collection("procedures").addSnapshotListener { snapshot, error ->
            if (error != null) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.code.name))
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        val id = doc.getString("id") ?: doc.id
                        val pId = doc.getString("patientId") ?: patientId
                        val planItemId = doc.getString("planItemId") ?: ""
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

                        val statusStr = doc.getString("status") ?: "IN_PROGRESS"
                        val status = try { ProcedureStatus.valueOf(statusStr) } catch (_: Exception) { ProcedureStatus.IN_PROGRESS }

                        val startedAt = (doc.get("startedAt") as? Number)?.toLong() ?: System.currentTimeMillis()
                        val startedBy = doc.getString("startedBy") ?: ""
                        val visitId = doc.getString("visitId") ?: ""
                        val doctorId = doc.getString("doctorId") ?: ""

                        val priceSourceStr = doc.getString("priceSource") ?: "RESOLVER"
                        val priceSource = try { PriceSource.valueOf(priceSourceStr) } catch (_: Exception) { PriceSource.RESOLVER }

                        val priceAmount = (doc.get("priceAmount") as? Number)?.toDouble()
                        val adhoc = doc.getBoolean("adhoc") ?: false
                        val completedAt = (doc.get("completedAt") as? Number)?.toLong()
                        val completedBy = doc.getString("completedBy")
                        val cancelledAt = (doc.get("cancelledAt") as? Number)?.toLong()
                        val cancelledBy = doc.getString("cancelledBy")
                        val cancelReason = doc.getString("cancelReason")
                        val holdReason = doc.getString("holdReason")
                        val updatedAt = (doc.get("updatedAt") as? Number)?.toLong()
                        val updatedBy = doc.getString("updatedBy")

                        val proc = Procedure(
                            id = id,
                            patientId = pId,
                            planItemId = planItemId,
                            familyId = familyId,
                            selections = selections,
                            teeth = teeth,
                            scope = scope,
                            arch = arch,
                            quadrant = quadrant,
                            unitsCount = unitsCount,
                            status = status,
                            startedAt = startedAt,
                            startedBy = startedBy,
                            visitId = visitId,
                            doctorId = doctorId,
                            priceSource = priceSource,
                            priceAmount = priceAmount,
                            adhoc = adhoc,
                            completedAt = completedAt,
                            completedBy = completedBy,
                            cancelledAt = cancelledAt,
                            cancelledBy = cancelledBy,
                            cancelReason = cancelReason,
                            holdReason = holdReason,
                            updatedAt = updatedAt,
                            updatedBy = updatedBy
                        )
                        val key = ProcedureKey.fromProcedure(proc)
                        synchronized(inFlightKeys) { inFlightKeys.remove(key) }
                        proc
                    } catch (_: Exception) {
                        null
                    }
                }
                _procedures.value = list.sortedByDescending { it.startedAt }
            }
        }

        sessionsListener = patientRef.collection("sessions").addSnapshotListener { snapshot, error ->
            if (error != null) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.code.name))
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        val id = doc.getString("id") ?: doc.id
                        val pId = doc.getString("patientId") ?: patientId
                        val procedureId = doc.getString("procedureId") ?: ""
                        val visitId = doc.getString("visitId") ?: ""
                        val sessionNo = (doc.get("sessionNo") as? Number)?.toInt() ?: 1

                        val statusStr = doc.getString("status") ?: "DRAFT"
                        val status = try { SessionStatus.valueOf(statusStr) } catch (_: Exception) { SessionStatus.DRAFT }

                        val sessionDate = (doc.get("sessionDate") as? Number)?.toLong() ?: System.currentTimeMillis()
                        val doctorId = doc.getString("doctorId") ?: ""
                        val note = doc.getString("note")

                        @Suppress("UNCHECKED_CAST")
                        val complications = (doc.get("complications") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

                        @Suppress("UNCHECKED_CAST")
                        val data = (doc.get("data") as? Map<*, *>)?.entries?.associate {
                            (it.key as? String ?: "") to (it.value ?: "")
                        } ?: emptyMap()

                        val createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: System.currentTimeMillis()
                        val createdBy = doc.getString("createdBy") ?: ""
                        val doneAt = (doc.get("doneAt") as? Number)?.toLong()
                        val updatedAt = (doc.get("updatedAt") as? Number)?.toLong()
                        val updatedBy = doc.getString("updatedBy")

                        Session(
                            id = id,
                            patientId = pId,
                            procedureId = procedureId,
                            visitId = visitId,
                            sessionNo = sessionNo,
                            status = status,
                            sessionDate = sessionDate,
                            doctorId = doctorId,
                            note = note,
                            complications = complications,
                            data = data,
                            createdAt = createdAt,
                            createdBy = createdBy,
                            doneAt = doneAt,
                            updatedAt = updatedAt,
                            updatedBy = updatedBy
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
                _sessions.value = list.sortedBy { it.sessionNo }
            }
        }
    }

    override fun stopObserving() {
        visitsListener?.remove()
        visitsListener = null
        proceduresListener?.remove()
        proceduresListener = null
        sessionsListener?.remove()
        sessionsListener = null
        currentClinicId = null
        currentPatientId = null
        _visits.value = emptyList()
        _procedures.value = emptyList()
        _sessions.value = emptyList()
        synchronized(inFlightKeys) { inFlightKeys.clear() }
    }

    override fun startVisit(
        clinicId: String,
        patientId: String,
        doctorUid: String,
        chiefComplaint: String?
    ): Boolean {
        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val newVisitRef = patientRef.collection("visits").document()
        val now = System.currentTimeMillis()

        val map = mutableMapOf<String, Any>(
            "id" to newVisitRef.id,
            "patientId" to patientId,
            "status" to VisitStatus.OPEN.name,
            "startedAt" to now,
            "startedBy" to doctorUid,
            "doctorId" to doctorUid,
            "nextStep" to NextStep.NONE.name,
            "source" to "MANUAL",
            "updatedAt" to now,
            "updatedBy" to doctorUid,
            "schemaVersion" to 1
        )
        val trimmed = chiefComplaint?.trim()?.take(300)
        if (!trimmed.isNullOrBlank()) {
            map["chiefComplaint"] = trimmed
        }

        newVisitRef.set(map).addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }

        return true
    }

    override fun startProcedureFromPlanItem(
        clinicId: String,
        patientId: String,
        item: PlanItem,
        doctorUid: String,
        role: ClinicRole,
        discountAmount: Double?,
        discountReason: String?
    ): StartOutcome {
        if (role != ClinicRole.OWNER && role != ClinicRole.DOCTOR) {
            return StartOutcome.Unauthorized
        }
        val key = ProcedureKey.fromPlanItem(item)
        synchronized(inFlightKeys) {
            val gate = StartGate.check(_procedures.value, inFlightKeys, key)
            if (gate is StartGateCheck.AlreadyOpen) return StartOutcome.AlreadyOpen(gate.existingProcedureId)
            if (!inFlightKeys.add(key)) {
                return StartOutcome.AlreadyOpen(null)
            }
        }
        val price = item.priceAmount
        if (price == null || price <= 0.0) {
            synchronized(inFlightKeys) { inFlightKeys.remove(key) }
            return StartOutcome.NeedsPrice
        }

        val check = StartRules.canStart(item, _procedures.value)
        if (check !is StartResult.Ok) {
            synchronized(inFlightKeys) { inFlightKeys.remove(key) }
            return StartOutcome.InvalidItem(check.toString())
        }

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        val visitId = ensureTodayVisit(batch, patientRef, doctorUid, role, now)

        val procRef = patientRef.collection("procedures").document()
        val procId = procRef.id

        val procMap = mutableMapOf<String, Any>()
        procMap["id"] = procId
        procMap["patientId"] = patientId
        procMap["planItemId"] = item.id
        procMap["familyId"] = item.familyId
        procMap["selections"] = item.selections
        procMap["scope"] = item.scope.name
        procMap["status"] = ProcedureStatus.IN_PROGRESS.name
        procMap["startedAt"] = now
        procMap["startedBy"] = doctorUid
        procMap["visitId"] = visitId
        procMap["doctorId"] = doctorUid
        procMap["priceSource"] = item.priceSource.name
        procMap["adhoc"] = false
        procMap["updatedAt"] = now
        procMap["updatedBy"] = doctorUid
        procMap["schemaVersion"] = 1

        if (item.teeth.isNotEmpty()) procMap["teeth"] = item.teeth
        item.arch?.let { procMap["arch"] = it }
        item.quadrant?.let { procMap["quadrant"] = it }
        item.unitsCount?.let { procMap["unitsCount"] = it }
        item.priceAmount?.let { procMap["priceAmount"] = it }

        batch.set(procRef, procMap)

        val sessionRef = patientRef.collection("sessions").document()
        val sessionId = sessionRef.id

        val sessionMap = mutableMapOf<String, Any>(
            "id" to sessionId,
            "patientId" to patientId,
            "procedureId" to procId,
            "visitId" to visitId,
            "sessionNo" to 1,
            "status" to SessionStatus.DRAFT.name,
            "sessionDate" to now,
            "doctorId" to doctorUid,
            "createdAt" to now,
            "createdBy" to doctorUid,
            "updatedAt" to now,
            "updatedBy" to doctorUid,
            "schemaVersion" to 1
        )
        batch.set(sessionRef, sessionMap)

        val itemRef = patientRef.collection("plan_items").document(item.id)
        val itemUpdateMap = mutableMapOf<String, Any>(
            "status" to PlanItemStatus.IN_PROGRESS.name,
            "statusAt" to now,
            "statusBy" to doctorUid,
            "updatedAt" to now,
            "updatedBy" to doctorUid
        )
        batch.update(itemRef, itemUpdateMap)

        val listAmt = item.priceAmount ?: 0.0
        val discAmt = if (discountAmount != null && discountAmount > 0.0) discountAmount else null
        val netAmt = listAmt - (discAmt ?: 0.0)

        val ledgerRef = patientRef.collection("ledger").document()
        val ledgerMap = mutableMapOf<String, Any>(
            "id" to ledgerRef.id,
            "patientId" to patientId,
            "type" to LedgerType.CHARGE.name,
            "amount" to netAmt,
            "listAmount" to listAmt,
            "procedureId" to procId,
            "planItemId" to item.id,
            "visitId" to visitId,
            "description" to ProcedureLabelFormatter.formatPlanItem(item, ToothNotation.PALMER, false),
            "createdAt" to now,
            "createdBy" to doctorUid,
            "schemaVersion" to 1
        )
        if (discAmt != null) {
            if (discAmt <= 0.0 || discAmt >= listAmt || (role == ClinicRole.DOCTOR && discAmt > listAmt * 0.10)) {
                synchronized(inFlightKeys) { inFlightKeys.remove(key) }
                return StartOutcome.Failed("discount_limit")
            }
            ledgerMap["discountAmount"] = discAmt
        }
        val trimmedDiscReason = discountReason?.trim()?.take(300)
        if (!trimmedDiscReason.isNullOrBlank()) {
            ledgerMap["discountReason"] = trimmedDiscReason
        }
        batch.set(ledgerRef, ledgerMap)

        batch.update(
            patientRef,
            mapOf(
                "balance" to FieldValue.increment(netAmt),
                "updatedAt" to now
            )
        )

        batch.commit().addOnFailureListener { error ->
            synchronized(inFlightKeys) { inFlightKeys.remove(key) }
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }

        GlobalScope.launch(Dispatchers.IO) {
            delay(15000)
            synchronized(inFlightKeys) { inFlightKeys.remove(key) }
        }

        return StartOutcome.Started(listOf(procId))
    }

    override fun startAdHoc(
        clinicId: String,
        patientId: String,
        drafts: List<PlanItemDraft>,
        doctorUid: String,
        role: ClinicRole,
        discountAmount: Double?,
        discountReason: String?,
        planTitle: String
    ): StartOutcome {
        if (role != ClinicRole.OWNER && role != ClinicRole.DOCTOR) {
            return StartOutcome.Unauthorized
        }
        if (drafts.isEmpty()) {
            return StartOutcome.InvalidItem("empty_drafts")
        }

        val validDrafts = mutableListOf<PlanItemDraft>()
        val reservedKeys = mutableListOf<ProcedureKey>()
        var firstExistingProcId: String? = null
        val keysSeenInCall = mutableSetOf<ProcedureKey>()

        for (draft in drafts) {
            val key = ProcedureKey.fromPlanItemDraft(draft)
            if (!keysSeenInCall.add(key)) continue
            val gate = synchronized(inFlightKeys) {
                StartGate.check(_procedures.value, inFlightKeys, key).also {
                    if (it is StartGateCheck.Allowed) inFlightKeys.add(key)
                }
            }
            if (gate is StartGateCheck.AlreadyOpen) {
                if (firstExistingProcId == null) firstExistingProcId = gate.existingProcedureId
                continue
            }
            reservedKeys.add(key)
            val price = draft.manualPrice ?: draft.priceAmount
            if (price == null || price <= 0.0) {
                synchronized(inFlightKeys) { reservedKeys.forEach(inFlightKeys::remove) }
                return StartOutcome.NeedsPrice
            }
            validDrafts.add(draft)
        }

        if (validDrafts.isEmpty()) {
            return StartOutcome.AlreadyOpen(firstExistingProcId)
        }

        val listPrices = validDrafts.map { it.manualPrice ?: it.priceAmount ?: 0.0 }
        val discounts = distributeDiscounts(listPrices, discountAmount ?: 0.0, role)
            ?: run {
                synchronized(inFlightKeys) { reservedKeys.forEach(inFlightKeys::remove) }
                return StartOutcome.Failed("discount_limit")
            }

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val activePlanQuery = try {
            Tasks.await(patientRef.collection("plans").whereEqualTo("status", "ACTIVE").limit(1).get(), 3, TimeUnit.SECONDS)
        } catch (error: Exception) {
            synchronized(inFlightKeys) { reservedKeys.forEach(inFlightKeys::remove) }
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            return StartOutcome.Failed("plan_lookup")
        }
        val activePlanId = activePlanQuery?.documents?.firstOrNull()?.id

        val startedProcIds = mutableListOf<String>()
        val now = System.currentTimeMillis()
        var effectivePlanId = activePlanId

        for (i in validDrafts.indices) {
            val draft = validDrafts[i]
            val key = ProcedureKey.fromPlanItemDraft(draft)
            val batch = firestore.batch()
            val visitId = ensureTodayVisit(batch, patientRef, doctorUid, role, now)

            val planId = if (effectivePlanId != null) {
                effectivePlanId!!
            } else {
                val newPlanRef = patientRef.collection("plans").document()
                val newPlanId = newPlanRef.id
                val planMap = mapOf(
                    "id" to newPlanId,
                    "patientId" to patientId,
                    "title" to planTitle,
                    "status" to "ACTIVE",
                    "createdAt" to now,
                    "createdBy" to doctorUid,
                    "updatedAt" to now,
                    "schemaVersion" to 1
                )
                batch.set(newPlanRef, planMap)
                effectivePlanId = newPlanId
                newPlanId
            }

            val itemRef = patientRef.collection("plan_items").document()
            val itemId = itemRef.id
            val finalPrice = draft.manualPrice ?: draft.priceAmount ?: 0.0

            val itemMap = mutableMapOf<String, Any>(
                "id" to itemId,
                "patientId" to patientId,
                "planId" to planId,
                "familyId" to draft.familyId,
                "selections" to draft.selections,
                "scope" to draft.scope.name,
                "status" to PlanItemStatus.PROPOSED.name,
                "createdAt" to now,
                "createdBy" to doctorUid,
                "updatedAt" to now,
                "updatedBy" to doctorUid,
                "schemaVersion" to 1
            )
            if (draft.teeth.isNotEmpty()) itemMap["teeth"] = draft.teeth
            draft.arch?.let { itemMap["arch"] = it }
            draft.quadrant?.let { itemMap["quadrant"] = it }
            draft.unitsCount?.let { itemMap["unitsCount"] = it }
            itemMap["priceAmount"] = finalPrice
            draft.priceBreakdown?.let { itemMap["priceBreakdown"] = it }
            if (draft.manualPrice != null) {
                itemMap["priceSource"] = PriceSource.MANUAL.name
                if (!draft.manualPriceReason.isNullOrBlank()) {
                    itemMap["priceReason"] = draft.manualPriceReason!!.trim().take(500)
                }
            } else {
                itemMap["priceSource"] = PriceSource.RESOLVER.name
            }
            if (draft.findingIds.isNotEmpty()) itemMap["findingIds"] = draft.findingIds
            batch.set(itemRef, itemMap)

            val procRef = patientRef.collection("procedures").document()
            val procId = procRef.id
            val procMap = mutableMapOf<String, Any>(
                "id" to procId,
                "patientId" to patientId,
                "planItemId" to itemId,
                "familyId" to draft.familyId,
                "selections" to draft.selections,
                "scope" to draft.scope.name,
                "status" to ProcedureStatus.IN_PROGRESS.name,
                "startedAt" to now,
                "startedBy" to doctorUid,
                "visitId" to visitId,
                "doctorId" to doctorUid,
                "priceSource" to (if (draft.manualPrice != null) PriceSource.MANUAL else PriceSource.RESOLVER).name,
                "adhoc" to true,
                "updatedAt" to now,
                "updatedBy" to doctorUid,
                "schemaVersion" to 1
            )
            if (draft.teeth.isNotEmpty()) procMap["teeth"] = draft.teeth
            draft.arch?.let { procMap["arch"] = it }
            draft.quadrant?.let { procMap["quadrant"] = it }
            draft.unitsCount?.let { procMap["unitsCount"] = it }
            procMap["priceAmount"] = finalPrice
            batch.set(procRef, procMap)

            val sessionRef = patientRef.collection("sessions").document()
            val sessionMap = mapOf(
                "id" to sessionRef.id,
                "patientId" to patientId,
                "procedureId" to procId,
                "visitId" to visitId,
                "sessionNo" to 1,
                "status" to SessionStatus.DRAFT.name,
                "sessionDate" to now,
                "doctorId" to doctorUid,
                "createdAt" to now,
                "createdBy" to doctorUid,
                "updatedAt" to now,
                "updatedBy" to doctorUid,
                "schemaVersion" to 1
            )
            batch.set(sessionRef, sessionMap)

            val disc = discounts[i]
            val net = finalPrice - disc
            val ledgerRef = patientRef.collection("ledger").document()
            val ledgerMap = mutableMapOf<String, Any>(
                "id" to ledgerRef.id,
                "patientId" to patientId,
                "type" to LedgerType.CHARGE.name,
                "amount" to net,
                "listAmount" to finalPrice,
                "procedureId" to procId,
                "planItemId" to itemId,
                "visitId" to visitId,
                "description" to ProcedureLabelFormatter.formatPlanItem(
                    PlanItem(
                        id = itemId, patientId = patientId, planId = planId, familyId = draft.familyId,
                        selections = draft.selections, teeth = draft.teeth, scope = draft.scope,
                        arch = draft.arch, quadrant = draft.quadrant, unitsCount = draft.unitsCount,
                        priceAmount = finalPrice, priceSource = PriceSource.RESOLVER, status = PlanItemStatus.IN_PROGRESS,
                        createdAt = now, createdBy = doctorUid
                    ), ToothNotation.PALMER, false
                ),
                "createdAt" to now,
                "createdBy" to doctorUid,
                "schemaVersion" to 1
            )
            if (disc > 0.0) {
                ledgerMap["discountAmount"] = disc
            }
            if (!discountReason.isNullOrBlank()) {
                ledgerMap["discountReason"] = discountReason.trim().take(300)
            }
            batch.set(ledgerRef, ledgerMap)

            batch.update(
                patientRef,
                mapOf(
                    "balance" to FieldValue.increment(net),
                    "updatedAt" to now
                )
            )

            batch.commit().addOnFailureListener { error ->
                synchronized(inFlightKeys) { inFlightKeys.remove(key) }
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }

            GlobalScope.launch(Dispatchers.IO) {
                delay(15000)
                synchronized(inFlightKeys) { inFlightKeys.remove(key) }
            }

            startedProcIds.add(procId)
        }

        return StartOutcome.Started(startedProcIds)
    }

    override fun addSession(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        doctorUid: String,
        role: ClinicRole
    ): String? {
        if (role != ClinicRole.OWNER && role != ClinicRole.DOCTOR) return null

        val procSessions = _sessions.value.filter { it.procedureId == procedure.id }
        val lastSession = procSessions.maxByOrNull { it.sessionNo }
        if (lastSession != null && lastSession.status != SessionStatus.DONE) {
            return null
        }

        val nextNo = (lastSession?.sessionNo ?: 0) + 1
        if (nextNo > 50) return null

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        val todayVisitId = ensureTodayVisit(batch, patientRef, doctorUid, role, now)

        val sessionRef = patientRef.collection("sessions").document()
        val sessionId = sessionRef.id

        val map = mutableMapOf<String, Any>()
        map["id"] = sessionId
        map["patientId"] = patientId
        map["procedureId"] = procedure.id
        map["visitId"] = todayVisitId
        map["sessionNo"] = nextNo
        map["status"] = SessionStatus.DRAFT.name
        map["sessionDate"] = now
        map["doctorId"] = doctorUid
        map["createdAt"] = now
        map["createdBy"] = doctorUid
        map["updatedAt"] = now
        map["updatedBy"] = doctorUid
        map["schemaVersion"] = 1

        batch.set(sessionRef, map)

        batch.commit().addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }

        return sessionId
    }

    override fun continueProcedure(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        doctorUid: String,
        role: ClinicRole
    ): ContinueResult {
        if (role != ClinicRole.OWNER && role != ClinicRole.DOCTOR) {
            return ContinueResult.Failed("unauthorized_role")
        }

        val procSessions = _sessions.value.filter { it.procedureId == procedure.id }
        val lastSession = procSessions.maxByOrNull { it.sessionNo }

        val now = System.currentTimeMillis()
        val todayState = TodayResolver.resolve(
            visits = _visits.value,
            sessions = _sessions.value,
            procedures = _procedures.value,
            now = now,
            zone = ZoneId.systemDefault()
        )
        val todayVisit = todayState.todayVisit

        if (lastSession != null && lastSession.status == SessionStatus.DRAFT) {
            return if (todayVisit != null && lastSession.visitId == todayVisit.id) {
                ContinueResult.Opened(lastSession.id)
            } else {
                ContinueResult.NeedsStaleDecision(lastSession)
            }
        }

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val batch = firestore.batch()
        val todayVisitId = ensureTodayVisit(batch, patientRef, doctorUid, role, now)

        val sessionRef = patientRef.collection("sessions").document()
        val newSessionId = sessionRef.id
        val nextNo = (lastSession?.sessionNo ?: 0) + 1

        val sessionMap = mutableMapOf<String, Any>(
            "id" to newSessionId,
            "patientId" to patientId,
            "procedureId" to procedure.id,
            "visitId" to todayVisitId,
            "sessionNo" to nextNo,
            "status" to SessionStatus.DRAFT.name,
            "sessionDate" to now,
            "doctorId" to doctorUid,
            "createdAt" to now,
            "createdBy" to doctorUid,
            "updatedAt" to now,
            "updatedBy" to doctorUid,
            "schemaVersion" to 1
        )
        batch.set(sessionRef, sessionMap)

        batch.commit().addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }

        return ContinueResult.Created(newSessionId)
    }

    override fun saveSessionDraft(
        clinicId: String,
        patientId: String,
        session: Session,
        note: String?,
        complications: List<String>,
        data: Map<String, Any>
    ) {
        if (session.status != SessionStatus.DRAFT) return

        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("sessions")
            .document(session.id)

        val now = System.currentTimeMillis()
        val map = mutableMapOf<String, Any>()
        map["updatedAt"] = now

        val trimmedNote = note?.trim()?.take(2000)
        if (!trimmedNote.isNullOrBlank()) {
            map["note"] = trimmedNote
        } else {
            map["note"] = FieldValue.delete()
        }

        val trimmedComplications = complications.take(20)
        if (trimmedComplications.isNotEmpty()) {
            map["complications"] = trimmedComplications
        } else {
            map["complications"] = FieldValue.delete()
        }

        if (data.isNotEmpty()) {
            map["data"] = data
        } else {
            map["data"] = FieldValue.delete()
        }

        docRef.update(map).addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }
    }

    override fun finishSession(
        clinicId: String,
        patientId: String,
        session: Session,
        byUid: String
    ) {
        if (session.status != SessionStatus.DRAFT) return

        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("sessions")
            .document(session.id)

        val now = System.currentTimeMillis()
        val map = mutableMapOf<String, Any>()
        map["status"] = SessionStatus.DONE.name
        map["doneAt"] = now
        map["updatedAt"] = now
        map["updatedBy"] = byUid

        docRef.update(map).addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }
    }

    override fun holdProcedure(
        clinicId: String,
        patientId: String,
        procedureId: String,
        reason: String?,
        byUid: String
    ) {
        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("procedures")
            .document(procedureId)

        val now = System.currentTimeMillis()
        val map = mutableMapOf<String, Any>()
        map["status"] = ProcedureStatus.ON_HOLD.name
        map["updatedAt"] = now
        map["updatedBy"] = byUid

        val trimmed = reason?.trim()?.take(500)
        if (!trimmed.isNullOrBlank()) {
            map["holdReason"] = trimmed
        } else {
            map["holdReason"] = FieldValue.delete()
        }

        docRef.update(map).addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }
    }

    override fun resumeProcedure(
        clinicId: String,
        patientId: String,
        procedureId: String,
        byUid: String
    ) {
        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("procedures")
            .document(procedureId)

        val now = System.currentTimeMillis()
        val map = mutableMapOf<String, Any>()
        map["status"] = ProcedureStatus.IN_PROGRESS.name
        map["holdReason"] = FieldValue.delete()
        map["updatedAt"] = now
        map["updatedBy"] = byUid

        docRef.update(map).addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }
    }

    override fun completeProcedure(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        item: PlanItem?,
        lastDraftSession: Session?,
        byUid: String
    ) {
        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        val procRef = patientRef.collection("procedures").document(procedure.id)
        val procMap = mutableMapOf<String, Any>()
        procMap["status"] = ProcedureStatus.COMPLETED.name
        procMap["completedAt"] = now
        procMap["completedBy"] = byUid
        procMap["updatedAt"] = now
        procMap["updatedBy"] = byUid
        batch.update(procRef, procMap)

        if (item != null) {
            val itemRef = patientRef.collection("plan_items").document(item.id)
            val itemMap = mutableMapOf<String, Any>()
            itemMap["status"] = PlanItemStatus.COMPLETED.name
            itemMap["statusAt"] = now
            itemMap["statusBy"] = byUid
            itemMap["updatedAt"] = now
            itemMap["updatedBy"] = byUid
            batch.update(itemRef, itemMap)
        }

        if (lastDraftSession != null && lastDraftSession.status == SessionStatus.DRAFT) {
            val sessionRef = patientRef.collection("sessions").document(lastDraftSession.id)
            val sessionMap = mutableMapOf<String, Any>()
            sessionMap["status"] = SessionStatus.DONE.name
            sessionMap["doneAt"] = now
            sessionMap["updatedAt"] = now
            sessionMap["updatedBy"] = byUid
            batch.update(sessionRef, sessionMap)
        }

        batch.commit().addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }
    }

    override fun cancelProcedure(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        reason: String,
        byUid: String
    ) {
        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        patientRef.collection("ledger")
            .whereEqualTo("procedureId", procedure.id)
            .whereEqualTo("type", LedgerType.CHARGE.name)
            .get()
            .addOnSuccessListener { snapshot ->
                val charges = snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val id = doc.id
                    val amount = (data["amount"] as? Number)?.toDouble() ?: 0.0
                    id to amount
                }

                patientRef.collection("ledger")
                    .whereEqualTo("type", LedgerType.REVERSAL.name)
                    .get()
                    .addOnSuccessListener { revSnapshot ->
                        val reversedIds = revSnapshot.documents.mapNotNull { it.getString("reverses") }.toSet()
                        val activeCharge = charges.firstOrNull { it.first !in reversedIds }

                        if (activeCharge == null) {
                            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected("ledger_charge_not_found"))
                            return@addOnSuccessListener
                        }

                        val (chargeId, chargeAmount) = activeCharge
                        val batch = firestore.batch()
                        val now = System.currentTimeMillis()

                        val procRef = patientRef.collection("procedures").document(procedure.id)
                        val procMap = mutableMapOf<String, Any>(
                            "status" to ProcedureStatus.CANCELLED.name,
                            "cancelledAt" to now,
                            "cancelledBy" to byUid,
                            "cancelReason" to reason.trim().take(500),
                            "updatedAt" to now,
                            "updatedBy" to byUid
                        )
                        batch.update(procRef, procMap)

                        val itemRef = patientRef.collection("plan_items").document(procedure.planItemId)
                        val itemMap = mutableMapOf<String, Any>(
                            "status" to PlanItemStatus.ACCEPTED.name,
                            "statusReason" to reason.trim().take(500),
                            "statusAt" to now,
                            "statusBy" to byUid,
                            "updatedAt" to now,
                            "updatedBy" to byUid
                        )
                        batch.update(itemRef, itemMap)

                        val ledgerRef = patientRef.collection("ledger").document()
                        val reversalMap = mutableMapOf<String, Any>(
                            "id" to ledgerRef.id,
                            "patientId" to patientId,
                            "type" to LedgerType.REVERSAL.name,
                            "amount" to chargeAmount,
                            "reverses" to chargeId,
                            "procedureId" to procedure.id,
                            "planItemId" to procedure.planItemId,
                            "visitId" to procedure.visitId,
                            "reason" to reason.trim().take(300),
                            "description" to "Reversal for procedure cancellation",
                            "createdAt" to now,
                            "createdBy" to byUid,
                            "schemaVersion" to 1
                        )
                        batch.set(ledgerRef, reversalMap)

                        batch.update(
                            patientRef,
                            mapOf(
                                "balance" to FieldValue.increment(-chargeAmount),
                                "updatedAt" to now
                            )
                        )

                        batch.commit().addOnFailureListener { error ->
                            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
                        }
                    }
                    .addOnFailureListener { error ->
                        _syncEvents.tryEmit(ExecutionSyncEvent.Rejected("ledger_charge_not_found"))
                    }
            }
            .addOnFailureListener { error ->
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected("ledger_charge_not_found"))
            }
    }

    override fun closeVisit(
        clinicId: String,
        patientId: String,
        visit: Visit,
        nextStep: NextStep,
        note: String?,
        byUid: String
    ) {
        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        val visitRef = patientRef.collection("visits").document(visit.id)
        val visitMap = mutableMapOf<String, Any>(
            "status" to VisitStatus.CLOSED.name,
            "closedAt" to now,
            "closedBy" to byUid,
            "nextStep" to nextStep.name,
            "updatedAt" to now,
            "updatedBy" to byUid
        )
        val trimmed = note?.trim()?.take(300)
        if (!trimmed.isNullOrBlank()) {
            visitMap["nextStepNote"] = trimmed
        } else {
            visitMap["nextStepNote"] = FieldValue.delete()
        }
        batch.update(visitRef, visitMap)

        val draftSessions = _sessions.value.filter { it.visitId == visit.id && it.status == SessionStatus.DRAFT }
        for (sess in draftSessions) {
            val sessRef = patientRef.collection("sessions").document(sess.id)
            batch.update(
                sessRef,
                mapOf(
                    "status" to SessionStatus.DONE.name,
                    "doneAt" to now,
                    "updatedAt" to now,
                    "updatedBy" to byUid
                )
            )
        }

        batch.commit().addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }
    }

    override fun updateChiefComplaint(
        clinicId: String,
        patientId: String,
        visitId: String,
        chiefComplaint: String?,
        byUid: String
    ) {
        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("visits")
            .document(visitId)

        val now = System.currentTimeMillis()
        val map = mutableMapOf<String, Any>()
        map["updatedAt"] = now
        map["updatedBy"] = byUid

        val trimmed = chiefComplaint?.trim()?.take(300)
        if (!trimmed.isNullOrBlank()) {
            map["chiefComplaint"] = trimmed
        } else {
            map["chiefComplaint"] = FieldValue.delete()
        }

        docRef.update(map).addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }
    }

    private fun ensureTodayVisit(
        batch: com.google.firebase.firestore.WriteBatch,
        patientRef: com.google.firebase.firestore.DocumentReference,
        byUid: String,
        role: ClinicRole,
        now: Long
    ): String {
        val state = TodayResolver.resolve(
            visits = _visits.value,
            sessions = _sessions.value,
            procedures = _procedures.value,
            now = now,
            zone = ZoneId.systemDefault()
        )

        if (role == ClinicRole.OWNER || role == ClinicRole.DOCTOR) {
            for (stale in state.staleVisits) {
                val vRef = patientRef.collection("visits").document(stale.id)
                batch.update(
                    vRef,
                    mapOf(
                        "status" to VisitStatus.CLOSED.name,
                        "closedAt" to now,
                        "closedBy" to byUid,
                        "nextStep" to NextStep.NONE.name,
                        "nextStepNote" to "AUTO_CLOSED",
                        "updatedAt" to now,
                        "updatedBy" to byUid
                    )
                )
            }
        }

        val todayVisit = state.todayVisit
        if (todayVisit != null) {
            return todayVisit.id
        }

        val newVisitRef = patientRef.collection("visits").document()
        val newVisitId = newVisitRef.id
        val visitMap = mutableMapOf<String, Any>(
            "id" to newVisitId,
            "patientId" to patientRef.id,
            "status" to VisitStatus.OPEN.name,
            "startedAt" to now,
            "startedBy" to byUid,
            "doctorId" to byUid,
            "nextStep" to NextStep.NONE.name,
            "source" to "AUTO",
            "updatedAt" to now,
            "updatedBy" to byUid,
            "schemaVersion" to 1
        )
        batch.set(newVisitRef, visitMap)
        return newVisitId
    }

    override fun closeStaleVisits(
        clinicId: String,
        patientId: String,
        byUid: String,
        role: ClinicRole
    ) {
        if (role != ClinicRole.OWNER && role != ClinicRole.DOCTOR) return

        val now = System.currentTimeMillis()
        val state = TodayResolver.resolve(
            visits = _visits.value,
            sessions = _sessions.value,
            procedures = _procedures.value,
            now = now,
            zone = ZoneId.systemDefault()
        )

        if (state.staleVisits.isEmpty()) return

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val batch = firestore.batch()
        for (stale in state.staleVisits) {
            val vRef = patientRef.collection("visits").document(stale.id)
            batch.update(
                vRef,
                mapOf(
                    "status" to VisitStatus.CLOSED.name,
                    "closedAt" to now,
                    "closedBy" to byUid,
                    "nextStep" to NextStep.NONE.name,
                    "nextStepNote" to "AUTO_CLOSED",
                    "updatedAt" to now,
                    "updatedBy" to byUid
                )
            )
        }

        batch.commit().addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }
    }

    override fun saveComplaint(
        clinicId: String,
        patientId: String,
        text: String?,
        byUid: String,
        role: ClinicRole
    ) {
        val now = System.currentTimeMillis()
        val state = TodayResolver.resolve(
            visits = _visits.value,
            sessions = _sessions.value,
            procedures = _procedures.value,
            now = now,
            zone = ZoneId.systemDefault()
        )

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val currentVisit = state.todayVisit
        val trimmedText = text?.trim()?.take(300)

        if (currentVisit != null) {
            val docRef = patientRef.collection("visits").document(currentVisit.id)
            val map = mutableMapOf<String, Any>()
            map["updatedAt"] = now
            map["updatedBy"] = byUid
            if (!trimmedText.isNullOrBlank()) {
                map["chiefComplaint"] = trimmedText
            } else {
                map["chiefComplaint"] = FieldValue.delete()
            }
            docRef.update(map).addOnFailureListener { error ->
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
        } else {
            val batch = firestore.batch()

            if (role == ClinicRole.OWNER || role == ClinicRole.DOCTOR) {
                for (stale in state.staleVisits) {
                    val vRef = patientRef.collection("visits").document(stale.id)
                    batch.update(
                        vRef,
                        mapOf(
                            "status" to VisitStatus.CLOSED.name,
                            "closedAt" to now,
                            "closedBy" to byUid,
                            "nextStep" to NextStep.NONE.name,
                            "nextStepNote" to "AUTO_CLOSED",
                            "updatedAt" to now,
                            "updatedBy" to byUid
                        )
                    )
                }
            }

            val newVisitRef = patientRef.collection("visits").document()
            val visitMap = mutableMapOf<String, Any>(
                "id" to newVisitRef.id,
                "patientId" to patientId,
                "status" to VisitStatus.OPEN.name,
                "startedAt" to now,
                "startedBy" to byUid,
                "doctorId" to byUid,
                "nextStep" to NextStep.NONE.name,
                "source" to "MANUAL",
                "updatedAt" to now,
                "updatedBy" to byUid,
                "schemaVersion" to 1
            )
            if (!trimmedText.isNullOrBlank()) {
                visitMap["chiefComplaint"] = trimmedText
            }
            batch.set(newVisitRef, visitMap)

            batch.commit().addOnFailureListener { error ->
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun handoverPatient(
        clinicId: String,
        patientId: String,
        visit: Visit,
        nextStep: NextStep,
        note: String?,
        byUid: String
    ) {
        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        val draftSessions = _sessions.value.filter { it.visitId == visit.id && it.status == SessionStatus.DRAFT }
        for (sess in draftSessions) {
            val sessRef = patientRef.collection("sessions").document(sess.id)
            batch.update(
                sessRef,
                mapOf(
                    "status" to SessionStatus.DONE.name,
                    "doneAt" to now,
                    "updatedAt" to now,
                    "updatedBy" to byUid
                )
            )
        }

        val visitRef = patientRef.collection("visits").document(visit.id)
        val visitMap = mutableMapOf<String, Any>(
            "status" to VisitStatus.CLOSED.name,
            "closedAt" to now,
            "closedBy" to byUid,
            "nextStep" to nextStep.name,
            "updatedAt" to now,
            "updatedBy" to byUid
        )
        val trimmed = note?.trim()?.take(300)
        if (!trimmed.isNullOrBlank()) {
            visitMap["nextStepNote"] = trimmed
        } else {
            visitMap["nextStepNote"] = FieldValue.delete()
        }
        batch.update(visitRef, visitMap)

        batch.commit().addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }
    }

    override fun finishStaleDraftAndContinue(
        clinicId: String,
        patientId: String,
        staleDraftSession: Session,
        procedure: Procedure,
        byUid: String,
        role: ClinicRole
    ): String? {
        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        val staleRef = patientRef.collection("sessions").document(staleDraftSession.id)
        batch.update(
            staleRef,
            mapOf(
                "status" to SessionStatus.DONE.name,
                "doneAt" to now,
                "updatedAt" to now,
                "updatedBy" to byUid
            )
        )

        val todayVisitId = ensureTodayVisit(batch, patientRef, byUid, role, now)

        val procSessions = _sessions.value.filter { it.procedureId == procedure.id }
        val lastSessionNo = procSessions.maxOfOrNull { it.sessionNo } ?: 0
        val nextNo = lastSessionNo + 1

        val sessionRef = patientRef.collection("sessions").document()
        val newSessionId = sessionRef.id

        val sessionMap = mutableMapOf<String, Any>(
            "id" to newSessionId,
            "patientId" to patientId,
            "procedureId" to procedure.id,
            "visitId" to todayVisitId,
            "sessionNo" to nextNo,
            "status" to SessionStatus.DRAFT.name,
            "sessionDate" to now,
            "doctorId" to byUid,
            "createdAt" to now,
            "createdBy" to byUid,
            "updatedAt" to now,
            "updatedBy" to byUid,
            "schemaVersion" to 1
        )
        batch.set(sessionRef, sessionMap)

        batch.commit().addOnFailureListener { error ->
            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }

        return newSessionId
    }
}
