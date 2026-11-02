package com.aoclinic.app.data.security

import android.content.Context
import com.aoclinic.app.core.util.AppRestarter
import com.aoclinic.app.domain.repository.AuthRepository
import com.aoclinic.app.domain.security.CleanerResult
import com.aoclinic.app.domain.security.SessionCleaner
import com.aoclinic.app.domain.security.SignOutReason
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class SessionCleanerImpl(
    private val context: Context,
    private val authRepository: AuthRepository,
    private val appRestarter: AppRestarter
) : SessionCleaner {

    override suspend fun signOutAndWipe(reason: SignOutReason, force: Boolean): CleanerResult = withContext(Dispatchers.IO) {
        if (reason == SignOutReason.Explicit && !force) {
            val pendingTask = FirebaseFirestore.getInstance().waitForPendingWrites()
            val completed = withTimeoutOrNull(8000L) {
                try {
                    pendingTask.await()
                    true
                } catch (e: Exception) {
                    false
                }
            }
            if (completed != true) {
                return@withContext CleanerResult.NeedsConfirmation
            }
        } else {
            val pendingTask = FirebaseFirestore.getInstance().waitForPendingWrites()
            withTimeoutOrNull(3000L) {
                try {
                    pendingTask.await()
                } catch (e: Exception) {
                    // Ignore, proceed
                }
            }
        }

        val prefs = context.getSharedPreferences("aoclinic_wipe", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("pending", true).commit()

        authRepository.signOut()

        withContext(Dispatchers.Main) {
            appRestarter.restartApp()
        }

        CleanerResult.Done
    }
}
