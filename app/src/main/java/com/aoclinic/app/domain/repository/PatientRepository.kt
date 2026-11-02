package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.Patient
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

data class PatientAddResult(
    val patient: Patient,
    val codePending: Boolean
)

sealed class PatientSyncEvent {
    data class Rejected(val patientName: String) : PatientSyncEvent()
}

class PatientPermissionDeniedException : Exception("Permission denied")

sealed class DuplicateCheckResult {
    object None : DuplicateCheckResult()
    object Checking : DuplicateCheckResult()
    data class SamePatient(val candidates: List<Patient>) : DuplicateCheckResult()
    data class FamilyCandidate(val candidates: List<Patient>) : DuplicateCheckResult()
    data class SimilarName(val candidates: List<Patient>) : DuplicateCheckResult()
}

interface PatientRepository {
    val patientsCache: StateFlow<List<Patient>>
    val isCacheLoaded: StateFlow<Boolean>
    val syncEvents: SharedFlow<PatientSyncEvent>

    fun startObservingPatients(clinicId: String)
    fun stopObservingPatients()

    fun addPatient(clinicId: String, patient: Patient, createdByUid: String): PatientAddResult
    fun checkDuplicate(phone: String, fullName: String, excludePatientId: String? = null): DuplicateCheckResult
    suspend fun getPatient(clinicId: String, patientId: String): Patient?
}
