package com.aoclinic.app.domain.repository

import android.content.Context
import com.aoclinic.app.domain.model.AuthResult
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val authState: Flow<FirebaseUser?>
    val currentUser: FirebaseUser?
    suspend fun signInWithEmail(email: String, password: String): AuthResult
    suspend fun signUpWithEmail(email: String, password: String): AuthResult
    suspend fun sendPasswordReset(email: String): AuthResult
    suspend fun resendVerificationEmail(): AuthResult
    suspend fun reloadUser(): AuthResult
    suspend fun signOut(): AuthResult
    suspend fun signInWithGoogle(activityContext: Context): AuthResult
}
