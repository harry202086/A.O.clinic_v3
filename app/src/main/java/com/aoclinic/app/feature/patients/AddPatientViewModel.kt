package com.aoclinic.app.feature.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.core.util.ArabicNormalizer
import com.aoclinic.app.domain.model.FamilyLink
import com.aoclinic.app.domain.model.FamilyRole
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PhoneOwner
import com.aoclinic.app.domain.model.inverseRole
import com.aoclinic.app.domain.repository.DuplicateCheckResult
import com.aoclinic.app.domain.repository.PatientAddResult
import com.aoclinic.app.domain.repository.PatientRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddPatientUiState(
    val fullName: String = "",
    val nameWarning: Boolean = false,
    val gender: PatientGender = PatientGender.MALE,
    val ageYearsText: String = "",
    val ageMonthsText: String = "",
    val showMonthsField: Boolean = false,
    val phone: String = "",
    val phoneOwner: PhoneOwner = PhoneOwner.PATIENT,
    val hasUserChangedPhoneOwner: Boolean = false,
    val phone2: String = "",
    val address: String = "",
    val addressSuggestions: List<String> = emptyList(),
    val source: String = "",
    val notes: String = "",
    val duplicateWarning: DuplicateCheckResult = DuplicateCheckResult.None,
    val dismissedCandidateIds: Set<String> = emptySet(),
    val pendingFamilyLink: FamilyLink? = null,
    val linkedCandidateName: String? = null,
    val isSaving: Boolean = false,
    val savedResult: PatientAddResult? = null,
    val errorResId: Int? = null
) {
    val ageYears: Int? = ageYearsText.toIntOrNull()
    val ageMonths: Int? = ageMonthsText.toIntOrNull()

    val isNameValid: Boolean = fullName.trim().isNotBlank()
    val isAgeValid: Boolean = ageYears != null && ageYears in 0..130
    val isPhoneValid: Boolean = ArabicNormalizer.normalizePhone(phone).length in 8..15
    val isAddressValid: Boolean = address.trim().isNotBlank()

    val canSave: Boolean = isNameValid && isAgeValid && isPhoneValid && isAddressValid && !isSaving

    val showChildPhoneOwnerHint: Boolean = ageYears != null && ageYears < 12 &&
            phoneOwner == PhoneOwner.PATIENT && !hasUserChangedPhoneOwner

    val isChild: Boolean? = ageYears?.let { it < 12 }
}

