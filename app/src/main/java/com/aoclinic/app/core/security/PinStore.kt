package com.aoclinic.app.core.security

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.pinDataStore: DataStore<Preferences> by preferencesDataStore(name = "aoclinic_pin_store")

data class PinState(
    val hasPin: Boolean,
    val biometricEnabled: Boolean,
    val failedAttempts: Int,
    val lockedUntil: Long
)

sealed class VerifyResult {
    data object Success : VerifyResult()
    data class WrongPin(val attemptsLeft: Int) : VerifyResult()
    data class LockedOut(val remainingSeconds: Int) : VerifyResult()
    data object ResetAndSignedOut : VerifyResult()
}

class PinStore(private val context: Context) {

    private fun saltKey(uid: String) = stringPreferencesKey("pin_salt_$uid")
    private fun hashKey(uid: String) = stringPreferencesKey("pin_hash_$uid")
    private fun bioKey(uid: String) = stringPreferencesKey("pin_bio_$uid")
    private fun failKey(uid: String) = stringPreferencesKey("pin_fails_$uid")
    private fun lockKey(uid: String) = stringPreferencesKey("pin_locked_until_$uid")

    suspend fun hasPin(uid: String): Boolean {
        val prefs = context.pinDataStore.data.first()
        val encHash = prefs[hashKey(uid)] ?: ""
        return PinEncrypter.decrypt(encHash).isNotEmpty()
    }

    suspend fun state(uid: String): PinState {
        val prefs = context.pinDataStore.data.first()
        val encHash = prefs[hashKey(uid)] ?: ""
        val hasPin = PinEncrypter.decrypt(encHash).isNotEmpty()

        val encBio = prefs[bioKey(uid)] ?: ""
        val bioStr = PinEncrypter.decrypt(encBio)
        val biometricEnabled = bioStr == "true"

        val encFails = prefs[failKey(uid)] ?: ""
        val failsStr = PinEncrypter.decrypt(encFails)
        val failedAttempts = failsStr.toIntOrNull() ?: 0

        val encLocked = prefs[lockKey(uid)] ?: ""
        val lockedStr = PinEncrypter.decrypt(encLocked)
        val lockedUntil = lockedStr.toLongOrNull() ?: 0L

        return PinState(
            hasPin = hasPin,
            biometricEnabled = biometricEnabled,
            failedAttempts = failedAttempts,
            lockedUntil = lockedUntil
        )
    }

    suspend fun setPin(uid: String, pin: String, biometricEnabled: Boolean) {
        val saltBytes = PinHasher.generateSalt()
        val hashBytes = PinHasher.hashPin(pin.toCharArray(), saltBytes)

        val saltB64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(hashBytes, Base64.NO_WRAP)

        val encSalt = PinEncrypter.encrypt(saltB64)
        val encHash = PinEncrypter.encrypt(hashB64)
        val encBio = PinEncrypter.encrypt(biometricEnabled.toString())
        val encFails = PinEncrypter.encrypt("0")
        val encLocked = PinEncrypter.encrypt("0")

        context.pinDataStore.edit { prefs ->
            prefs[saltKey(uid)] = encSalt
            prefs[hashKey(uid)] = encHash
            prefs[bioKey(uid)] = encBio
            prefs[failKey(uid)] = encFails
            prefs[lockKey(uid)] = encLocked
        }
    }

    suspend fun verify(uid: String, pin: String): VerifyResult {
        val currentState = state(uid)
        val now = System.currentTimeMillis()

        if (currentState.lockedUntil > now) {
            val remainingSeconds = (((currentState.lockedUntil - now) / 1000) + 1).toInt()
            return VerifyResult.LockedOut(remainingSeconds)
        }

        val prefs = context.pinDataStore.data.first()
        val encSalt = prefs[saltKey(uid)] ?: ""
        val encHash = prefs[hashKey(uid)] ?: ""

        val saltB64 = PinEncrypter.decrypt(encSalt)
        val hashB64 = PinEncrypter.decrypt(encHash)

        if (saltB64.isEmpty() || hashB64.isEmpty()) {
            return VerifyResult.WrongPin(attemptsLeft = 0)
        }

        val saltBytes = Base64.decode(saltB64, Base64.NO_WRAP)
        val expectedHashBytes = Base64.decode(hashB64, Base64.NO_WRAP)

        val actualHashBytes = PinHasher.hashPin(pin.toCharArray(), saltBytes)

        val isCorrect = PinHasher.constantTimeEquals(actualHashBytes, expectedHashBytes)

        if (isCorrect) {
            resetFailures(uid)
            return VerifyResult.Success
        } else {
            val newFailCount = currentState.failedAttempts + 1
            if (newFailCount >= 10) {
                clear(uid)
                return VerifyResult.ResetAndSignedOut
            }

            val lockoutSeconds = PinPolicy.calculateLockoutSeconds(newFailCount)
            val newLockedUntil = if (lockoutSeconds > 0) now + (lockoutSeconds * 1000L) else 0L

            saveFailures(uid, newFailCount, newLockedUntil)

            return if (lockoutSeconds > 0) {
                VerifyResult.LockedOut(lockoutSeconds)
            } else {
                val attemptsLeft = 10 - newFailCount
                VerifyResult.WrongPin(attemptsLeft)
            }
        }
    }

    private suspend fun saveFailures(uid: String, fails: Int, lockedUntil: Long) {
        val encFails = PinEncrypter.encrypt(fails.toString())
        val encLocked = PinEncrypter.encrypt(lockedUntil.toString())
        context.pinDataStore.edit { prefs ->
            prefs[failKey(uid)] = encFails
            prefs[lockKey(uid)] = encLocked
        }
    }

    suspend fun resetFailures(uid: String) {
        val encFails = PinEncrypter.encrypt("0")
        val encLocked = PinEncrypter.encrypt("0")
        context.pinDataStore.edit { prefs ->
            prefs[failKey(uid)] = encFails
            prefs[lockKey(uid)] = encLocked
        }
    }

    suspend fun clear(uid: String) {
        context.pinDataStore.edit { prefs ->
            prefs.remove(saltKey(uid))
            prefs.remove(hashKey(uid))
            prefs.remove(bioKey(uid))
            prefs.remove(failKey(uid))
            prefs.remove(lockKey(uid))
        }
    }
}
