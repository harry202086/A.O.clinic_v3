package com.aoclinic.app.feature.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.core.util.ArabicNormalizer
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.LedgerEntry
import com.aoclinic.app.domain.model.PaymentMethod
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PatientStatus
import com.aoclinic.app.domain.model.PhoneOwner
import com.aoclinic.app.domain.repository.LedgerRepository
import com.aoclinic.app.domain.repository.LedgerSyncEvent
import com.aoclinic.app.domain.repository.PatientEdit
import com.aoclinic.app.domain.repository.PatientRepository
import com.aoclinic.app.domain.repository.PostOutcome
import com.aoclinic.app.domain.repository.TransactionRepository
import com.aoclinic.app.domain.repository.TxSyncEvent
import com.aoclinic.app.domain.model.TransactionMath
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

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
    private val patientRepository: PatientRepository,
    private val ledgerRepository: LedgerRepository,
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    val txEntries = transactionRepository.entries
    val txSyncEvents = transactionRepository.syncEvents
    fun observeTransactions(clinicId: String, role: ClinicRole, patientId: String) = transactionRepository.observePatient(clinicId, patientId, role != ClinicRole.OWNER)
    fun stopTransactionObservation() = transactionRepository.stopObserving()
    fun postPayment(clinicId: String, patientId: String, nonce: String, amount: Long, method: PaymentMethod, note: String?, byUid: String, role: ClinicRole): PostOutcome {
        val tx = TransactionMath.payment(
            patientId = patientId,
            amount = amount,
            method = method,
            note = note,
            byUid = byUid,
            id = TransactionMath.paymentId(nonce)
        )
        return transactionRepository.post(clinicId, tx, role)
    }

    val ledgerEntries: StateFlow<List<LedgerEntry>> = ledgerRepository.entries
    val ledgerSyncEvents: SharedFlow<LedgerSyncEvent> = ledgerRepository.syncEvents

    fun observeLedger(clinicId: String, role: ClinicRole, patientId: String) {
        ledgerRepository.observePatient(clinicId, patientId)
    }

    fun stopLedgerObservation() {
        ledgerRepository.stopObserving()
    }

    fun addPayment(
        clinicId: String,
        patientId: String,
        amount: Double,
        method: PaymentMethod,
        note: String?,
        byUid: String,
        role: ClinicRole
    ) {
        ledgerRepository.addPayment(clinicId, patientId, amount, method, note, byUid, role)
    }

    fun recalculateBalance(clinicId: String, patientId: String, byUid: String, role: ClinicRole) {
        ledgerRepository.recalculateBalance(clinicId, patientId, byUid, role)
    }

    val patientsCache: StateFlow<List<Patient>> = patientRepository.patientsCache

    private val _patientId = MutableStateFlow<String?>(null)
    private val _internalState = MutableStateFlow(PatientCenterUiState())

    val uiState: StateFlow<PatientCenterUiState> = combine(
        _internalState,
        patientRepository.patientsCache,
        patientRepository.isCacheLoaded,
        _patientId
    ) { state, cache, isCacheLoaded, id ->
        val currentPatient = if (id != null) cache.firstOrNull { it.id == id } else null
        val isLoading = id != null && currentPatient == null && !isCacheLoaded

        state.copy(
            patient = currentPatient,
            isLoading = isLoading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PatientCenterUiState()
    )

    fun initPatientId(patientId: String) {
        if (_patientId.value == patientId) return
        _patientId.value = patientId
    }

    fun selectTab(index: Int) {
        val target = if (index == 1) 0 else index
        _internalState.update { it.copy(selectedTab = target) }
    }

    fun openEditMode(role: ClinicRole) {
        if (role != ClinicRole.OWNER) return
        val currentPatient = uiState.value.patient ?: return
        val currentAge = currentPatient.currentAgeYears()
        _internalState.update {
            it.copy(
                isEditing = true,
                editFullName = currentPatient.fullName,
                editGender = currentPatient.gender,
                editAgeYearsText = currentAge.toString(),
                editAgeMonthsText = currentPatient.ageMonths?.toString() ?: "",
                showMonthsField = currentAge < 3,
                editPhone = currentPatient.phone,
                editPhoneOwner = currentPatient.phoneOwner,
                hasUserChangedPhoneOwner = true,
                editPhone2 = currentPatient.phone2 ?: "",
                editAddress = currentPatient.address,
                editSource = currentPatient.source ?: "",
                editNotes = currentPatient.notes ?: "",
                editNameWarning = false,
                addressSuggestions = emptyList()
            )
        }
    }

    fun cancelEditMode() {
        _internalState.update { it.copy(isEditing = false) }
    }

    fun onFullNameChange(name: String) {
        val words = name.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        val warning = words.size in 1..1
        _internalState.update {
            it.copy(
                editFullName = name,
                editNameWarning = warning
            )
        }
    }

    fun onGenderChange(gender: PatientGender) {
        _internalState.update { it.copy(editGender = gender) }
    }

    fun onAgeYearsChange(age: String) {
        val filtered = age.filter { it.isDigit() }
        val ageNum = filtered.toIntOrNull()
        val showMonths = ageNum != null && ageNum < 3
        _internalState.update {
            it.copy(
                editAgeYearsText = filtered,
                showMonthsField = showMonths,
                editAgeMonthsText = if (showMonths) it.editAgeMonthsText else ""
            )
        }
    }

    fun onAgeMonthsChange(months: String) {
        val filtered = months.filter { it.isDigit() }
        _internalState.update { it.copy(editAgeMonthsText = filtered) }
    }

    fun onPhoneChange(phone: String) {
        _internalState.update { it.copy(editPhone = phone) }
    }

    fun onPhoneOwnerChange(owner: PhoneOwner, fromUserAction: Boolean = true) {
        _internalState.update {
            it.copy(
                editPhoneOwner = owner,
                hasUserChangedPhoneOwner = if (fromUserAction) true else it.hasUserChangedPhoneOwner
            )
        }
    }

    fun onPhone2Change(phone: String) {
        _internalState.update { it.copy(editPhone2 = phone) }
    }

    fun onAddressChange(address: String) {
        _internalState.update { it.copy(editAddress = address) }
        updateAddressSuggestions(address)
    }

    fun onAddressSuggestionSelected(suggestion: String) {
        _internalState.update {
            it.copy(
                editAddress = suggestion,
                addressSuggestions = emptyList()
            )
        }
    }

    private fun updateAddressSuggestions(currentAddress: String) {
        val query = ArabicNormalizer.normalize(currentAddress.trim())
        if (query.length < 2) {
            _internalState.update { it.copy(addressSuggestions = emptyList()) }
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

        _internalState.update { it.copy(addressSuggestions = suggestions) }
    }

    fun onSourceChange(source: String) {
        _internalState.update { it.copy(editSource = source) }
    }

    fun onNotesChange(notes: String) {
        _internalState.update { it.copy(editNotes = notes) }
    }

    fun saveEdits(clinicId: String, role: ClinicRole, onSaved: () -> Unit) {
        if (role != ClinicRole.OWNER) return
        val state = _internalState.value
        val p = uiState.value.patient ?: return
        val ageYears = state.editAgeYearsText.toIntOrNull() ?: return
        val ageMonths = state.editAgeMonthsText.toIntOrNull()

        val edit = PatientEdit(
            fullName = state.editFullName.trim(),
            gender = state.editGender,
            ageYears = ageYears,
            ageMonths = ageMonths?.takeIf { state.showMonthsField },
            phone = state.editPhone,
            phoneOwner = state.editPhoneOwner,
            phone2 = state.editPhone2.takeIf { it.isNotBlank() },
            address = state.editAddress.trim(),
            source = state.editSource.takeIf { it.isNotBlank() },
            assignedDoctorId = p.assignedDoctorId,
            notes = state.editNotes.takeIf { it.isNotBlank() }
        )

        patientRepository.updatePatient(clinicId, p.id, edit, role)
        _internalState.update { it.copy(isEditing = false) }
        onSaved()
    }

    fun openArchiveDialog(role: ClinicRole) {
        if (role != ClinicRole.OWNER) return
        _internalState.update { it.copy(isConfirmArchiveOpen = true) }
    }

    fun closeArchiveDialog() {
        _internalState.update { it.copy(isConfirmArchiveOpen = false) }
    }

    fun confirmArchiveToggle(clinicId: String, role: ClinicRole, onArchivedToggle: (Boolean) -> Unit) {
        if (role != ClinicRole.OWNER) return
        val p = uiState.value.patient ?: return
        val newArchivedState = p.status == PatientStatus.ACTIVE
        patientRepository.setArchived(clinicId, p.id, newArchivedState)
        _internalState.update { it.copy(isConfirmArchiveOpen = false) }
        onArchivedToggle(newArchivedState)
    }
}
