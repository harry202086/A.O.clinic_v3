package com.aoclinic.app.data.repository

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.aoclinic.app.R
import com.aoclinic.app.domain.model.AuthFailureReason
import com.aoclinic.app.domain.model.AuthResult
import com.aoclinic.app.domain.repository.AuthRepository
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthRepositoryImpl(
    private val auth: FirebaseAuth,
    private val appContext: Context
) : AuthRepository {

    override val authState: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }

    override val currentUser: FirebaseUser?
        get() = auth.currentUser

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
            AuthResult.Success
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        return try {
            auth.sendPasswordResetEmail(email).await()
            AuthResult.Success
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    override suspend fun resendVerificationEmail(): AuthResult {
        return try {
            auth.currentUser?.sendEmailVerification()?.await()
            AuthResult.Success
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    override suspend fun reloadUser(): AuthResult {
        return try {
            auth.currentUser?.reload()?.await()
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
            AuthResult.Success
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    override suspend fun signInWithGoogle(activityContext: Context): AuthResult {
        return try {
            val webClientId = activityContext.getString(R.string.default_web_client_id)
            val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            val credentialManager = CredentialManager.create(activityContext)
            val result = credentialManager.getCredential(activityContext, request)
            val credential = result.credential
            if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                auth.signInWithCredential(firebaseCredential).await()
                AuthResult.Success
            } else {
                AuthResult.Failure(AuthFailureReason.Unknown)
            }
        } catch (e: GetCredentialCancellationException) {
            AuthResult.Failure(AuthFailureReason.Cancelled)
        } catch (e: Exception) {
            AuthResult.Failure(mapException(e))
        }
    }

    private fun mapException(e: Exception): AuthFailureReason {
        return when (e) {
            is FirebaseAuthInvalidUserException,
            is FirebaseAuthInvalidCredentialsException -> AuthFailureReason.InvalidCredentials
            is FirebaseAuthUserCollisionException -> AuthFailureReason.EmailAlreadyInUse
            is FirebaseAuthWeakPasswordException -> AuthFailureReason.WeakPassword
            is FirebaseAuthRecentLoginRequiredException -> AuthFailureReason.TooManyRequests
            is FirebaseNetworkException -> AuthFailureReason.Network
            is GetCredentialCancellationException -> AuthFailureReason.Cancelled
            else -> {
                if (e.message?.contains("TOO_MANY_ATTEMPTS_TRY_LATER", ignoreCase = true) == true ||
                    e.message?.contains("TOO_MANY_REQUESTS", ignoreCase = true) == true
                ) {
                    AuthFailureReason.TooManyRequests
                } else {
                    AuthFailureReason.Unknown
                }
            }
        }
    }
}
