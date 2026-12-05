package com.aoclinic.app.domain.model

import androidx.annotation.StringRes

enum class PricingMode {
    FIXED,
    PER_TOOTH,
    PER_UNIT,
    PER_ARCH,
    STAGED,
    BASE_PLUS_PER_TOOTH
}

data class Bilingual(
    val en: String,
    val ar: String
) {
    fun forLocale(isArabic: Boolean): String = if (isArabic) ar else en
}

data class DimensionValue(
    val id: String,
    @StringRes val labelRes: Int,
    val label: Bilingual = Bilingual("", "")
)

data class Dimension(
    val id: String,
    @StringRes val labelRes: Int,
    val values: List<DimensionValue>,
    val label: Bilingual = Bilingual("", "")
)

data class PriceFamily(
    val id: String,
    val groupId: String,
    @StringRes val nameRes: Int,
    val mode: PricingMode,
    val dimensionIds: List<String>,
    val name: Bilingual = Bilingual("", "")
)

data class PriceGroup(
    val id: String,
    @StringRes val nameRes: Int,
    val order: Int,
    val name: Bilingual = Bilingual("", "")
)

data class PriceRow(
    val familyId: String,
    val key: String,
    val price: Double? = null,
    val base: Double? = null,
    val perTooth: Double? = null,
    val active: Boolean = true,
    val updatedAt: Long = 0L,
    val updatedBy: String = ""
)

data class PriceCellUpdate(
    val selections: Map<String, String>,
    val price: Double? = null,
    val base: Double? = null,
    val perTooth: Double? = null
)

enum class ToothGroup {
    ANTERIOR,
    PREMOLAR,
    MOLAR,
    THIRD_MOLAR,
    PRIMARY_ANTERIOR,
    PRIMARY_MOLAR
}

fun toothGroupOf(fdiNumber: Int): ToothGroup? {
    val quadrant = fdiNumber / 10
    val tooth = fdiNumber % 10

    if (quadrant in 1..4) {
        return when (tooth) {
            1, 2, 3 -> ToothGroup.ANTERIOR
            4, 5 -> ToothGroup.PREMOLAR
            6, 7 -> ToothGroup.MOLAR
            8 -> ToothGroup.THIRD_MOLAR
            else -> null
        }
    } else if (quadrant in 5..8) {
        return when (tooth) {
            1, 2, 3 -> ToothGroup.PRIMARY_ANTERIOR
            4, 5 -> ToothGroup.PRIMARY_MOLAR
            else -> null
        }
    }
    return null
}

fun canonicalKey(familyId: String, selections: Map<String, String>, dimensionIdsInOrder: List<String>): String {
    if (dimensionIdsInOrder.isEmpty()) return familyId
    val sb = StringBuilder(familyId)
    for (dimId in dimensionIdsInOrder) {
        val valId = selections[dimId] ?: ""
        sb.append("|").append(dimId).append("=").append(valId)
    }
    return sb.toString()
}

fun keyToDocId(key: String): String {
    return key.replace("|", "__").replace("=", "_")
}

sealed class PriceResolution {
    data class Priced(val amount: Double, val breakdown: String) : PriceResolution()
    data class NeedsSelection(val missingDimensionIds: List<String>) : PriceResolution()
    data class NoPrice(val missingKey: String) : PriceResolution()
    data class Inactive(val key: String) : PriceResolution()
}

sealed class PriceSyncEvent {
    data class Rejected(val reason: String? = null) : PriceSyncEvent()
}
