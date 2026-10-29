package com.aoclinic.app.feature.auth

import android.app.Activity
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

data class LoginUiState(
    val isLoading: Boolean = false,
    val errorReason: AuthFailureReason? = null
)

class LoginViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun clearError() {
        _uiState.update { it.copy(errorReason = null) }
    }

    fun signInWithEmail(email: String, password: String) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorReason = null) }
            val result = repository.signInWithEmail(email.trim(), password)
            _uiState.update { state ->
                when (result) {
                    is AuthResult.Success -> state.copy(isLoading = false, errorReason = null)
                    is AuthResult.Failure -> state.copy(isLoading = false, errorReason = result.reason)
                }
            }
        }
    }

    fun signInWithGoogle(activity: Activity) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorReason = null) }
            val result = repository.signInWithGoogle(activity)
            _uiState.update { state ->
                when (result) {
                    is AuthResult.Success -> state.copy(isLoading = false, errorReason = null)
                    is AuthResult.Failure -> state.copy(isLoading = false, errorReason = result.reason)
                }
            }
        }
    }
}
