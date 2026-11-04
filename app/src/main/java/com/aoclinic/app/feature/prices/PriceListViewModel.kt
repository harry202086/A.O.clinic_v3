package com.aoclinic.app.feature.prices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aoclinic.app.domain.model.PriceCatalog
import com.aoclinic.app.domain.model.PriceFamily
import com.aoclinic.app.domain.model.PriceGroup
import com.aoclinic.app.domain.model.PriceRow
import com.aoclinic.app.domain.model.canonicalKey
import com.aoclinic.app.domain.model.keyToDocId
import com.aoclinic.app.domain.repository.PriceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class FamilyPricedSummary(
    val family: PriceFamily,
    val totalActiveCells: Int,
    val pricedCells: Int
)

data class GroupPricedSummary(
    val group: PriceGroup,
    val families: List<FamilyPricedSummary>
)

data class PriceListUiState(
    val searchQuery: String = "",
    val filterMissingOnly: Boolean = false,
    val groups: List<GroupPricedSummary> = emptyList(),
    val totalPriced: Int = 0,
    val totalActiveCells: Int = 0
)

class PriceListViewModel(
    private val priceRepository: PriceRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _filterMissingOnly = MutableStateFlow(false)

    val uiState: StateFlow<PriceListUiState> = combine(
        priceRepository.rows,
        _searchQuery,
        _filterMissingOnly
    ) { rowsMap, query, missingOnly ->
        buildUiState(rowsMap, query, missingOnly)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PriceListUiState()
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onFilterMissingOnlyChange(missingOnly: Boolean) {
        _filterMissingOnly.value = missingOnly
    }

    private fun buildUiState(
        rowsMap: Map<String, PriceRow>,
        query: String,
        missingOnly: Boolean
    ): PriceListUiState {
        val q = query.trim().lowercase()

        var grandPriced = 0
        var grandTotal = 0

        val groupSummaries = PriceCatalog.GROUPS.mapNotNull { group ->
            val familiesInGroup = PriceCatalog.FAMILIES.filter { it.groupId == group.id }

            val familySummaries = familiesInGroup.mapNotNull { family ->
                val nameEn = family.name.en.lowercase()
                val nameAr = family.name.ar.lowercase()
                val groupNameEn = group.name.en.lowercase()
                val groupNameAr = group.name.ar.lowercase()
                val matchesQuery = q.isEmpty() || nameEn.contains(q) || nameAr.contains(q) ||
                        groupNameEn.contains(q) || groupNameAr.contains(q)

                if (!matchesQuery) return@mapNotNull null

                val activeCellsCount = countActiveCells(family, rowsMap)
                val pricedCellsCount = countPricedCells(family, rowsMap)

                grandTotal += activeCellsCount
                grandPriced += pricedCellsCount

                if (missingOnly && pricedCellsCount >= activeCellsCount) {
                    return@mapNotNull null
                }

                FamilyPricedSummary(
                    family = family,
                    totalActiveCells = activeCellsCount,
                    pricedCells = pricedCellsCount
                )
            }

            if (familySummaries.isEmpty()) null
            else GroupPricedSummary(group = group, families = familySummaries)
        }

        return PriceListUiState(
            searchQuery = query,
            filterMissingOnly = missingOnly,
            groups = groupSummaries,
            totalPriced = grandPriced,
            totalActiveCells = grandTotal
        )
    }

    companion object {
        fun countActiveCells(family: PriceFamily, rowsMap: Map<String, PriceRow>): Int {
            return generateAllDocIds(family).count { docId ->
                val row = rowsMap[docId]
                row?.active != false
            }
        }

        fun countPricedCells(family: PriceFamily, rowsMap: Map<String, PriceRow>): Int {
            return generateAllDocIds(family).count { docId ->
                val row = rowsMap[docId]
                row != null && row.active && (row.price != null || (row.base != null || row.perTooth != null))
            }
        }

        fun generateAllDocIds(family: PriceFamily): List<String> {
            if (family.dimensionIds.isEmpty()) {
                return listOf(keyToDocId(canonicalKey(family.id, emptyMap(), emptyList())))
            }

            var currentCombinations = listOf(emptyMap<String, String>())
            for (dimId in family.dimensionIds) {
                val dim = PriceCatalog.dimensionById(dimId) ?: continue
                val nextCombinations = mutableListOf<Map<String, String>>()
                for (comb in currentCombinations) {
                    for (valObj in dim.values) {
                        nextCombinations.add(comb + (dimId to valObj.id))
                    }
                }
                currentCombinations = nextCombinations
            }

            return currentCombinations.map { selections ->
                keyToDocId(canonicalKey(family.id, selections, family.dimensionIds))
            }
        }
    }
}
