package com.aoclinic.app.feature.prices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.PriceCatalog
import com.aoclinic.app.domain.model.PriceFamily
import com.aoclinic.app.domain.model.PriceResolution
import com.aoclinic.app.domain.model.PriceResolver
import com.aoclinic.app.domain.model.PriceRow
import com.aoclinic.app.domain.repository.PriceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class PriceFamilyUiState(
    val family: PriceFamily? = null,
    val rowsMap: Map<String, PriceRow> = emptyMap(),
    val isTryDialogOpen: Boolean = false,
    val tryTeethText: String = "",
    val tryUnitsCountText: String = "1",
    val trySelections: Map<String, String> = emptyMap(),
    val tryResolution: PriceResolution? = null
)

class PriceFamilyViewModel(
    private val priceRepository: PriceRepository
) : ViewModel() {

    private val _familyId = MutableStateFlow<String?>(null)
    private val _isTryDialogOpen = MutableStateFlow(false)
    private val _tryTeethText = MutableStateFlow("")
    private val _tryUnitsCountText = MutableStateFlow("1")
    private val _trySelections = MutableStateFlow<Map<String, String>>(emptyMap())

    private val _tryData = combine(
        _tryTeethText,
        _tryUnitsCountText,
        _trySelections
    ) { teeth, units, selections ->
        Triple(teeth, units, selections)
    }

    val uiState: StateFlow<PriceFamilyUiState> = combine(
        _familyId,
        priceRepository.rows,
        _isTryDialogOpen,
        _tryData
    ) { id, rows, isTryOpen, tryData ->
        val (teeth, units, selections) = tryData
        val family = if (id != null) PriceCatalog.familyById(id) else null
        val tryRes = if (family != null && isTryOpen) {
            val toothList = teeth.split(",").mapNotNull { it.trim().toIntOrNull() }
            val unitsVal = units.toIntOrNull() ?: 1
            PriceResolver.resolve(
                family = family,
                selections = selections,
                rows = rows,
                toothNumbers = toothList,
                unitsCount = unitsVal
            )
        } else null

        PriceFamilyUiState(
            family = family,
            rowsMap = rows,
            isTryDialogOpen = isTryOpen,
            tryTeethText = teeth,
            tryUnitsCountText = units,
            trySelections = selections,
            tryResolution = tryRes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PriceFamilyUiState()
    )

    fun initFamilyId(familyId: String) {
        if (_familyId.value == familyId) return
        _familyId.value = familyId
    }

    fun updateCellPrice(
        clinicId: String,
        selections: Map<String, String>,
        price: Double?,
        base: Double?,
        perTooth: Double?,
        byUid: String
    ) {
        val family = uiState.value.family ?: return
        priceRepository.setPrice(clinicId, family, selections, price, base, perTooth, byUid)
    }

    fun setCellActive(
        clinicId: String,
        selections: Map<String, String>,
        active: Boolean,
        byUid: String
    ) {
        val family = uiState.value.family ?: return
        priceRepository.setActive(clinicId, family, selections, active, byUid)
    }

    fun setRowPrice(
        clinicId: String,
        rowSelections: Map<String, String>,
        price: Double?,
        base: Double?,
        perTooth: Double?,
        byUid: String
    ) {
        val family = uiState.value.family ?: return
        val columnDimId = getColumnDimensionId(family) ?: return
        val colDim = PriceCatalog.dimensionById(columnDimId) ?: return

        for (valObj in colDim.values) {
            val fullSelections = rowSelections + (columnDimId to valObj.id)
            priceRepository.setPrice(clinicId, family, fullSelections, price, base, perTooth, byUid)
        }
    }

    fun setSamePriceForAllCells(
        clinicId: String,
        price: Double?,
        base: Double?,
        perTooth: Double?,
        byUid: String
    ) {
        val family = uiState.value.family ?: return
        val combinations = generateAllSelectionsCombinations(family)
        for (comb in combinations) {
            priceRepository.setPrice(clinicId, family, comb, price, base, perTooth, byUid)
        }
    }

    fun markAllAsUsed(
        clinicId: String,
        byUid: String
    ) {
        val family = uiState.value.family ?: return
        val combinations = generateAllSelectionsCombinations(family)
        for (comb in combinations) {
            priceRepository.setActive(clinicId, family, comb, true, byUid)
        }
    }

    fun openTryDialog() {
        _isTryDialogOpen.value = true
    }

    fun closeTryDialog() {
        _isTryDialogOpen.value = false
    }

    fun onTryTeethChange(teeth: String) {
        _tryTeethText.value = teeth
    }

    fun onTryUnitsCountChange(units: String) {
        _tryUnitsCountText.value = units
    }

    fun onTryDimensionSelectionChange(dimId: String, valueId: String) {
        _trySelections.update { it + (dimId to valueId) }
    }

    companion object {
        fun getColumnDimensionId(family: PriceFamily): String? {
            if (family.dimensionIds.isEmpty()) return null
            return family.dimensionIds.firstOrNull { it.startsWith("tooth") }
                ?: family.dimensionIds.last()
        }

        fun getRowDimensionIds(family: PriceFamily): List<String> {
            val colDimId = getColumnDimensionId(family) ?: return emptyList()
            return family.dimensionIds.filter { it != colDimId }
        }

        fun generateAllSelectionsCombinations(family: PriceFamily): List<Map<String, String>> {
            if (family.dimensionIds.isEmpty()) return listOf(emptyMap())

            var current = listOf(emptyMap<String, String>())
            for (dimId in family.dimensionIds) {
                val dim = PriceCatalog.dimensionById(dimId) ?: continue
                val next = mutableListOf<Map<String, String>>()
                for (comb in current) {
                    for (valObj in dim.values) {
                        next.add(comb + (dimId to valObj.id))
                    }
                }
                current = next
            }
            return current
        }
    }
}
