package com.aoclinic.app.domain.repository

import android.app.Activity
import com.aoclinic.app.domain.model.AuthResult
import com.aoclinic.app.domain.model.AuthSession
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val sessionState: Flow<AuthSession?>
    val currentSession: AuthSession?
    val lastVerificationEmailSentTimestamp: Long
    suspend fun signInWithEmail(email: String, password: String): AuthResult
    suspend fun signUpWithEmail(email: String, password: String): AuthResult
    suspend fun sendPasswordReset(email: String): AuthResult
    suspend fun resendVerificationEmail(): AuthResult
    suspend fun reloadUser(): AuthResult
    suspend fun signOut(): AuthResult
    suspend fun signInWithGoogle(activity: Activity): AuthResult
}
