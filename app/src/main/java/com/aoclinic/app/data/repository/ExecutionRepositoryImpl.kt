package com.aoclinic.app.data.repository

import com.aoclinic.app.BuildConfig
import com.aoclinic.app.domain.model.FindingScope
import com.aoclinic.app.domain.model.NextStep
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.PlanItemStatus
import com.aoclinic.app.domain.model.PriceSource
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureStatus
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.SessionStatus
import com.aoclinic.app.domain.model.StartResult
import com.aoclinic.app.domain.model.StartRules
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
        doctorUid: String
    ): String? {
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
        doctorUid: String
    ): List<String> {
        if (drafts.isEmpty()) return emptyList()

        val patientRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)

        val createdProcIds = mutableListOf<String>()

        for (draft in drafts) {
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
            val procId = startProcedureFromPlanItem(clinicId, patientId, createdItem, doctorUid)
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

        val batch = firestore.batch()
        val now = System.currentTimeMillis()

        // 1. Procedure -> CANCELLED
        val procRef = patientRef.collection("procedures").document(procedure.id)
        val procMap = mutableMapOf<String, Any>()
        procMap["status"] = ProcedureStatus.CANCELLED.name
        procMap["cancelledAt"] = now
        procMap["cancelledBy"] = byUid
        procMap["cancelReason"] = reason.trim().take(500)
        procMap["updatedAt"] = now
        procMap["updatedBy"] = byUid
        batch.update(procRef, procMap)

        // 2. Plan Item -> ACCEPTED
        val itemRef = patientRef.collection("plan_items").document(procedure.planItemId)
        val itemMap = mutableMapOf<String, Any>()
        itemMap["status"] = PlanItemStatus.ACCEPTED.name
        itemMap["statusReason"] = reason.trim().take(500)
        itemMap["statusAt"] = now
        itemMap["statusBy"] = byUid
        itemMap["updatedAt"] = now
        itemMap["updatedBy"] = byUid
        batch.update(itemRef, itemMap)

        batch.commit().addOnFailureListener { error ->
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
        val docRef = firestore
            .collection("clinics_v3")
            .document(clinicId)
            .collection("patients")
            .document(patientId)
            .collection("visits")
            .document(visit.id)

        val now = System.currentTimeMillis()
        val map = mutableMapOf<String, Any>()
        map["status"] = VisitStatus.CLOSED.name
        map["closedAt"] = now
        map["closedBy"] = byUid
        map["nextStep"] = nextStep.name
        map["updatedAt"] = now
        map["updatedBy"] = byUid

        val trimmed = note?.trim()?.take(300)
        if (!trimmed.isNullOrBlank()) {
            map["nextStepNote"] = trimmed
        } else {
            map["nextStepNote"] = FieldValue.delete()
        }

        docRef.update(map).addOnFailureListener { error ->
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
}
