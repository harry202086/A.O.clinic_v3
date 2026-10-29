package com.aoclinic.app.data.repository

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.aoclinic.app.R
import com.aoclinic.app.domain.model.AuthFailureReason
import com.aoclinic.app.domain.model.AuthResult
import com.aoclinic.app.domain.model.AuthSession
import com.aoclinic.app.domain.repository.AuthRepository
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await

class AuthRepositoryImpl(
    private val auth: FirebaseAuth,
    private val appContext: Context
) : AuthRepository {

    private val refreshTrigger = MutableStateFlow(0)

    override var lastVerificationEmailSentTimestamp: Long = 0L
        private set

    override val sessionState: Flow<AuthSession?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { _ ->
            trySend(Unit)
        }
        auth.addAuthStateListener(listener)
        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }.combine(refreshTrigger) { _, _ ->
        auth.currentUser?.toAuthSession()
    }

    override val currentSession: AuthSession?
        get() = auth.currentUser?.toAuthSession()

    private fun FirebaseUser.toAuthSession(): AuthSession {
        val isGoogleUser = providerData.any { it.providerId == "google.com" }
        return AuthSession(
            uid = uid,
            email = email,
            isEmailVerified = isEmailVerified || isGoogleUser
        )
    }

    override suspend fun signInWithEmail(email: String, password: String): AuthResult {
        return try {
            auth.signInWithEmailAndPassword(email, password).await()
            AuthResult.Success
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    override suspend fun signUpWithEmail(email: String, password: String): AuthResult {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            result.user?.sendEmailVerification()?.await()
            lastVerificationEmailSentTimestamp = System.currentTimeMillis()
            refreshTrigger.value += 1
            AuthResult.Success
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        return try {
            auth.sendPasswordResetEmail(email).await()
            AuthResult.Success
        } catch (e: FirebaseAuthInvalidUserException) {
            if (e.errorCode == "ERROR_USER_DISABLED") {
                AuthResult.Failure(AuthFailureReason.AccountDisabled)
            } else {
                AuthResult.Success
            }
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    override suspend fun resendVerificationEmail(): AuthResult {
        return try {
            auth.currentUser?.sendEmailVerification()?.await()
            lastVerificationEmailSentTimestamp = System.currentTimeMillis()
            AuthResult.Success
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    override suspend fun reloadUser(): AuthResult {
        return try {
            val user = auth.currentUser
            user?.reload()?.await()
            user?.getIdToken(true)?.await()
            refreshTrigger.value += 1
            AuthResult.Success
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    override suspend fun signOut(): AuthResult {
        return try {
            auth.signOut()
            val credentialManager = CredentialManager.create(appContext)
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
            refreshTrigger.value += 1
            AuthResult.Success
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    override suspend fun signInWithGoogle(activity: Activity): AuthResult {
        return try {
            val webClientId = activity.getString(R.string.default_web_client_id)
            val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                auth.signInWithCredential(firebaseCredential).await()
                AuthResult.Success
            } else {
                AuthResult.Failure(AuthFailureReason.Unknown)
            }
        } catch (e: NoCredentialException) {
            AuthResult.Failure(AuthFailureReason.NoGoogleAccount)
        } catch (e: GetCredentialCancellationException) {
            AuthResult.Failure(AuthFailureReason.Cancelled)
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    private fun mapException(e: Exception): AuthFailureReason {
        return when (e) {
            is FirebaseAuthInvalidUserException -> {
                if (e.errorCode == "ERROR_USER_DISABLED") {
                    AuthFailureReason.AccountDisabled
                } else {
                    AuthFailureReason.InvalidCredentials
                }
            }
            is FirebaseAuthInvalidCredentialsException -> AuthFailureReason.InvalidCredentials
            is FirebaseAuthUserCollisionException -> AuthFailureReason.EmailAlreadyInUse
            is FirebaseAuthWeakPasswordException -> AuthFailureReason.WeakPassword
            is FirebaseNetworkException -> AuthFailureReason.Network
            is NoCredentialException -> AuthFailureReason.NoGoogleAccount
            is GetCredentialCancellationException -> AuthFailureReason.Cancelled
            is FirebaseAuthException -> {
                when (e.errorCode) {
                    "ERROR_USER_DISABLED" -> AuthFailureReason.AccountDisabled
                    "ERROR_TOO_MANY_REQUESTS", "ERROR_TOO_MANY_ATTEMPTS_TRY_LATER" -> AuthFailureReason.TooManyRequests
                    else -> AuthFailureReason.Unknown
                }
            }
            else -> {
                val msg = e.message
                if (msg?.contains("TOO_MANY_ATTEMPTS_TRY_LATER", ignoreCase = true) == true ||
                    msg?.contains("TOO_MANY_REQUESTS", ignoreCase = true) == true
                ) {
                    AuthFailureReason.TooManyRequests
                } else {
                    AuthFailureReason.Unknown
                }
            }
        }
    }
}
