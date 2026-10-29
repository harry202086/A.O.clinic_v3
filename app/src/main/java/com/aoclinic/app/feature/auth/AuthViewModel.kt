package com.aoclinic.app.feature.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.AuthFailureReason
import com.aoclinic.app.domain.model.AuthResult
import com.aoclinic.app.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorReason: AuthFailureReason? = null,
    val resetEmailSent: Boolean = false,
    val verificationSent: Boolean = false,
    val unverifiedNotice: Boolean = false,
    val cooldownSeconds: Int = 0
)

class AuthViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    val authState: Flow<FirebaseUser?> = repository.authState

    val currentUser: FirebaseUser?
        get() = repository.currentUser

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var cooldownJob: Job? = null

    fun clearError() {
        _uiState.update { it.copy(errorReason = null, unverifiedNotice = false) }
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

    fun signUpWithEmail(email: String, password: String, onSuccess: () -> Unit) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorReason = null) }
            val result = repository.signUpWithEmail(email.trim(), password)
            _uiState.update { state ->
                when (result) {
                    is AuthResult.Success -> {
                        startCooldown()
                        onSuccess()
                        state.copy(isLoading = false, errorReason = null, verificationSent = true)
                    }
                    is AuthResult.Failure -> state.copy(isLoading = false, errorReason = result.reason)
                }
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorReason = null, resetEmailSent = false) }
            val result = repository.sendPasswordReset(email.trim())
            _uiState.update { state ->
                when (result) {
                    is AuthResult.Success -> state.copy(isLoading = false, resetEmailSent = true, errorReason = null)
                    is AuthResult.Failure -> state.copy(isLoading = false, resetEmailSent = true, errorReason = null)
                }
            }
        }
    }

    fun resendVerificationEmail() {
        if (_uiState.value.isLoading || _uiState.value.cooldownSeconds > 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorReason = null) }
            val result = repository.resendVerificationEmail()
            _uiState.update { state ->
                when (result) {
                    is AuthResult.Success -> {
                        startCooldown()
                        state.copy(isLoading = false, verificationSent = true, errorReason = null)
                    }
                    is AuthResult.Failure -> state.copy(isLoading = false, errorReason = result.reason)
                }
            }
        }
    }

    fun reloadUser() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorReason = null, unverifiedNotice = false) }
            val result = repository.reloadUser()
            _uiState.update { state ->
                val isVerified = repository.currentUser?.isEmailVerified == true
                state.copy(
                    isLoading = false,
                    unverifiedNotice = !isVerified,
                    errorReason = if (result is AuthResult.Failure) result.reason else null
                )
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { AuthUiState() }
            repository.signOut()
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorReason = null) }
            val result = repository.signInWithGoogle(activityContext)
            _uiState.update { state ->
                when (result) {
                    is AuthResult.Success -> state.copy(isLoading = false, errorReason = null)
                    is AuthResult.Failure -> state.copy(isLoading = false, errorReason = result.reason)
                }
            }
        }
    }

    private fun startCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (s in 60 downTo 1) {
                _uiState.update { it.copy(cooldownSeconds = s) }
                delay(1000)
            }
            _uiState.update { it.copy(cooldownSeconds = 0) }
        }
    }
}
