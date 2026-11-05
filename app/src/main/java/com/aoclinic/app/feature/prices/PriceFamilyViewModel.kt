package com.aoclinic.app.feature.prices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.PriceCatalog
import com.aoclinic.app.domain.model.PriceCellUpdate
import com.aoclinic.app.domain.model.PriceFamily
import com.aoclinic.app.domain.model.PriceResolution
import com.aoclinic.app.domain.model.PriceResolver
import com.aoclinic.app.domain.model.PriceRow
import com.aoclinic.app.domain.model.PricingMode
import com.aoclinic.app.domain.model.canonicalKey
import com.aoclinic.app.domain.model.keyToDocId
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
    val drafts: Map<String, String> = emptyMap(),
    val draftBases: Map<String, String> = emptyMap(),
    val draftPerTooths: Map<String, String> = emptyMap(),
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
    private val _drafts = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _draftBases = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _draftPerTooths = MutableStateFlow<Map<String, String>>(emptyMap())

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

    private val _draftsCombined = combine(
        _drafts,
        _draftBases,
        _draftPerTooths
    ) { d, db, dpt ->
        Triple(d, db, dpt)
    }

    val uiState: StateFlow<PriceFamilyUiState> = combine(
        _familyId,
        priceRepository.rows,
        _draftsCombined,
        _isTryDialogOpen,
        _tryData
    ) { id, rows, draftsTriple, isTryOpen, tryData ->
        val (d, db, dpt) = draftsTriple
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
            drafts = d,
            draftBases = db,
            draftPerTooths = dpt,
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
        _drafts.value = emptyMap()
        _draftBases.value = emptyMap()
        _draftPerTooths.value = emptyMap()
    }

    fun sanitizeInput(text: String): String {
        val filtered = text.filter { it.isDigit() || it == '.' }
        val parts = filtered.split(".")
        if (parts.size > 2) {
            val integerPart = parts[0].take(7)
            val decimalPart = parts.subList(1, parts.size).joinToString("").take(2)
            return "$integerPart.$decimalPart"
        }
        if (parts.size == 2) {
            val integerPart = parts[0].take(7)
            val decimalPart = parts[1].take(2)
            return "$integerPart.$decimalPart"
        }
        return filtered.take(7)
    }

    fun onDraftPriceChange(docId: String, text: String) {
        val sanitized = sanitizeInput(text)
        _drafts.update { it + (docId to sanitized) }
    }

    fun onDraftBaseChange(docId: String, text: String) {
        val sanitized = sanitizeInput(text)
        _draftBases.update { it + (docId to sanitized) }
    }

    fun onDraftPerToothChange(docId: String, text: String) {
        val sanitized = sanitizeInput(text)
        _draftPerTooths.update { it + (docId to sanitized) }
    }

    fun commitPendingDrafts(clinicId: String, byUid: String) {
        val family = uiState.value.family ?: return
        val currentRows = priceRepository.rows.value

        val updates = mutableListOf<PriceCellUpdate>()

        if (family.mode == PricingMode.BASE_PLUS_PER_TOOTH) {
            val allDocIds = generateAllDocIds(family)
            for (docId in allDocIds) {
                val selections = parseSelectionsFromDocId(family, docId)
                val oldRow = currentRows[docId]

                val draftBase = _draftBases.value[docId]
                val draftPerTooth = _draftPerTooths.value[docId]

                if (draftBase == null && draftPerTooth == null) continue

                val newBase = if (draftBase != null) draftBase.toDoubleOrNull() else oldRow?.base
                val newPerTooth = if (draftPerTooth != null) draftPerTooth.toDoubleOrNull() else oldRow?.perTooth

                val baseChanged = draftBase != null && (newBase != oldRow?.base)
                val perToothChanged = draftPerTooth != null && (newPerTooth != oldRow?.perTooth)

                if (baseChanged || perToothChanged) {
                    updates.add(PriceCellUpdate(selections, price = null, base = newBase, perTooth = newPerTooth))
                }
            }
        } else {
            val currentDrafts = _drafts.value
            for ((docId, draftText) in currentDrafts) {
                val oldRow = currentRows[docId]
                val selections = parseSelectionsFromDocId(family, docId)

                if (draftText.isBlank()) {
                    if (oldRow?.price != null) {
                        updates.add(PriceCellUpdate(selections, price = null))
                    }
                } else {
                    val parsedDouble = draftText.toDoubleOrNull()
                    if (parsedDouble != null && parsedDouble != oldRow?.price) {
                        updates.add(PriceCellUpdate(selections, price = parsedDouble))
                    }
                }
            }
        }

        if (updates.isNotEmpty()) {
            if (updates.size == 1) {
                val u = updates.first()
                priceRepository.setPrice(clinicId, family, u.selections, u.price, u.base, u.perTooth, byUid)
            } else {
                priceRepository.setPriceBatch(clinicId, family, updates, byUid)
            }
        }

        _drafts.value = emptyMap()
        _draftBases.value = emptyMap()
        _draftPerTooths.value = emptyMap()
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
        val canonical = canonicalKey(family.id, selections, family.dimensionIds)
        val docId = keyToDocId(canonical)

        _drafts.update { it - docId }
        _draftBases.update { it - docId }
        _draftPerTooths.update { it - docId }

        priceRepository.setPrice(clinicId, family, selections, price, base, perTooth, byUid)
    }

    fun setCellActive(
        clinicId: String,
        selections: Map<String, String>,
        active: Boolean,
        byUid: String
    ) {
        val family = uiState.value.family ?: return
        val canonical = canonicalKey(family.id, selections, family.dimensionIds)
        val docId = keyToDocId(canonical)

        _drafts.update { it - docId }
        _draftBases.update { it - docId }
        _draftPerTooths.update { it - docId }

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
        val remainingDims = family.dimensionIds.filter { !rowSelections.containsKey(it) }

        val combinations = generateCombinationsForDimensionIds(remainingDims)
        val updates = combinations.map { comb ->
            PriceCellUpdate(
                selections = rowSelections + comb,
                price = price,
                base = base,
                perTooth = perTooth
            )
        }

        if (updates.size == 1) {
            val u = updates.first()
            priceRepository.setPrice(clinicId, family, u.selections, u.price, u.base, u.perTooth, byUid)
        } else if (updates.isNotEmpty()) {
            priceRepository.setPriceBatch(clinicId, family, updates, byUid)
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
        val updates = combinations.map { comb ->
            PriceCellUpdate(
                selections = comb,
                price = price,
                base = base,
                perTooth = perTooth
            )
        }

        if (updates.size == 1) {
            val u = updates.first()
            priceRepository.setPrice(clinicId, family, u.selections, u.price, u.base, u.perTooth, byUid)
        } else if (updates.isNotEmpty()) {
            priceRepository.setPriceBatch(clinicId, family, updates, byUid)
        }
    }

    fun markAllAsUsed(
        clinicId: String,
        byUid: String
    ) {
        val family = uiState.value.family ?: return
        val combinations = generateAllSelectionsCombinations(family)
        priceRepository.setActiveBatch(clinicId, family, combinations, true, byUid)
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

    private fun parseSelectionsFromDocId(family: PriceFamily, docId: String): Map<String, String> {
        if (family.dimensionIds.isEmpty()) return emptyMap()
        val suffix = docId.removePrefix(family.id)
        if (suffix.isBlank()) return emptyMap()

        val parts = suffix.split("__").filter { it.isNotBlank() }
        val selections = mutableMapOf<String, String>()
        for (part in parts) {
            val kv = part.split("_")
            if (kv.size == 2) {
                selections[kv[0]] = kv[1]
            }
        }
        return selections
    }

    companion object {
        fun generateCombinationsForDimensionIds(dimensionIds: List<String>): List<Map<String, String>> {
            if (dimensionIds.isEmpty()) return listOf(emptyMap())

            var current = listOf(emptyMap<String, String>())
            for (dimId in dimensionIds) {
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

        fun generateAllSelectionsCombinations(family: PriceFamily): List<Map<String, String>> {
            return generateCombinationsForDimensionIds(family.dimensionIds)
        }

        fun generateAllDocIds(family: PriceFamily): List<String> {
            val combinations = generateAllSelectionsCombinations(family)
            return combinations.map { keyToDocId(canonicalKey(family.id, it, family.dimensionIds)) }
        }
    }
}
