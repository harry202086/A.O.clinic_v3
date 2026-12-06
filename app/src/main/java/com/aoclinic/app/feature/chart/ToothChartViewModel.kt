package com.aoclinic.app.feature.chart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.Finding
import com.aoclinic.app.domain.model.FindingCatalog
import com.aoclinic.app.domain.model.NewFinding
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.PlanItemDraft
import com.aoclinic.app.domain.model.PlanItemStatus
import com.aoclinic.app.domain.model.Surface
import com.aoclinic.app.domain.model.SurfaceState
import com.aoclinic.app.domain.model.ToothDentitionRules
import com.aoclinic.app.domain.model.ToothSelectionState
import com.aoclinic.app.domain.model.ToothState
import com.aoclinic.app.domain.model.ToothVisual
import com.aoclinic.app.domain.model.Treatment
import com.aoclinic.app.domain.model.TreatmentState
import com.aoclinic.app.domain.model.TreatmentPlan
import com.aoclinic.app.domain.repository.FindingRepository
import com.aoclinic.app.domain.repository.FindingSyncEvent
import com.aoclinic.app.domain.repository.PlanRepository
import com.aoclinic.app.domain.repository.PlanSyncEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.update

enum class ChartViewMode {
    UPPER,
    LOWER,
    BOTH
}

