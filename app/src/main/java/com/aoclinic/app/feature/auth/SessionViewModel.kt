package com.aoclinic.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.AuthSession
import com.aoclinic.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class SessionViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    val sessionState: Flow<AuthSession?> = repository.sessionState

    val currentSession: AuthSession?
        get() = repository.currentSession

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
        }
    }
}