class AddPatientViewModel(
    private val patientRepository: PatientRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddPatientUiState())
    val uiState: StateFlow<AddPatientUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            patientRepository.patientsCache.collect {
                runDuplicateCheck()
                updateAddressSuggestions(_uiState.value.address)
            }
        }
    }

    fun prefillName(initialQuery: String?) {
        if (!initialQuery.isNullOrBlank() && _uiState.value.fullName.isBlank()) {
            onFullNameChange(initialQuery.trim())
        }
    }

    fun onFullNameChange(name: String) {
        val words = name.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        val nameWarning = words.size in 1..1
        _uiState.update { it.copy(fullName = name, nameWarning = nameWarning) }
        runDuplicateCheck()
    }

    fun onGenderChange(gender: PatientGender) {
        _uiState.update { it.copy(gender = gender) }
        updateChildPreselection()
    }

    fun onAgeYearsChange(age: String) {
        val filtered = age.filter { it.isDigit() }
        val ageNum = filtered.toIntOrNull()
        val showMonths = ageNum != null && ageNum < 3
        _uiState.update {
            it.copy(
                ageYearsText = filtered,
                showMonthsField = showMonths,
                ageMonthsText = if (showMonths) it.ageMonthsText else ""
            )
        }
        updateChildPreselection()
    }

    fun onAgeMonthsChange(months: String) {
        val filtered = months.filter { it.isDigit() }
        _uiState.update { it.copy(ageMonthsText = filtered) }
    }

    fun onPhoneChange(phone: String) {
        val current = _uiState.value
        val normalizedNew = ArabicNormalizer.normalizePhone(phone)
        val linkedCandidate = current.pendingFamilyLink?.let { link ->
            patientRepository.patientsCache.value.firstOrNull { it.id == link.candidateId }
        }
        val shouldClearLink = if (linkedCandidate != null) {
            val candidatePhone = ArabicNormalizer.normalizePhone(linkedCandidate.phone)
            normalizedNew != candidatePhone
        } else false

        _uiState.update {
            if (shouldClearLink) {
                it.copy(
                    phone = phone,
                    pendingFamilyLink = null,
                    linkedCandidateName = null
                )
            } else {
                it.copy(phone = phone)
            }
        }
        runDuplicateCheck()
    }

    fun onPhoneOwnerChange(owner: PhoneOwner, fromUserAction: Boolean = true) {
        _uiState.update {
            it.copy(
                phoneOwner = owner,
                hasUserChangedPhoneOwner = if (fromUserAction) true else it.hasUserChangedPhoneOwner
            )
        }
    }

    fun dismissCandidate(candidateId: String) {
        _uiState.update {
            val updatedDismissed = it.dismissedCandidateIds + candidateId
            val updatedLink = if (it.pendingFamilyLink?.candidateId == candidateId) null else it.pendingFamilyLink
            val updatedName = if (it.pendingFamilyLink?.candidateId == candidateId) null else it.linkedCandidateName
            it.copy(
                dismissedCandidateIds = updatedDismissed,
                pendingFamilyLink = updatedLink,
                linkedCandidateName = updatedName
            )
        }
        runDuplicateCheck()
    }

    fun onFamilyRoleSelected(candidate: Patient, role: FamilyRole) {
        val familyIdToUse = if (!candidate.familyId.isNullOrBlank()) {
            candidate.familyId
        } else {
            "FAM_" + System.currentTimeMillis() + "_" + (1000..9999).random()
        }

        val candidateRoleToStore = if (candidate.familyId.isNullOrBlank()) {
            inverseRole(role, candidate.gender)
        } else null

        val link = FamilyLink(
            candidateId = candidate.id,
            familyId = familyIdToUse,
            newPatientRole = role,
            candidateRoleToStore = candidateRoleToStore
        )

        _uiState.update {
            var newState = it.copy(
                pendingFamilyLink = link,
                linkedCandidateName = candidate.fullName
            )

            val age = newState.ageYears
            if (age != null && age < 12 && !newState.hasUserChangedPhoneOwner && newState.phoneOwner == PhoneOwner.PATIENT) {
                val owner = if (candidate.gender == PatientGender.MALE) PhoneOwner.FATHER else PhoneOwner.MOTHER
                newState = newState.copy(phoneOwner = owner)
            }

            newState
        }
    }

    fun clearFamilyLink() {
        _uiState.update {
            it.copy(
                pendingFamilyLink = null,
                linkedCandidateName = null
            )
        }
    }

    private fun updateChildPreselection() {
        val current = _uiState.value
        val age = current.ageYears
        val link = current.pendingFamilyLink ?: return
        val candidate = patientRepository.patientsCache.value.firstOrNull { it.id == link.candidateId } ?: return

        if (age != null && age < 12) {
            val defaultRole = if (current.gender == PatientGender.MALE) FamilyRole.SON else FamilyRole.DAUGHTER
            if (link.newPatientRole != defaultRole) {
                onFamilyRoleSelected(candidate, defaultRole)
            }
        }
    }

    fun onPhone2Change(phone: String) {
        _uiState.update { it.copy(phone2 = phone) }
    }

    fun onAddressChange(address: String) {
        _uiState.update { it.copy(address = address) }
        updateAddressSuggestions(address)
    }

    fun onAddressSuggestionSelected(suggestion: String) {
        _uiState.update { it.copy(address = suggestion, addressSuggestions = emptyList()) }
    }

    fun onSourceChange(source: String) {
        _uiState.update { it.copy(source = source) }
    }

    fun onNotesChange(notes: String) {
        _uiState.update { it.copy(notes = notes) }
    }

    private fun runDuplicateCheck() {
        val current = _uiState.value
        if (current.isSaving) {
            _uiState.update { it.copy(duplicateWarning = DuplicateCheckResult.None) }
            return
        }
        val phone = current.phone
        val name = current.fullName
        val result = patientRepository.checkDuplicate(
            phone = phone,
            fullName = name,
            excludePatientId = current.savedResult?.patient?.id,
            dismissedIds = current.dismissedCandidateIds
        )
        _uiState.update { it.copy(duplicateWarning = result) }
    }

    private fun updateAddressSuggestions(currentAddress: String) {
        val query = ArabicNormalizer.normalize(currentAddress.trim())
        if (query.length < 2) {
            _uiState.update { it.copy(addressSuggestions = emptyList()) }
            return
        }

        val cache = patientRepository.patientsCache.value
        val suggestions = cache
            .map { it.address.trim() }
            .filter { it.isNotBlank() }
            .filter { ArabicNormalizer.normalize(it).contains(query) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(5)

        _uiState.update { it.copy(addressSuggestions = suggestions) }
    }

    fun savePatient(clinicId: String, createdByUid: String, onSuccess: (PatientAddResult) -> Unit) {
        val state = _uiState.value
        if (!state.canSave) return

        val ageYears = state.ageYears ?: return

        _uiState.update {
            it.copy(
                isSaving = true,
                duplicateWarning = DuplicateCheckResult.None,
                errorResId = null
            )
        }

        val patientToSave = Patient(
            clinicId = clinicId,
            fullName = state.fullName.trim(),
            gender = state.gender,
            ageYears = ageYears,
            ageMonths = state.ageMonths?.takeIf { state.showMonthsField },
            phone = state.phone,
            phoneOwner = state.phoneOwner,
            phone2 = state.phone2.takeIf { it.isNotBlank() },
            address = state.address.trim(),
            source = state.source.takeIf { it.isNotBlank() },
            notes = state.notes.takeIf { it.isNotBlank() }
        )

        val addResult = patientRepository.addPatient(
            clinicId = clinicId,
            patient = patientToSave,
            createdByUid = createdByUid,
            familyLink = state.pendingFamilyLink
        )
        _uiState.update {
            it.copy(
                isSaving = false,
                savedResult = addResult
            )
        }
        onSuccess(addResult)
    }
}
