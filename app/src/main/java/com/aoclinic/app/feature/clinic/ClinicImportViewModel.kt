package com.aoclinic.app.feature.clinic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.ImportFailureReason
import com.aoclinic.app.domain.model.ImportPreview
import com.aoclinic.app.domain.model.ImportReport
import com.aoclinic.app.domain.model.ImportResult
import com.aoclinic.app.domain.repository.ClinicImportRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class ClinicImportUiState {
    data object LoadingPreview : ClinicImportUiState()
    data class Preview(val data: ImportPreview) : ClinicImportUiState()
    data object Importing : ClinicImportUiState()
    data class Done(val report: ImportReport) : ClinicImportUiState()
    data class Error(val reason: ImportFailureReason) : ClinicImportUiState()
}

class ClinicImportViewModel(
    private val importRepository: ClinicImportRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ClinicImportUiState>(ClinicImportUiState.LoadingPreview)
    val uiState: StateFlow<ClinicImportUiState> = _uiState.asStateFlow()

    fun loadPreview(clinicId: String) {
        viewModelScope.launch {
            _uiState.update { ClinicImportUiState.LoadingPreview }
            val result = importRepository.preview(clinicId)
            _uiState.update {
                when (result) {
                    is ImportResult.Success -> ClinicImportUiState.Preview(result.data)
                    is ImportResult.Failure -> ClinicImportUiState.Error(result.reason)
                }
            }
        }
    }

    fun importClinic(clinicId: String) {
        if (_uiState.value is ClinicImportUiState.Importing) return
        viewModelScope.launch {
            _uiState.update { ClinicImportUiState.Importing }
            val result = importRepository.importClinic(clinicId)
            _uiState.update {
                when (result) {
                    is ImportResult.Success -> ClinicImportUiState.Done(result.data)
                    is ImportResult.Failure -> ClinicImportUiState.Error(result.reason)
                }
            }
        }
    }
}
