package com.aoclinic.app.data.repository

import com.aoclinic.app.BuildConfig
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.LedgerType
import com.aoclinic.app.domain.model.NextStep
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.PlanItemStatus
import com.aoclinic.app.domain.model.PriceSource
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureLabelFormatter
import com.aoclinic.app.domain.model.ProcedureStatus
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.SessionStatus
import com.aoclinic.app.domain.model.StartResult
import com.aoclinic.app.domain.model.StartRules
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.Visit
import com.aoclinic.app.domain.model.VisitStatus
import com.aoclinic.app.domain.repository.ExecutionRepository
import com.aoclinic.app.domain.repository.ExecutionSyncEvent
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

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
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.code.name))
                }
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
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.code.name))
                }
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
                        val completedAt = (doc.get("completedAt") as? Number)?.toLong()
                        val completedBy = doc.getString("completedBy")
                        val cancelledAt = (doc.get("cancelledAt") as? Number)?.toLong()
                        val cancelledBy = doc.getString("cancelledBy")
                        val cancelReason = doc.getString("cancelReason")
                        val holdReason = doc.getString("holdReason")
                        val doctorId = doc.getString("doctorId") ?: ""
                        val priceAmount = (doc.get("priceAmount") as? Number)?.toDouble()

                        val sourceStr = doc.getString("priceSource") ?: "RESOLVER"
                        val priceSource = try { PriceSource.valueOf(sourceStr) } catch (_: Exception) { PriceSource.RESOLVER }

                        val templateKey = doc.getString("templateKey")
                        val adhoc = doc.getBoolean("adhoc") ?: false
                        val updatedAt = (doc.get("updatedAt") as? Number)?.toLong()
                        val updatedBy = doc.getString("updatedBy")

                        Procedure(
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
                            completedAt = completedAt,
                            completedBy = completedBy,
                            cancelledAt = cancelledAt,
                            cancelledBy = cancelledBy,
                            cancelReason = cancelReason,
                            holdReason = holdReason,
                            doctorId = doctorId,
                            priceAmount = priceAmount,
                            priceSource = priceSource,
                            templateKey = templateKey,
                            adhoc = adhoc,
                            updatedAt = updatedAt,
                            updatedBy = updatedBy
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
                _procedures.value = list.sortedByDescending { it.startedAt }
            }
        }

        sessionsListener = patientRef.collection("sessions").addSnapshotListener { snapshot, error ->
            if (error != null) {
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.code.name))
                }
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

                        @Suppress("UNCHECKED_CAST")
                        val data = (doc.get("data") as? Map<String, Any>) ?: emptyMap()

                        val note = doc.getString("note")

                        @Suppress("UNCHECKED_CAST")
                        val complications = (doc.get("complications") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

                        val doctorId = doc.getString("doctorId") ?: ""
                        val createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: System.currentTimeMillis()
                        val createdBy = doc.getString("createdBy") ?: ""
                        val updatedAt = (doc.get("updatedAt") as? Number)?.toLong()
                        val updatedBy = doc.getString("updatedBy")
                        val doneAt = (doc.get("doneAt") as? Number)?.toLong()

                        Session(
                            id = id,
                            patientId = pId,
                            procedureId = procedureId,
                            visitId = visitId,
                            sessionNo = sessionNo,
                            status = status,
                            sessionDate = sessionDate,
                            data = data,
                            note = note,
                            complications = complications,
                            doctorId = doctorId,
                            createdAt = createdAt,
                            createdBy = createdBy,
                            updatedAt = updatedAt,
                            updatedBy = updatedBy,
                            doneAt = doneAt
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
        proceduresListener?.remove()
        sessionsListener?.remove()
        visitsListener = null
        proceduresListener = null
        sessionsListener = null
        currentClinicId = null
        currentPatientId = null
        _visits.value = emptyList()
        _procedures.value = emptyList()
        _sessions.value = emptyList()
    }

    override fun startVisit(
        clinicId: String,
        patientId: String,
        doctorUid: String,
        chiefComplaint: String?
    ): Boolean {
        if (_visits.value.any { it.status == VisitStatus.OPEN }) {
            return false
        }

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val visitRef = patientRef.collection("visits").document()
        val visitId = visitRef.id
        val now = System.currentTimeMillis()

        val map = mutableMapOf<String, Any>()
        map["id"] = visitId
        map["patientId"] = patientId
        map["status"] = VisitStatus.OPEN.name
        map["startedAt"] = now
        map["startedBy"] = doctorUid
        map["doctorId"] = doctorUid
        map["nextStep"] = NextStep.NONE.name
        map["source"] = "MANUAL"
        map["updatedAt"] = now
        map["updatedBy"] = doctorUid
        map["schemaVersion"] = 1

        val trimmedComplaint = chiefComplaint?.trim()?.take(300)
        if (!trimmedComplaint.isNullOrBlank()) {
            map["chiefComplaint"] = trimmedComplaint
        }

        visitRef.set(map).addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
        }

        return true
    }

    override fun startProcedureFromPlanItem(
        clinicId: String,
        patientId: String,
        item: PlanItem,
        doctorUid: String,
        discountAmount: Double?,
        discountReason: String?
    ): String? {
        val dup = com.aoclinic.app.domain.model.DuplicateProcedureGuard.find(_procedures.value, item.familyId, item.teeth, item.scope)
        if (dup != null) {
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected("ALREADY_OPEN"))
            }
            return null
        }

        val check = StartRules.canStart(item, _procedures.value)
        if (check !is StartResult.Ok) return null

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        // 1. Visit
        val openVisit = _visits.value.firstOrNull { it.status == VisitStatus.OPEN }
        val visitId = if (openVisit != null) {
            openVisit.id
        } else {
            val newVisitRef = patientRef.collection("visits").document()
            val newVisitId = newVisitRef.id
            val visitMap = mutableMapOf<String, Any>()
            visitMap["id"] = newVisitId
            visitMap["patientId"] = patientId
            visitMap["status"] = VisitStatus.OPEN.name
            visitMap["startedAt"] = now
            visitMap["startedBy"] = doctorUid
            visitMap["doctorId"] = doctorUid
            visitMap["nextStep"] = NextStep.NONE.name
            visitMap["source"] = "MANUAL"
            visitMap["updatedAt"] = now
            visitMap["updatedBy"] = doctorUid
            visitMap["schemaVersion"] = 1
            batch.set(newVisitRef, visitMap)
            newVisitId
        }

        // 2. Procedure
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

        // 3. Session 1
        val sessionRef = patientRef.collection("sessions").document()
        val sessionId = sessionRef.id

        val sessionMap = mutableMapOf<String, Any>()
        sessionMap["id"] = sessionId
        sessionMap["patientId"] = patientId
        sessionMap["procedureId"] = procId
        sessionMap["visitId"] = visitId
        sessionMap["sessionNo"] = 1
        sessionMap["status"] = SessionStatus.DRAFT.name
        sessionMap["sessionDate"] = now
        sessionMap["doctorId"] = doctorUid
        sessionMap["createdAt"] = now
        sessionMap["createdBy"] = doctorUid
        sessionMap["updatedAt"] = now
        sessionMap["updatedBy"] = doctorUid
        sessionMap["schemaVersion"] = 1

        batch.set(sessionRef, sessionMap)

        // 4. Update Plan Item
        val itemRef = patientRef.collection("plan_items").document(item.id)
        val itemUpdateMap = mutableMapOf<String, Any>()
        itemUpdateMap["status"] = PlanItemStatus.IN_PROGRESS.name
        itemUpdateMap["statusAt"] = now
        itemUpdateMap["statusBy"] = doctorUid
        itemUpdateMap["updatedAt"] = now
        itemUpdateMap["updatedBy"] = doctorUid

        batch.update(itemRef, itemUpdateMap)

        // 5. Ledger Charge & Patient balance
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
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
        }

        return procId
    }

    override fun startAdHoc(
        clinicId: String,
        patientId: String,
        drafts: List<PlanItemDraft>,
        doctorUid: String,
        discountAmount: Double?,
        discountReason: String?
    ): List<String> {
        if (drafts.isEmpty()) return emptyList()

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val createdProcIds = mutableListOf<String>()

        for (draft in drafts) {
            val dup = com.aoclinic.app.domain.model.DuplicateProcedureGuard.find(_procedures.value, draft.familyId, draft.teeth, draft.scope)
            if (dup != null) {
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(ExecutionSyncEvent.Rejected("ALREADY_OPEN"))
                }
                continue
            }

            val finalPrice = draft.manualPrice ?: draft.priceAmount
            if (finalPrice == null) continue

            val now = System.currentTimeMillis()

            // Active plan
            val activePlanId = patientRef.collection("plans").document().id

            // Batch 1: create plan item
            val itemRef = patientRef.collection("plan_items").document()
            val itemId = itemRef.id

            val itemMap = mutableMapOf<String, Any>()
            itemMap["id"] = itemId
            itemMap["patientId"] = patientId
            itemMap["planId"] = activePlanId
            itemMap["familyId"] = draft.familyId
            itemMap["selections"] = draft.selections
            itemMap["scope"] = draft.scope.name
            itemMap["status"] = PlanItemStatus.PROPOSED.name
            itemMap["statusReason"] = "ADHOC"
            itemMap["createdAt"] = now
            itemMap["createdBy"] = doctorUid
            itemMap["updatedAt"] = now
            itemMap["updatedBy"] = doctorUid
            itemMap["schemaVersion"] = 1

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

            val batch1 = firestore.batch()
            batch1.set(itemRef, itemMap)

            val createdItem = PlanItem(
                id = itemId,
                patientId = patientId,
                planId = activePlanId,
                familyId = draft.familyId,
                selections = draft.selections,
                teeth = draft.teeth,
                scope = draft.scope,
                arch = draft.arch,
                quadrant = draft.quadrant,
                unitsCount = draft.unitsCount,
                priceAmount = finalPrice,
                priceBreakdown = draft.priceBreakdown,
                priceSource = if (draft.manualPrice != null) PriceSource.MANUAL else PriceSource.RESOLVER,
                status = PlanItemStatus.PROPOSED,
                statusReason = "ADHOC",
                createdAt = now,
                createdBy = doctorUid,
                findingIds = draft.findingIds
            )

            batch1.commit().addOnFailureListener { error ->
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
                }
            }

            // Batch 2: start procedure from item with adhoc = true
            val procId = startProcedureFromPlanItem(clinicId, patientId, createdItem, doctorUid, discountAmount, discountReason)
            if (procId != null) {
                val pRef = patientRef.collection("procedures").document(procId)
                pRef.update("adhoc", true)
                createdProcIds.add(procId)
            }
        }

        return createdProcIds
    }

    override fun addSession(
        clinicId: String,
        patientId: String,
        procedure: Procedure,
        doctorUid: String
    ): String? {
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

        val sessionRef = patientRef.collection("sessions").document()
        val sessionId = sessionRef.id
        val now = System.currentTimeMillis()

        val map = mutableMapOf<String, Any>()
        map["id"] = sessionId
        map["patientId"] = patientId
        map["procedureId"] = procedure.id
        map["visitId"] = procedure.visitId
        map["sessionNo"] = nextNo
        map["status"] = SessionStatus.DRAFT.name
        map["sessionDate"] = now
        map["doctorId"] = doctorUid
        map["createdAt"] = now
        map["createdBy"] = doctorUid
        map["updatedAt"] = now
        map["updatedBy"] = doctorUid
        map["schemaVersion"] = 1

        sessionRef.set(map).addOnFailureListener { error ->
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
        }

        return sessionId
    }

    override fun continueProcedure(clinicId: String, patientId: String, procedure: Procedure, doctorUid: String): String? {
        val procSessions = _sessions.value.filter { it.procedureId == procedure.id }
        val lastSession = procSessions.maxByOrNull { it.sessionNo }
        val patientRef = firestore.collection("clinics_v3").document(clinicId).collection("patients").document(patientId)
        val openVisit = _visits.value.firstOrNull { it.status == VisitStatus.OPEN }
        val needsSession = lastSession?.status == SessionStatus.DONE || lastSession == null
        if (!needsSession && openVisit != null) return lastSession?.id
        val now = System.currentTimeMillis()
        val batch = firestore.batch()
        val visitId = openVisit?.id ?: patientRef.collection("visits").document().id
        if (openVisit == null) {
            val visitRef = patientRef.collection("visits").document(visitId)
            batch.set(visitRef, mapOf(
                "id" to visitId, "patientId" to patientId, "status" to VisitStatus.OPEN.name,
                "startedAt" to now, "startedBy" to doctorUid, "doctorId" to doctorUid,
                "nextStep" to NextStep.NONE.name, "source" to "MANUAL", "updatedAt" to now,
                "updatedBy" to doctorUid, "schemaVersion" to 1
            ))
        }
        val sessionId = if (needsSession) {
            val sessionRef = patientRef.collection("sessions").document()
            val newSessionId = sessionRef.id
            batch.set(sessionRef, mapOf(
                "id" to newSessionId, "patientId" to patientId, "procedureId" to procedure.id,
                "visitId" to visitId, "sessionNo" to ((lastSession?.sessionNo ?: 0) + 1),
                "status" to SessionStatus.DRAFT.name, "sessionDate" to now, "doctorId" to doctorUid,
                "createdAt" to now, "createdBy" to doctorUid, "updatedAt" to now,
                "updatedBy" to doctorUid, "schemaVersion" to 1
            ))
            newSessionId
        } else lastSession?.id
        batch.commit().addOnFailureListener { error ->
            if (BuildConfig.DEBUG) _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
        }
        return sessionId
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
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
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
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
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
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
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
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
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

        // 1. Procedure
        val procRef = patientRef.collection("procedures").document(procedure.id)
        val procMap = mutableMapOf<String, Any>()
        procMap["status"] = ProcedureStatus.COMPLETED.name
        procMap["completedAt"] = now
        procMap["completedBy"] = byUid
        procMap["updatedAt"] = now
        procMap["updatedBy"] = byUid
        batch.update(procRef, procMap)

        // 2. Plan item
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

        // 3. Last session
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
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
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
                            if (BuildConfig.DEBUG) {
                                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected("ledger_charge_not_found"))
                            }
                            return@addOnSuccessListener
                        }

                        val (chargeId, chargeAmount) = activeCharge
                        val batch = firestore.batch()
                        val now = System.currentTimeMillis()

                        // 1. Procedure -> CANCELLED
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

                        // 2. Plan Item -> ACCEPTED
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

                        // 3. Ledger REVERSAL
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

                        // 4. Patient balance decrement
                        batch.update(
                            patientRef,
                            mapOf(
                                "balance" to FieldValue.increment(-chargeAmount),
                                "updatedAt" to now
                            )
                        )

                        batch.commit().addOnFailureListener { error ->
                            if (BuildConfig.DEBUG) {
                                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
                            }
                        }
                    }
                    .addOnFailureListener { error ->
                        if (BuildConfig.DEBUG) {
                            _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
                        }
                    }
            }
            .addOnFailureListener { error ->
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
                }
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
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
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
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
        }
    }

    private fun ensureTodayVisit(
        batch: com.google.firebase.firestore.WriteBatch,
        patientRef: com.google.firebase.firestore.DocumentReference,
        byUid: String,
        role: com.aoclinic.app.domain.model.ClinicRole,
        now: Long
    ): String {
        val state = com.aoclinic.app.domain.model.TodayResolver.resolve(
            visits = _visits.value,
            sessions = _sessions.value,
            procedures = _procedures.value,
            now = now,
            zone = java.time.ZoneId.systemDefault()
        )

        if (role == com.aoclinic.app.domain.model.ClinicRole.OWNER || role == com.aoclinic.app.domain.model.ClinicRole.DOCTOR) {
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
        role: com.aoclinic.app.domain.model.ClinicRole
    ) {
        if (role != com.aoclinic.app.domain.model.ClinicRole.OWNER && role != com.aoclinic.app.domain.model.ClinicRole.DOCTOR) return

        val now = System.currentTimeMillis()
        val state = com.aoclinic.app.domain.model.TodayResolver.resolve(
            visits = _visits.value,
            sessions = _sessions.value,
            procedures = _procedures.value,
            now = now,
            zone = java.time.ZoneId.systemDefault()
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
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun saveComplaint(
        clinicId: String,
        patientId: String,
        text: String?,
        byUid: String,
        role: com.aoclinic.app.domain.model.ClinicRole
    ) {
        val now = System.currentTimeMillis()
        val state = com.aoclinic.app.domain.model.TodayResolver.resolve(
            visits = _visits.value,
            sessions = _sessions.value,
            procedures = _procedures.value,
            now = now,
            zone = java.time.ZoneId.systemDefault()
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
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
                }
            }
        } else {
            val batch = firestore.batch()

            if (role == com.aoclinic.app.domain.model.ClinicRole.OWNER || role == com.aoclinic.app.domain.model.ClinicRole.DOCTOR) {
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
                if (BuildConfig.DEBUG) {
                    _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
                }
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
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
        }
    }

    override fun finishStaleDraftAndContinue(
        clinicId: String,
        patientId: String,
        staleDraftSession: Session,
        procedure: Procedure,
        byUid: String,
        role: com.aoclinic.app.domain.model.ClinicRole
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
            if (BuildConfig.DEBUG) {
                _syncEvents.tryEmit(ExecutionSyncEvent.Rejected(error.message))
            }
        }

        return newSessionId
    }
}
