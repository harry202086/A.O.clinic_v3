package com.aoclinic.app.core.security

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.aoclinic.app.domain.security.SessionCleaner
import com.aoclinic.app.domain.security.SignOutReason
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AppLockState {
    data object NoPin : AppLockState()
    data object Locked : AppLockState()
    data object Unlocked : AppLockState()
}

class AppLockManager(
    private val pinStore: PinStore,
    private val sessionCleaner: SessionCleaner,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main)
) : DefaultLifecycleObserver {

    private val _appLockState = MutableStateFlow<AppLockState>(AppLockState.Locked)
    val appLockState: StateFlow<AppLockState> = _appLockState.asStateFlow()

    private var currentUid: String? = null
    private var backgroundTimestampMs: Long = 0L

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    fun onUserSessionChanged(uid: String?) {
        currentUid = uid
        if (uid.isNullOrEmpty()) {
            _appLockState.value = AppLockState.Locked
        } else {
            scope.launch {
                val hasPin = pinStore.hasPin(uid)
                if (hasPin) {
                    _appLockState.value = AppLockState.Locked
                } else {
                    _appLockState.value = AppLockState.NoPin
                }
            }
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        backgroundTimestampMs = System.currentTimeMillis()
    }

    override fun onStart(owner: LifecycleOwner) {
        val uid = currentUid ?: return
        if (_appLockState.value == AppLockState.Unlocked && backgroundTimestampMs > 0L) {
            val elapsed = System.currentTimeMillis() - backgroundTimestampMs
            if (elapsed >= PinPolicy.AUTO_LOCK_TIMEOUT_MS) {
                _appLockState.value = AppLockState.Locked
            }
        }
    }

    suspend fun createPin(uid: String, pin: String, biometricEnabled: Boolean) {
        pinStore.setPin(uid, pin, biometricEnabled)
        _appLockState.value = AppLockState.Unlocked
    }

    suspend fun unlockWithPin(uid: String, pin: String): VerifyResult {
        val result = pinStore.verify(uid, pin)
        if (result is VerifyResult.Success) {
            _appLockState.value = AppLockState.Unlocked
        } else if (result is VerifyResult.ResetAndSignedOut) {
            scope.launch {
                sessionCleaner.signOutAndWipe(SignOutReason.PinFailed, force = true)
            }
        }
        return result
    }

    fun unlockWithBiometricSuccess() {
        _appLockState.value = AppLockState.Unlocked
    }

    fun lockNow() {
        _appLockState.value = AppLockState.Locked
    }

    suspend fun forgotPin(uid: String, onSignOut: () -> Unit) {
        pinStore.clear(uid)
        _appLockState.value = AppLockState.Locked
        scope.launch {
            sessionCleaner.signOutAndWipe(SignOutReason.ForgotPin, force = true)
        }
    }
}
