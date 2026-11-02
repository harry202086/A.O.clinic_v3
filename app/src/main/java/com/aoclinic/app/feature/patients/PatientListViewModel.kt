package com.aoclinic.app.feature.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.core.util.ArabicNormalizer
import com.aoclinic.app.domain.model.CHILD_CUTOFF_AGE_YEARS
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PatientStatus
import com.aoclinic.app.domain.repository.PatientRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class QuickFilterChip {
    ALL,
    NEW_30D,
    CHILDREN,
    ARCHIVED
}

enum class AgeFilterGroup {
    ALL,
    CHILDREN_ONLY,
    ADULTS_ONLY
}

data class FilterSheetState(
    val selectedGender: PatientGender? = null,
    val selectedAgeGroup: AgeFilterGroup = AgeFilterGroup.ALL,
    val selectedStatus: PatientStatus? = null
) {
    val isDefault: Boolean
        get() = selectedGender == null && selectedAgeGroup == AgeFilterGroup.ALL && selectedStatus == null
}

private data class FilterParams(
    val query: String,
    val chip: QuickFilterChip,
    val filterSheet: FilterSheetState,
    val isSheetVisible: Boolean
)

data class PatientListUiState(
    val searchQuery: String = "",
    val activeQuickChip: QuickFilterChip = QuickFilterChip.ALL,
    val filterSheetState: FilterSheetState = FilterSheetState(),
    val isFilterSheetVisible: Boolean = false,
    val allPatients: List<Patient> = emptyList(),
    val filteredPatients: List<Patient> = emptyList(),
    val groupedPatients: Map<String, List<Patient>> = emptyMap(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class PatientListViewModel(
    private val patientRepository: PatientRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _activeQuickChip = MutableStateFlow(QuickFilterChip.ALL)
    private val _filterSheetState = MutableStateFlow(FilterSheetState())
    private val _isFilterSheetVisible = MutableStateFlow(false)

    private val _filterParams = combine(
        _searchQuery,
        _activeQuickChip,
        _filterSheetState,
        _isFilterSheetVisible
    ) { query, chip, filterSheet, isSheetVisible ->
        FilterParams(query, chip, filterSheet, isSheetVisible)
    }

    val uiState: StateFlow<PatientListUiState> = combine(
        _filterParams,
        patientRepository.patientsCache,
        patientRepository.isCacheLoaded
    ) { params, patients, isCacheLoaded ->
        val filtered = applyFilters(patients, params.query, params.chip, params.filterSheet)
        val grouped = groupPatientsByDate(filtered)

        PatientListUiState(
            searchQuery = params.query,
            activeQuickChip = params.chip,
            filterSheetState = params.filterSheet,
            isFilterSheetVisible = params.isSheetVisible,
            allPatients = patients,
            filteredPatients = filtered,
            groupedPatients = grouped,
            isLoading = !isCacheLoaded,
            errorMessage = null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PatientListUiState()
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onQuickChipSelected(chip: QuickFilterChip) {
        _activeQuickChip.value = chip
    }

    fun openFilterSheet() {
        _isFilterSheetVisible.value = true
    }

    fun closeFilterSheet() {
        _isFilterSheetVisible.value = false
    }

    fun updateSheetGender(gender: PatientGender?) {
        _filterSheetState.value = _filterSheetState.value.copy(
            selectedGender = if (_filterSheetState.value.selectedGender == gender) null else gender
        )
    }

    fun updateSheetAgeGroup(group: AgeFilterGroup) {
        _filterSheetState.value = _filterSheetState.value.copy(selectedAgeGroup = group)
    }

    fun updateSheetStatus(status: PatientStatus?) {
        _filterSheetState.value = _filterSheetState.value.copy(
            selectedStatus = if (_filterSheetState.value.selectedStatus == status) null else status
        )
    }

    fun clearFilters() {
        _filterSheetState.value = FilterSheetState()
        _activeQuickChip.value = QuickFilterChip.ALL
    }

    fun countMatching(sheetState: FilterSheetState): Int {
        return applyFilters(patientRepository.patientsCache.value, _searchQuery.value, _activeQuickChip.value, sheetState).size
    }

    private fun applyFilters(
        patients: List<Patient>,
        query: String,
        chip: QuickFilterChip,
        sheet: FilterSheetState
    ): List<Patient> {
        val now = System.currentTimeMillis()
        val thirtyDaysAgo = now - (30L * 24 * 60 * 60 * 1000)
        val normalizedQuery = ArabicNormalizer.normalize(query.trim())
        val phoneDigitsQuery = ArabicNormalizer.normalizePhone(query.trim())

        return patients.filter { patient ->
            val matchesText = if (query.isBlank()) {
                true
            } else {
                val matchesName = patient.nameSearch.contains(normalizedQuery) ||
                        ArabicNormalizer.normalize(patient.fullName).contains(normalizedQuery)
                val matchesPhone = phoneDigitsQuery.isNotBlank() && (
                        patient.phone.contains(phoneDigitsQuery) ||
                                (patient.phone2?.contains(phoneDigitsQuery) == true)
                        )
                val matchesCode = patient.fileCode?.lowercase()?.contains(query.trim().lowercase()) == true
                matchesName || matchesPhone || matchesCode
            }
            if (!matchesText) return@filter false

            val currentAge = patient.currentAgeYears(now)

            val matchesChip = when (chip) {
                QuickFilterChip.ALL -> patient.status == PatientStatus.ACTIVE
                QuickFilterChip.NEW_30D -> patient.createdAt >= thirtyDaysAgo && patient.status == PatientStatus.ACTIVE
                QuickFilterChip.CHILDREN -> currentAge < CHILD_CUTOFF_AGE_YEARS && patient.status == PatientStatus.ACTIVE
                QuickFilterChip.ARCHIVED -> patient.status == PatientStatus.ARCHIVED
            }
            if (!matchesChip) return@filter false

            if (sheet.selectedGender != null && patient.gender != sheet.selectedGender) {
                return@filter false
            }
            when (sheet.selectedAgeGroup) {
                AgeFilterGroup.ALL -> { /* pass */ }
                AgeFilterGroup.CHILDREN_ONLY -> if (currentAge >= CHILD_CUTOFF_AGE_YEARS) return@filter false
                AgeFilterGroup.ADULTS_ONLY -> if (currentAge < CHILD_CUTOFF_AGE_YEARS) return@filter false
            }
            if (sheet.selectedStatus != null && patient.status != sheet.selectedStatus) {
                return@filter false
            }

            true
        }
    }

    private fun groupPatientsByDate(patients: List<Patient>): Map<String, List<Patient>> {
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val startOfWeek = today.minusDays(today.dayOfWeek.value.toLong() - 1)
        val startOfMonth = today.withDayOfMonth(1)

        val groups = linkedMapOf<String, MutableList<Patient>>()

        patients.forEach { patient ->
            val patientDate = Instant.ofEpochMilli(patient.createdAt)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()

            val groupKey = when {
                patientDate == today -> "group_today"
                patientDate == yesterday -> "group_yesterday"
                !patientDate.isBefore(startOfWeek) -> "group_this_week"
                !patientDate.isBefore(startOfMonth) -> "group_this_month"
                else -> "group_older"
            }

            groups.getOrPut(groupKey) { mutableListOf() }.add(patient)
        }

        return groups
    }
}
