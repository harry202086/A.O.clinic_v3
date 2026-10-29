package com.aoclinic.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.AuthFailureReason
import com.aoclinic.app.domain.model.AuthResult
import com.aoclinic.app.domain.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VerifyEmailUiState(
    val isLoading: Boolean = false,
    val unverifiedNotice: Boolean = false,
    val verificationSent: Boolean = false,
    val cooldownSeconds: Int = 0,
    val errorReason: AuthFailureReason? = null
)

class VerifyEmailViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VerifyEmailUiState())
    val uiState: StateFlow<VerifyEmailUiState> = _uiState.asStateFlow()

    private var cooldownJob: Job? = null

    init {
        checkAndStartCooldown()
    }

    fun clearError() {
        _uiState.update { it.copy(errorReason = null, unverifiedNotice = false) }
    }

    fun reloadUser() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorReason = null, unverifiedNotice = false) }
            val result = repository.reloadUser()
            _uiState.update { state ->
                val isVerified = repository.currentSession?.isEmailVerified == true
                state.copy(
                    isLoading = false,
                    unverifiedNotice = !isVerified,
                    errorReason = if (result is AuthResult.Failure) result.reason else null
                )
            }
        }
    }

    fun resendVerificationEmail() {
        if (_uiState.value.isLoading || _uiState.value.cooldownSeconds > 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorReason = null) }
            val result = repository.resendVerificationEmail()
            var startTimer = false
            _uiState.update { state ->
                when (result) {
                    is AuthResult.Success -> {
                        startTimer = true
                        state.copy(isLoading = false, verificationSent = true, errorReason = null)
                    }
                    is AuthResult.Failure -> state.copy(isLoading = false, errorReason = result.reason)
                }
            }
            if (startTimer) {
                checkAndStartCooldown()
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { VerifyEmailUiState() }
            repository.signOut()
        }
    }

    private fun checkAndStartCooldown() {
        val lastSent = repository.lastVerificationEmailSentTimestamp
        if (lastSent > 0L) {
            val elapsedSeconds = ((System.currentTimeMillis() - lastSent) / 1000).toInt()
            val remaining = 60 - elapsedSeconds
            if (remaining > 0) {
                startCooldown(remaining)
            }
        }
    }

    private fun startCooldown(initialSeconds: Int) {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (s in initialSeconds downTo 1) {
                _uiState.update { it.copy(cooldownSeconds = s) }
                delay(1000)
            }
            _uiState.update { it.copy(cooldownSeconds = 0) }
        }
    }
}
