package com.aoclinic.app.feature.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.core.util.ArabicNormalizer
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PatientStatus
import com.aoclinic.app.domain.model.PhoneOwner
import com.aoclinic.app.domain.repository.PatientEdit
import com.aoclinic.app.domain.repository.PatientRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class PatientCenterUiState(
    val patient: Patient? = null,
    val isLoading: Boolean = true,
    val selectedTab: Int = 0,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val isConfirmArchiveOpen: Boolean = false,
    val editFullName: String = "",
    val editGender: PatientGender = PatientGender.MALE,
    val editAgeYearsText: String = "",
    val editAgeMonthsText: String = "",
    val showMonthsField: Boolean = false,
    val editPhone: String = "",
    val editPhoneOwner: PhoneOwner = PhoneOwner.PATIENT,
    val hasUserChangedPhoneOwner: Boolean = false,
    val editPhone2: String = "",
    val editAddress: String = "",
    val addressSuggestions: List<String> = emptyList(),
    val editSource: String = "",
    val editNotes: String = "",
    val editNameWarning: Boolean = false,
    val userToastMessage: String? = null
) {
    val ageYears: Int? = editAgeYearsText.toIntOrNull()
    val ageMonths: Int? = editAgeMonthsText.toIntOrNull()

    val isNameValid: Boolean = editFullName.trim().isNotBlank()
    val isAgeValid: Boolean = ageYears != null && ageYears in 0..130
    val isPhoneValid: Boolean = ArabicNormalizer.normalizePhone(editPhone).length in 8..15
    val isAddressValid: Boolean = editAddress.trim().isNotBlank()

    val canSaveEdit: Boolean = isNameValid && isAgeValid && isPhoneValid && isAddressValid && !isSaving

    val showChildPhoneOwnerHint: Boolean = ageYears != null && ageYears < 12 &&
            editPhoneOwner == PhoneOwner.PATIENT && !hasUserChangedPhoneOwner

    val isChild: Boolean? = ageYears?.let { it < 12 }
}

