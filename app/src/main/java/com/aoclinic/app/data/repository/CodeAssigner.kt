package com.aoclinic.app.data.repository

import com.aoclinic.app.core.security.AppLockManager
import com.aoclinic.app.core.security.AppLockState
import com.aoclinic.app.core.util.FileCodeGenerator
import com.aoclinic.app.core.util.NetworkMonitor
import com.aoclinic.app.domain.repository.PatientRepository
import com.aoclinic.app.feature.auth.GateState
import com.aoclinic.app.feature.auth.SessionViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class CodeAssigner(
    private val firestore: FirebaseFirestore,
    private val patientRepository: PatientRepository,
    private val sessionViewModel: SessionViewModel,
    private val appLockManager: AppLockManager,
    private val networkMonitor: NetworkMonitor
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var assignerJob: Job? = null
    private var observerJob: Job? = null
    private var backoffMs = 15_000L

    fun start() {
        if (observerJob != null) return
        observerJob = scope.launch {
            combine(
                sessionViewModel.gateState,
                appLockManager.appLockState,
                networkMonitor.isOnline
            ) { gate, lock, isOnline ->
                val isReady = gate is GateState.ClinicReady
                val isUnlocked = lock == AppLockState.Unlocked || lock == AppLockState.NoPin
                val clinicId = (gate as? GateState.ClinicReady)?.member?.clinicId

                if (isReady && isUnlocked && isOnline && clinicId != null) {
                    clinicId
                } else {
                    null
                }
            }.collect { activeClinicId ->
                if (activeClinicId != null) {
                    startAssigner(activeClinicId)
                } else {
                    stopAssigner()
                }
            }
        }
    }

    @Synchronized
    private fun startAssigner(clinicId: String) {
        if (assignerJob?.isActive == true) return
        assignerJob = scope.launch {
            backoffMs = 15_000L
            while (isActive) {
                val pending = patientRepository.patientsCache.value
                    .filter { it.fileCode == null && it.clinicId == clinicId }
                    .sortedBy { it.createdAt }

                if (pending.isEmpty()) {
                    patientRepository.patientsCache.first { list ->
                        list.any { it.fileCode == null && it.clinicId == clinicId }
                    }
                } else {
                    val patientToAssign = pending.first()
                    val success = assignCode(clinicId, patientToAssign.id)
                    if (success) {
                        backoffMs = 15_000L
                    } else {
                        delay(backoffMs)
                        backoffMs = (backoffMs * 2).coerceAtMost(300_000L)
                    }
                }
            }
        }
    }

    @Synchronized
    private fun stopAssigner() {
        assignerJob?.cancel()
        assignerJob = null
        backoffMs = 15_000L
    }

    private suspend fun assignCode(clinicId: String, patientId: String): Boolean {
        return try {
            val clinicRef = firestore.collection("clinics_v3").document(clinicId)
            val counterRef = clinicRef.collection("counters").document("patients")
            val patientDocRef = clinicRef.collection("patients").document(patientId)

            val now = System.currentTimeMillis()

            firestore.runTransaction { tx ->
                val patientSnap = tx.get(patientDocRef)
                if (!patientSnap.exists()) return@runTransaction false

                val existingCode = patientSnap.getString("fileCode")
                if (!existingCode.isNullOrBlank()) {
                    return@runTransaction true
                }

                val counterSnap = tx.get(counterRef)
                val currentSeq = if (counterSnap.exists()) (counterSnap.getLong("lastSequence") ?: 0L) else 0L
                val nextSeq = currentSeq + 1L
                val generatedCode = FileCodeGenerator.fromNumber(nextSeq)

                tx.set(
                    counterRef,
                    mapOf(
                        "lastSequence" to nextSeq,
                        "updatedAt" to now
                    )
                )

                tx.update(
                    patientDocRef,
                    mapOf(
                        "fileCode" to generatedCode,
                        "updatedAt" to now
                    )
                )

                true
            }.await()
        } catch (e: Exception) {
            false
        }
    }
}
