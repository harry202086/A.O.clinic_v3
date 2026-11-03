package com.aoclinic.app.feature.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.PatientImportFailureReason
import com.aoclinic.app.domain.model.PatientImportPreview
import com.aoclinic.app.domain.model.PatientImportReport
import com.aoclinic.app.domain.model.PatientImportResult
import com.aoclinic.app.domain.repository.PatientImportRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class PatientImportUiState {
    data object LoadingPreview : PatientImportUiState()
    data class PreviewReady(
        val preview: PatientImportPreview,
        val isConfirming: Boolean = false
    ) : PatientImportUiState()

    data class Importing(
        val done: Int,
        val total: Int
    ) : PatientImportUiState()

    data class Finished(
        val report: PatientImportReport
    ) : PatientImportUiState()

    data class Error(
        val reason: PatientImportFailureReason
    ) : PatientImportUiState()
}

class PatientImportViewModel(
    private val repository: PatientImportRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<PatientImportUiState>(PatientImportUiState.LoadingPreview)
    val uiState: StateFlow<PatientImportUiState> = _uiState.asStateFlow()

    fun loadPreview(clinicId: String) {
        viewModelScope.launch {
            _uiState.value = PatientImportUiState.LoadingPreview
            when (val res = repository.preview(clinicId)) {
                is PatientImportResult.Success -> {
                    _uiState.value = PatientImportUiState.PreviewReady(res.data)
                }
                is PatientImportResult.Failure -> {
                    _uiState.value = PatientImportUiState.Error(res.reason)
                }
            }
        }
    }

    fun showConfirmDialog() {
        val current = _uiState.value
        if (current is PatientImportUiState.PreviewReady) {
            _uiState.update { (it as PatientImportUiState.PreviewReady).copy(isConfirming = true) }
        }
    }

    fun dismissConfirmDialog() {
        val current = _uiState.value
        if (current is PatientImportUiState.PreviewReady) {
            _uiState.update { (it as PatientImportUiState.PreviewReady).copy(isConfirming = false) }
        }
    }

    fun startImport(clinicId: String) {
        viewModelScope.launch {
            _uiState.value = PatientImportUiState.Importing(done = 0, total = 0)
            val res = repository.import(
                clinicId = clinicId,
                onProgress = { done, total ->
                    _uiState.value = PatientImportUiState.Importing(done = done, total = total)
                }
            )
            when (res) {
                is PatientImportResult.Success -> {
                    _uiState.value = PatientImportUiState.Finished(res.data)
                }
                is PatientImportResult.Failure -> {
                    _uiState.value = PatientImportUiState.Error(res.reason)
                }
            }
        }
    }
}
