package com.aoclinic.app.feature.chart

import androidx.lifecycle.ViewModel
import com.aoclinic.app.domain.model.Surface
import com.aoclinic.app.domain.model.SurfaceState
import com.aoclinic.app.domain.model.ToothSelectionState
import com.aoclinic.app.domain.model.ToothState
import com.aoclinic.app.domain.model.ToothVisual
import com.aoclinic.app.domain.model.TreatmentState
import com.aoclinic.app.domain.model.ToothDentitionRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ChartViewMode {
    UPPER,
    LOWER,
    BOTH
}

class ToothChartViewModel : ViewModel() {

    private val _selectionState = MutableStateFlow(ToothSelectionState())
    val selectionState: StateFlow<ToothSelectionState> = _selectionState.asStateFlow()

    private val _viewMode = MutableStateFlow(ChartViewMode.UPPER)
    val viewMode: StateFlow<ChartViewMode> = _viewMode.asStateFlow()

    private val _keepPrimary = MutableStateFlow(false)
    val keepPrimary: StateFlow<Boolean> = _keepPrimary.asStateFlow()

    private val _overrides = MutableStateFlow<Set<Int>>(emptySet())
    val overrides: StateFlow<Set<Int>> = _overrides.asStateFlow()

    private val _demoVisuals = MutableStateFlow<Map<Int, ToothVisual>>(emptyMap())
    val demoVisuals: StateFlow<Map<Int, ToothVisual>> = _demoVisuals.asStateFlow()

    fun initForAge(ageYears: Int) {
        if (ToothDentitionRules.primaryOnly(ageYears)) {
            _viewMode.value = ChartViewMode.BOTH
        }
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
        _overrides.value = newOverrides
    }

    fun toggleOverride(fdi: Int) {
        _overrides.update { current ->
            if (fdi in current) current - fdi else current + fdi
        }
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
            // Primary teeth demo states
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