class ToothChartViewModel(
    val findingRepository: FindingRepository,
    val planRepository: PlanRepository
) : ViewModel() {

    private val _selectionState = MutableStateFlow(ToothSelectionState())
    val selectionState: StateFlow<ToothSelectionState> = _selectionState.asStateFlow()

    private val _viewMode = MutableStateFlow(ChartViewMode.BOTH)
    val viewMode: StateFlow<ChartViewMode> = _viewMode.asStateFlow()

    private val _keepPrimary = MutableStateFlow(false)
    val keepPrimary: StateFlow<Boolean> = _keepPrimary.asStateFlow()

    private val _userOverrides = MutableStateFlow<Set<Int>>(emptySet())
    val userOverrides: StateFlow<Set<Int>> = _userOverrides.asStateFlow()

    private val _demoVisuals = MutableStateFlow<Map<Int, ToothVisual>>(emptyMap())
    val demoVisuals: StateFlow<Map<Int, ToothVisual>> = _demoVisuals.asStateFlow()

    private val _treatments = MutableStateFlow<List<Treatment>>(emptyList())
    val treatments: StateFlow<List<Treatment>> = _treatments.asStateFlow()

    private val _highlightedTeeth = MutableStateFlow<Set<Int>>(emptySet())
    val highlightedTeeth: StateFlow<Set<Int>> = _highlightedTeeth.asStateFlow()

    val rawFindings: StateFlow<List<Finding>> = findingRepository.findings
    val findingSyncEvents: SharedFlow<FindingSyncEvent> = findingRepository.syncEvents

    val plans: StateFlow<List<TreatmentPlan>> = planRepository.plans
    val planItems: StateFlow<List<PlanItem>> = planRepository.items
    val planSyncEvents: SharedFlow<PlanSyncEvent> = planRepository.syncEvents

    val visuals: StateFlow<Map<Int, ToothVisual>> = combine(rawFindings, planItems, _treatments, _demoVisuals) { findings, items, txs, demo ->
        val findingsMap = FindingCatalog.deriveToothVisuals(findings)
        val planMap = derivePlanTreatmentVisuals(items)
        val allFdis = findingsMap.keys + planMap.keys + txs.flatMap { it.teeth } + demo.keys
        val result = mutableMapOf<Int, ToothVisual>()
        for (fdi in allFdis) {
            val findVis = findingsMap[fdi]
            val planVis = planMap[fdi]
            val demoVis = demo[fdi]

            val state = findVis?.state ?: demoVis?.state ?: ToothState.HEALTHY
            val treatment = planVis?.treatment ?: findVis?.treatment ?: demoVis?.treatment
            val itemCount = planVis?.itemCount ?: 0
            val hasNote = findVis?.hasNote ?: demoVis?.hasNote ?: false
            val surfaces = findVis?.surfaces ?: demoVis?.surfaces ?: emptyMap()

            result[fdi] = ToothVisual(
                fdi = fdi,
                state = state,
                treatment = treatment,
                itemCount = itemCount,
                hasNote = hasNote,
                surfaces = surfaces
            )
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribedOrRetain(), emptyMap())

    val effectiveOverrides: StateFlow<Set<Int>> = combine(_userOverrides, rawFindings) { overrides, findings ->
        overrides + FindingCatalog.deriveRecordedPresent(findings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribedOrRetain(), emptySet())

    fun initForPatient(clinicId: String, patientId: String, ageYears: Int) {
        findingRepository.observePatient(clinicId, patientId)
        planRepository.observePatient(clinicId, patientId)
        _viewMode.value = ChartViewMode.BOTH
    }

    fun setTreatments(list: List<Treatment>) {
        _treatments.value = list
    }

    override fun onCleared() {
        super.onCleared()
        findingRepository.stopObserving()
        planRepository.stopObserving()
    }

    fun onSelectionChange(state: ToothSelectionState) {
        _selectionState.value = state
    }

    fun onViewChange(mode: ChartViewMode) {
        _viewMode.value = ChartViewMode.BOTH
    }

    fun onKeepPrimaryChange(keep: Boolean) {
        _keepPrimary.value = keep
    }

    fun onOverridesChange(newOverrides: Set<Int>) {
        _userOverrides.value = newOverrides
    }

    fun setHighlightedTeeth(teeth: Set<Int>) {
        _highlightedTeeth.value = teeth
    }

    fun clearHighlight() {
        _highlightedTeeth.value = emptySet()
    }

    fun addFindings(clinicId: String, patientId: String, requests: List<NewFinding>, byUid: String, todayVisitId: String? = null): List<Finding> {
        return findingRepository.addFindings(clinicId, patientId, requests, byUid, todayVisitId)
    }

    fun updateNote(clinicId: String, patientId: String, findingId: String, note: String?, byUid: String) {
        findingRepository.updateNote(clinicId, patientId, findingId, note, byUid)
    }

    fun resolveFinding(clinicId: String, patientId: String, findingId: String, reason: String?, byUid: String) {
        findingRepository.resolve(clinicId, patientId, findingId, reason, byUid)
    }

    fun cancelFinding(clinicId: String, patientId: String, findingId: String, byUid: String) {
        findingRepository.cancel(clinicId, patientId, findingId, byUid)
    }

    fun cancelBatchFinding(clinicId: String, patientId: String, findingIds: List<String>, byUid: String) {
        findingRepository.cancelBatch(clinicId, patientId, findingIds, byUid)
    }

    fun setPlanDismissed(clinicId: String, patientId: String, findingId: String, dismissed: Boolean, byUid: String) {
        findingRepository.setPlanDismissed(clinicId, patientId, findingId, dismissed, byUid)
    }

    fun setPlanDismissedBatch(clinicId: String, patientId: String, findingIds: List<String>, dismissed: Boolean, byUid: String) {
        findingIds.forEach { findingId ->
            findingRepository.setPlanDismissed(clinicId, patientId, findingId, dismissed, byUid)
        }
    }

    // Plan methods
    fun addPlanItems(clinicId: String, patientId: String, drafts: List<PlanItemDraft>, byUid: String, planTitle: String) {
        planRepository.addItems(clinicId, patientId, drafts, byUid, planTitle)
    }

    fun setPlanItemStatus(clinicId: String, patientId: String, itemId: String, status: PlanItemStatus, reason: String?, byUid: String) {
        planRepository.setStatus(clinicId, patientId, itemId, status, reason, byUid)
    }

    fun setPlanItemManualPrice(clinicId: String, patientId: String, itemId: String, amount: Double, reason: String, byUid: String) {
        planRepository.setManualPrice(clinicId, patientId, itemId, amount, reason, byUid)
    }

    fun updatePlanItemNote(clinicId: String, patientId: String, itemId: String, note: String?, byUid: String) {
        planRepository.updateNote(clinicId, patientId, itemId, note, byUid)
    }

    fun setPlanItemStatusBatch(clinicId: String, patientId: String, itemIds: List<String>, status: PlanItemStatus, reason: String?, byUid: String) {
        planRepository.setStatusBatch(clinicId, patientId, itemIds, status, reason, byUid)
    }

    // DEBUG TOOL - demo data, memory only
    fun fillDemoData() {
        val sampleMap = mapOf(
            16 to ToothVisual(16, state = ToothState.CARIES, surfaces = mapOf(Surface.OCCLUSAL_INCISAL to SurfaceState.CARIES)),
            11 to ToothVisual(11, state = ToothState.FILLED, surfaces = mapOf(Surface.MESIAL to SurfaceState.FILLED)),
            26 to ToothVisual(26, state = ToothState.ROOT_CANAL, treatment = TreatmentState.IN_PROGRESS),
            36 to ToothVisual(36, state = ToothState.MISSING),
            46 to ToothVisual(46, state = ToothState.IMPLANT, treatment = TreatmentState.COMPLETED),
            18 to ToothVisual(18, state = ToothState.IMPACTED),
            24 to ToothVisual(24, state = ToothState.FRACTURED, hasNote = true),
            54 to ToothVisual(54, state = ToothState.CARIES, surfaces = mapOf(Surface.OCCLUSAL_INCISAL to SurfaceState.CARIES)),
            65 to ToothVisual(65, state = ToothState.FILLED, surfaces = mapOf(Surface.DISTAL to SurfaceState.FILLED)),
            74 to ToothVisual(74, state = ToothState.MISSING),
            83 to ToothVisual(83, state = ToothState.ROOT_CANAL),
            52 to ToothVisual(52, state = ToothState.FILLED, surfaces = mapOf(Surface.MESIAL to SurfaceState.FILLED))
        )
        _demoVisuals.value = sampleMap
    }

    fun clearDemoData() {
        _demoVisuals.value = emptyMap()
    }
}

private fun derivePlanTreatmentVisuals(items: List<PlanItem>): Map<Int, ToothVisual> {
    val validItems = items.filter {
        it.status != PlanItemStatus.CANCELLED && it.status != PlanItemStatus.DECLINED && it.teeth.isNotEmpty()
    }
    if (validItems.isEmpty()) return emptyMap()

    val toothMap = mutableMapOf<Int, MutableList<PlanItem>>()
    validItems.forEach { item ->
        item.teeth.forEach { fdi ->
            toothMap.getOrPut(fdi) { mutableListOf() }.add(item)
        }
    }

    val result = mutableMapOf<Int, ToothVisual>()
    toothMap.forEach { (fdi, toothItems) ->
        val statuses = toothItems.map { it.status }
        val treatmentState = when {
            PlanItemStatus.IN_PROGRESS in statuses -> TreatmentState.IN_PROGRESS
            PlanItemStatus.ACCEPTED in statuses -> TreatmentState.ACCEPTED
            PlanItemStatus.PROPOSED in statuses || PlanItemStatus.DEFERRED in statuses -> TreatmentState.PLANNED
            PlanItemStatus.COMPLETED in statuses -> TreatmentState.COMPLETED
            else -> null
        }
        result[fdi] = ToothVisual(
            fdi = fdi,
            treatment = treatmentState,
            itemCount = toothItems.size
        )
    }
    return result
}

private fun SharingStarted.Companion.WhileSubscribedOrRetain(): SharingStarted =
    SharingStarted.WhileSubscribed(5000)
