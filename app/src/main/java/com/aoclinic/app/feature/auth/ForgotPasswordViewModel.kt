package com.aoclinic.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.AuthFailureReason
import com.aoclinic.app.domain.model.AuthResult
import com.aoclinic.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ForgotPasswordUiState(
    val isLoading: Boolean = false,
    val resetEmailSent: Boolean = false,
    val errorReason: AuthFailureReason? = null
)

class ForgotPasswordViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun clearError() {
        _uiState.update { it.copy(errorReason = null) }
    }

    fun sendPasswordReset(email: String) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorReason = null, resetEmailSent = false) }
            val result = repository.sendPasswordReset(email.trim())
            _uiState.update { state ->
                when (result) {
                    is AuthResult.Success -> state.copy(isLoading = false, resetEmailSent = true, errorReason = null)
                    is AuthResult.Failure -> state.copy(isLoading = false, resetEmailSent = false, errorReason = result.reason)
                }
            }
        }
    }
}
