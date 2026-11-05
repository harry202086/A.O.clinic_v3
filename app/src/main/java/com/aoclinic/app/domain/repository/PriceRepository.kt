package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.PriceCellUpdate
import com.aoclinic.app.domain.model.PriceFamily
import com.aoclinic.app.domain.model.PriceRow
import com.aoclinic.app.domain.model.PriceSyncEvent
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface PriceRepository {
    val rows: StateFlow<Map<String, PriceRow>>
    val isLoaded: StateFlow<Boolean>
    val syncEvents: SharedFlow<PriceSyncEvent>

    fun startObserving(clinicId: String)
    fun stopObserving()

    fun setPrice(
        clinicId: String,
        family: PriceFamily,
        selections: Map<String, String>,
        price: Double?,
        base: Double?,
        perTooth: Double?,
        byUid: String
    )

    fun setPriceBatch(
        clinicId: String,
        family: PriceFamily,
        updates: List<PriceCellUpdate>,
        byUid: String
    )

    fun setActive(
        clinicId: String,
        family: PriceFamily,
        selections: Map<String, String>,
        active: Boolean,
        byUid: String
    )

    fun setActiveBatch(
        clinicId: String,
        family: PriceFamily,
        selectionsList: List<Map<String, String>>,
        active: Boolean,
        byUid: String
    )
}
