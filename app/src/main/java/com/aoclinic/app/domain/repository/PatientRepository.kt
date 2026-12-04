package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.FamilyLink
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PhoneOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

data class PatientAddResult(
    val patient: Patient,
    val codePending: Boolean
)

data class PatientEdit(
    val fullName: String,
    val gender: PatientGender,
    val ageYears: Int,
    val ageMonths: Int? = null,
    val phone: String,
    val phoneOwner: PhoneOwner = PhoneOwner.PATIENT,
    val phone2: String? = null,
    val address: String,
    val source: String? = null,
    val assignedDoctorId: String? = null,
    val notes: String? = null
)

sealed class PatientSyncEvent {
    data class Rejected(val patientName: String, val reason: String? = null) : PatientSyncEvent()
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

    fun addPatient(
        clinicId: String,
        patient: Patient,
        createdByUid: String,
        familyLink: FamilyLink? = null
    ): PatientAddResult

    fun updatePatient(clinicId: String, patientId: String, edit: PatientEdit, role: ClinicRole)
    fun setArchived(clinicId: String, patientId: String, archived: Boolean)
    fun observePatient(patientId: String): Flow<Patient?>
    fun checkDuplicate(
        phone: String,
        fullName: String,
        excludePatientId: String? = null,
        dismissedIds: Set<String> = emptySet()
    ): DuplicateCheckResult

    suspend fun getPatient(clinicId: String, patientId: String): Patient?
}
