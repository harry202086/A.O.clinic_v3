package com.aoclinic.app.feature.chart

import androidx.lifecycle.ViewModel
import com.aoclinic.app.domain.model.Surface
import com.aoclinic.app.domain.model.SurfaceState
import com.aoclinic.app.domain.model.ToothDentition
import com.aoclinic.app.domain.model.ToothSelectionState
import com.aoclinic.app.domain.model.ToothState
import com.aoclinic.app.domain.model.ToothVisual
import com.aoclinic.app.domain.model.TreatmentState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ToothChartViewModel : ViewModel() {

    private val _selectionState = MutableStateFlow(ToothSelectionState())
    val selectionState: StateFlow<ToothSelectionState> = _selectionState.asStateFlow()

    private val _viewMode = MutableStateFlow(ChartViewMode.QUADRANTS)
    val viewMode: StateFlow<ChartViewMode> = _viewMode.asStateFlow()

    private val _dentitionMode = MutableStateFlow(ToothDentition.PERMANENT)
    val dentitionMode: StateFlow<ToothDentition> = _dentitionMode.asStateFlow()

    private val _demoVisuals = MutableStateFlow<Map<Int, ToothVisual>>(emptyMap())
    val demoVisuals: StateFlow<Map<Int, ToothVisual>> = _demoVisuals.asStateFlow()

    fun initDentitionForAge(ageYears: Int) {
        val mode = when {
            ageYears < 6 -> ToothDentition.PRIMARY
            else -> ToothDentition.PERMANENT
        }
        _dentitionMode.value = mode
    }

    fun onSelectionChange(state: ToothSelectionState) {
        _selectionState.value = state
    }

    fun onViewModeChange(mode: ChartViewMode) {
        _viewMode.value = mode
    }

    fun onDentitionModeChange(mode: ToothDentition) {
        _dentitionMode.value = mode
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
            24 to ToothVisual(24, state = ToothState.FRACTURED, hasNote = true)
        )
        _demoVisuals.value = sampleMap
    }

    fun clearDemoData() {
        _demoVisuals.value = emptyMap()
    }
}