class PatientCenterViewModel(
    private val patientRepository: PatientRepository
) : ViewModel() {

    private val _patientId = MutableStateFlow<String?>(null)
    private val _selectedTab = MutableStateFlow(0)
    private val _isEditing = MutableStateFlow(false)
    private val _isSaving = MutableStateFlow(false)
    private val _isConfirmArchiveOpen = MutableStateFlow(false)

    private val _editFullName = MutableStateFlow("")
    private val _editGender = MutableStateFlow(PatientGender.MALE)
    private val _editAgeYearsText = MutableStateFlow("")
    private val _editAgeMonthsText = MutableStateFlow("")
    private val _showMonthsField = MutableStateFlow(false)
    private val _editPhone = MutableStateFlow("")
    private val _editPhoneOwner = MutableStateFlow(PhoneOwner.PATIENT)
    private val _hasUserChangedPhoneOwner = MutableStateFlow(false)
    private val _editPhone2 = MutableStateFlow("")
    private val _editAddress = MutableStateFlow("")
    private val _addressSuggestions = MutableStateFlow<List<String>>(emptyList())
    private val _editSource = MutableStateFlow("")
    private val _editNotes = MutableStateFlow("")
    private val _editNameWarning = MutableStateFlow(false)
    private val _userToastMessage = MutableStateFlow<String?>(null)

    fun initPatientId(patientId: String) {
        if (_patientId.value == patientId) return
        _patientId.value = patientId
    }

    val uiState: StateFlow<PatientCenterUiState> = combine(
        patientRepository.patientsCache,
        _patientId,
        _selectedTab,
        _isEditing,
        _isConfirmArchiveOpen
    ) { cache, id, tab, editing, archiveOpen ->
        val currentPatient = if (id != null) cache.firstOrNull { it.id == id } else null
        val isLoading = id != null && currentPatient == null && !patientRepository.isCacheLoaded.value

        PatientCenterUiState(
            patient = currentPatient,
            isLoading = isLoading,
            selectedTab = tab,
            isEditing = editing,
            isSaving = _isSaving.value,
            isConfirmArchiveOpen = archiveOpen,
            editFullName = _editFullName.value,
            editGender = _editGender.value,
            editAgeYearsText = _editAgeYearsText.value,
            editAgeMonthsText = _editAgeMonthsText.value,
            showMonthsField = _showMonthsField.value,
            editPhone = _editPhone.value,
            editPhoneOwner = _editPhoneOwner.value,
            hasUserChangedPhoneOwner = _hasUserChangedPhoneOwner.value,
            editPhone2 = _editPhone2.value,
            editAddress = _editAddress.value,
            addressSuggestions = _addressSuggestions.value,
            editSource = _editSource.value,
            editNotes = _editNotes.value,
            editNameWarning = _editNameWarning.value,
            userToastMessage = _userToastMessage.value
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PatientCenterUiState()
    )

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    fun openEditMode() {
        val p = uiState.value.patient ?: return
        val currentAge = p.currentAgeYears()
        _editFullName.value = p.fullName
        _editGender.value = p.gender
        _editAgeYearsText.value = currentAge.toString()
        _editAgeMonthsText.value = p.ageMonths?.toString() ?: ""
        _showMonthsField.value = currentAge < 3
        _editPhone.value = p.phone
        _editPhoneOwner.value = p.phoneOwner
        _hasUserChangedPhoneOwner.value = true
        _editPhone2.value = p.phone2 ?: ""
        _editAddress.value = p.address
        _editSource.value = p.source ?: ""
        _editNotes.value = p.notes ?: ""
        _isEditing.value = true
    }

    fun cancelEditMode() {
        _isEditing.value = false
    }

    fun onFullNameChange(name: String) {
        val words = name.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        _editFullName.value = name
        _editNameWarning.value = words.size in 1..1
    }

    fun onGenderChange(gender: PatientGender) {
        _editGender.value = gender
    }

    fun onAgeYearsChange(age: String) {
        val filtered = age.filter { it.isDigit() }
        val ageNum = filtered.toIntOrNull()
        val showMonths = ageNum != null && ageNum < 3
        _editAgeYearsText.value = filtered
        _showMonthsField.value = showMonths
        if (!showMonths) _editAgeMonthsText.value = ""
    }

    fun onAgeMonthsChange(months: String) {
        _editAgeMonthsText.value = months.filter { it.isDigit() }
    }

    fun onPhoneChange(phone: String) {
        _editPhone.value = phone
    }

    fun onPhoneOwnerChange(owner: PhoneOwner, fromUserAction: Boolean = true) {
        _editPhoneOwner.value = owner
        if (fromUserAction) _hasUserChangedPhoneOwner.value = true
    }

    fun onPhone2Change(phone: String) {
        _editPhone2.value = phone
    }

    fun onAddressChange(address: String) {
        _editAddress.value = address
        updateAddressSuggestions(address)
    }

    fun onAddressSuggestionSelected(suggestion: String) {
        _editAddress.value = suggestion
        _addressSuggestions.value = emptyList()
    }

    private fun updateAddressSuggestions(currentAddress: String) {
        val query = ArabicNormalizer.normalize(currentAddress.trim())
        if (query.length < 2) {
            _addressSuggestions.value = emptyList()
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

        _addressSuggestions.value = suggestions
    }

    fun onSourceChange(source: String) {
        _editSource.value = source
    }

    fun onNotesChange(notes: String) {
        _editNotes.value = notes
    }

    fun saveEdits(clinicId: String, onSaved: () -> Unit) {
        val p = uiState.value.patient ?: return
        val ageYears = _editAgeYearsText.value.toIntOrNull() ?: return
        val ageMonths = _editAgeMonthsText.value.toIntOrNull()

        val edit = PatientEdit(
            fullName = _editFullName.value.trim(),
            gender = _editGender.value,
            ageYears = ageYears,
            ageMonths = ageMonths?.takeIf { _showMonthsField.value },
            phone = _editPhone.value,
            phoneOwner = _editPhoneOwner.value,
            phone2 = _editPhone2.value.takeIf { it.isNotBlank() },
            address = _editAddress.value.trim(),
            source = _editSource.value.takeIf { it.isNotBlank() },
            assignedDoctorId = p.assignedDoctorId,
            notes = _editNotes.value.takeIf { it.isNotBlank() }
        )

        patientRepository.updatePatient(clinicId, p.id, edit)
        _isEditing.value = false
        onSaved()
    }

    fun openArchiveDialog() {
        _isConfirmArchiveOpen.value = true
    }

    fun closeArchiveDialog() {
        _isConfirmArchiveOpen.value = false
    }

    fun confirmArchiveToggle(clinicId: String, onArchivedToggle: (Boolean) -> Unit) {
        val p = uiState.value.patient ?: return
        val newArchivedState = p.status == PatientStatus.ACTIVE
        patientRepository.setArchived(clinicId, p.id, newArchivedState)
        _isConfirmArchiveOpen.value = false
        onArchivedToggle(newArchivedState)
    }
}
