package com.aoclinic.app.feature.chart

import androidx.lifecycle.ViewModel
import com.aoclinic.app.domain.model.Finding
import com.aoclinic.app.domain.model.FindingCatalog
import com.aoclinic.app.domain.model.NewFinding
import com.aoclinic.app.domain.model.Surface
import com.aoclinic.app.domain.model.SurfaceState
import com.aoclinic.app.domain.model.ToothDentitionRules
import com.aoclinic.app.domain.model.ToothSelectionState
import com.aoclinic.app.domain.model.ToothState
import com.aoclinic.app.domain.model.ToothVisual
import com.aoclinic.app.domain.model.TreatmentState
import com.aoclinic.app.domain.repository.FindingRepository
import com.aoclinic.app.domain.repository.FindingSyncEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted

enum class ChartViewMode {
    UPPER,
    LOWER,
    BOTH
}

class ToothChartViewModel(
    val findingRepository: FindingRepository
) : ViewModel() {

    private val _selectionState = MutableStateFlow(ToothSelectionState())
    val selectionState: StateFlow<ToothSelectionState> = _selectionState.asStateFlow()

    private val _viewMode = MutableStateFlow(ChartViewMode.UPPER)
    val viewMode: StateFlow<ChartViewMode> = _viewMode.asStateFlow()

    private val _keepPrimary = MutableStateFlow(false)
    val keepPrimary: StateFlow<Boolean> = _keepPrimary.asStateFlow()

    private val _userOverrides = MutableStateFlow<Set<Int>>(emptySet())
    val userOverrides: StateFlow<Set<Int>> = _userOverrides.asStateFlow()

    private val _demoVisuals = MutableStateFlow<Map<Int, ToothVisual>>(emptyMap())
    val demoVisuals: StateFlow<Map<Int, ToothVisual>> = _demoVisuals.asStateFlow()

    val rawFindings: StateFlow<List<Finding>> = findingRepository.findings
    val syncEvents: SharedFlow<FindingSyncEvent> = findingRepository.syncEvents

    val visuals: StateFlow<Map<Int, ToothVisual>> = combine(rawFindings, _demoVisuals) { findings, demo ->
        val realMap = FindingCatalog.deriveToothVisuals(findings)
        val result = demo.toMutableMap()
        result.putAll(realMap)
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubsubscribedOrRetain(), emptyMap())

    val effectiveOverrides: StateFlow<Set<Int>> = combine(_userOverrides, rawFindings) { overrides, findings ->
        overrides + FindingCatalog.deriveRecordedPresent(findings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubsubscribedOrRetain(), emptySet())

    fun initForPatient(clinicId: String, patientId: String, ageYears: Int) {
        findingRepository.observePatient(clinicId, patientId)
        if (ToothDentitionRules.primaryOnly(ageYears)) {
            _viewMode.value = ChartViewMode.BOTH
        }
    }

    override fun onCleared() {
        super.onCleared()
        findingRepository.stopObserving()
    }

    fun onSelectionChange(state: ToothSelectionState) {
        _selectionState.value = state
    }

    fun onViewChange(mode: ChartViewMode) {
        _viewMode.value = mode
    }

    fun onKeepPrimaryChange(keep: Boolean) {
        _keepPrimary.value = keep
    }

    fun onOverridesChange(newOverrides: Set<Int>) {
        _userOverrides.value = newOverrides
    }

    fun addFindings(clinicId: String, patientId: String, requests: List<NewFinding>, byUid: String) {
        findingRepository.addFindings(clinicId, patientId, requests, byUid)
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

// SharingStarted extension to retain state across rotation without immediate disposal
private fun SharingStarted.Companion.WhileSubsubscribedOrRetain(): SharingStarted =
    SharingStarted.WhileSubscribed(5000)
