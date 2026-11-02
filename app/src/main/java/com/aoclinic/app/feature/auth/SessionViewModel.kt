package com.aoclinic.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.AuthFailureReason
import com.aoclinic.app.domain.model.AuthSession
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicResolution
import com.aoclinic.app.domain.model.MemberStatus
import com.aoclinic.app.domain.repository.AuthRepository
import com.aoclinic.app.domain.repository.MembershipRepository
import com.aoclinic.app.domain.security.CleanerResult
import com.aoclinic.app.domain.security.SessionCleaner
import com.aoclinic.app.domain.security.SignOutReason
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class GateState {
    data object Loading : GateState()
    data object SignedOut : GateState()
    data object NeedsVerification : GateState()
    data object ResolvingClinic : GateState()
    data class ClinicReady(val member: ClinicMember) : GateState()
    data class Suspended(val member: ClinicMember) : GateState()
    data class ImportAvailable(val legacyClinicId: String) : GateState()
    data object WaitingForOwner : GateState()
    data object NoClinic : GateState()
    data class ClinicError(val reason: AuthFailureReason) : GateState()
}

class SessionViewModel(
    private val authRepository: AuthRepository,
    private val membershipRepository: MembershipRepository,
    private val sessionCleaner: SessionCleaner
) : ViewModel() {

    val sessionState: Flow<AuthSession?> = authRepository.sessionState

    val currentSession: AuthSession?
        get() = authRepository.currentSession

    private val refreshTrigger = MutableStateFlow(0)
    private var hasTriggeredSuspendedWipe = false

    @OptIn(ExperimentalCoroutinesApi::class)
    val gateState: StateFlow<GateState> = authRepository.sessionState
        .flatMapLatest { session ->
            refreshTrigger.flatMapLatest {
                flow {
                    hasTriggeredSuspendedWipe = false
                    if (session == null) {
                        emit(GateState.SignedOut)
                    } else if (!session.isEmailVerified) {
                        emit(GateState.NeedsVerification)
                    } else {
                        emit(GateState.ResolvingClinic)
                        when (val res = membershipRepository.resolve(session.uid)) {
                            is ClinicResolution.Ready -> {
                                emit(GateState.ClinicReady(res.member))
                                membershipRepository.observeMember(res.member.clinicId, res.member.uid)
                                    .collect { updatedMember ->
                                        if (updatedMember == null) {
                                            emit(GateState.NoClinic)
                                        } else if (updatedMember.status == MemberStatus.SUSPENDED) {
                                            emit(GateState.Suspended(updatedMember))
                                            triggerSuspendedWipeOnce()
                                        } else {
                                            emit(GateState.ClinicReady(updatedMember))
                                        }
                                    }
                            }
                            is ClinicResolution.Suspended -> {
                                emit(GateState.Suspended(res.member))
                                triggerSuspendedWipeOnce()
                            }
                            is ClinicResolution.ImportAvailable -> emit(GateState.ImportAvailable(res.legacyClinicId))
                            is ClinicResolution.WaitingForOwner -> emit(GateState.WaitingForOwner)
                            is ClinicResolution.NoClinic -> emit(GateState.NoClinic)
                            is ClinicResolution.Failure -> emit(GateState.ClinicError(res.reason))
                        }
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GateState.Loading
        )

    private fun triggerSuspendedWipeOnce() {
        if (!hasTriggeredSuspendedWipe) {
            hasTriggeredSuspendedWipe = true
            viewModelScope.launch {
                sessionCleaner.signOutAndWipe(SignOutReason.Suspended, force = true)
            }
        }
    }

    fun refresh() {
        refreshTrigger.value += 1
    }

    fun signOutWithCleaner(
        reason: SignOutReason = SignOutReason.Explicit,
        force: Boolean = false,
        onNeedsConfirmation: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = sessionCleaner.signOutAndWipe(reason, force)
            if (result == CleanerResult.NeedsConfirmation) {
                onNeedsConfirmation()
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }
}
