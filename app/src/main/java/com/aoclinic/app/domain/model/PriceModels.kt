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

private val labelMap = mapOf(
    com.aoclinic.app.R.string.pc_dim_tooth3 to Bilingual("Tooth group", "مجموعة السن"),
    com.aoclinic.app.R.string.pc_dim_tooth_all to Bilingual("Tooth group", "مجموعة السن"),
    com.aoclinic.app.R.string.pc_dim_tooth_primary to Bilingual("Tooth group", "مجموعة السن"),
    com.aoclinic.app.R.string.pc_dim_stage to Bilingual("Stage", "المرحلة"),
    com.aoclinic.app.R.string.pc_dim_fill_material to Bilingual("Material", "الخامة"),
    com.aoclinic.app.R.string.pc_dim_fill_extent to Bilingual("Extent", "المدى"),
    com.aoclinic.app.R.string.pc_dim_buildup_material to Bilingual("Material", "الخامة"),
    com.aoclinic.app.R.string.pc_dim_post_type to Bilingual("Type", "النوع"),
    com.aoclinic.app.R.string.pc_dim_veneer_material to Bilingual("Material", "الخامة"),
    com.aoclinic.app.R.string.pc_dim_indirect_coverage to Bilingual("Coverage", "التغطية"),
    com.aoclinic.app.R.string.pc_dim_indirect_material to Bilingual("Material", "الخامة"),
    com.aoclinic.app.R.string.pc_dim_extraction_type to Bilingual("Type", "النوع"),
    com.aoclinic.app.R.string.pc_dim_impaction_depth to Bilingual("Depth", "العمق"),
    com.aoclinic.app.R.string.pc_dim_crown_material to Bilingual("Material", "الخامة"),
    com.aoclinic.app.R.string.pc_dim_arch to Bilingual("Arch", "القوس"),
    com.aoclinic.app.R.string.pc_dim_denture_material to Bilingual("Material", "الخامة"),
    com.aoclinic.app.R.string.pc_dim_partial_material to Bilingual("Material", "الخامة"),
    com.aoclinic.app.R.string.pc_dim_denture_repair_type to Bilingual("Type", "النوع"),
    com.aoclinic.app.R.string.pc_dim_exam_type to Bilingual("Type", "النوع"),
    com.aoclinic.app.R.string.pc_dim_xray_type to Bilingual("Type", "النوع"),

    com.aoclinic.app.R.string.pc_val_tooth3_anterior to Bilingual("Anterior (incisors and canines)", "أمامية (قواطع وأنياب)"),
    com.aoclinic.app.R.string.pc_val_tooth3_premolar to Bilingual("Premolars", "ضواحك"),
    com.aoclinic.app.R.string.pc_val_tooth3_molar to Bilingual("Molars", "ضروس"),

    com.aoclinic.app.R.string.pc_val_tooth_all_anterior to Bilingual("Anterior (incisors and canines)", "أمامية (قواطع وأنياب)"),
    com.aoclinic.app.R.string.pc_val_tooth_all_premolar to Bilingual("Premolars", "ضواحك"),
    com.aoclinic.app.R.string.pc_val_tooth_all_molar to Bilingual("Molars", "ضروس"),
    com.aoclinic.app.R.string.pc_val_tooth_all_third_molar to Bilingual("Third molar", "ضرس عقل"),
    com.aoclinic.app.R.string.pc_val_tooth_all_primary_anterior to Bilingual("Primary anterior", "لبنية أمامية"),
    com.aoclinic.app.R.string.pc_val_tooth_all_primary_molar to Bilingual("Primary molars", "لبنية ضروس"),

    com.aoclinic.app.R.string.pc_val_tooth_primary_primary_anterior to Bilingual("Primary anterior", "لبنية أمامية"),
    com.aoclinic.app.R.string.pc_val_tooth_primary_primary_molar to Bilingual("Primary molars", "لبنية ضروس"),

    com.aoclinic.app.R.string.pc_val_stage_initial to Bilingual("Initial", "أولى"),
    com.aoclinic.app.R.string.pc_val_stage_interim to Bilingual("Interim", "وسيطة"),
    com.aoclinic.app.R.string.pc_val_stage_final to Bilingual("Final", "نهائية"),

    com.aoclinic.app.R.string.pc_val_fill_material_amalgam to Bilingual("Amalgam", "أملجم"),
    com.aoclinic.app.R.string.pc_val_fill_material_composite to Bilingual("Composite", "كومبوزيت"),
    com.aoclinic.app.R.string.pc_val_fill_material_gic to Bilingual("Glass ionomer", "جلاس أيونومر"),
    com.aoclinic.app.R.string.pc_val_fill_material_rmgic to Bilingual("RMGIC", "جلاس أيونومر معدّل"),
    com.aoclinic.app.R.string.pc_val_fill_material_temporary to Bilingual("Temporary", "مؤقت"),

    com.aoclinic.app.R.string.pc_val_fill_extent_one_surface to Bilingual("One surface", "سطح واحد"),
    com.aoclinic.app.R.string.pc_val_fill_extent_two_surfaces to Bilingual("Two surfaces", "سطحين"),
    com.aoclinic.app.R.string.pc_val_fill_extent_three_plus to Bilingual("Three or more surfaces", "3 أسطح فأكثر"),

    com.aoclinic.app.R.string.pc_val_buildup_material_composite to Bilingual("Composite", "كومبوزيت"),
    com.aoclinic.app.R.string.pc_val_buildup_material_gic to Bilingual("Glass ionomer", "جلاس أيونومر"),
    com.aoclinic.app.R.string.pc_val_buildup_material_amalgam to Bilingual("Amalgam", "أملجم"),

    com.aoclinic.app.R.string.pc_val_post_type_fiber to Bilingual("Fiber", "فايبر"),
    com.aoclinic.app.R.string.pc_val_post_type_cast_metal to Bilingual("Cast metal", "معدن مصبوب"),

    com.aoclinic.app.R.string.pc_val_veneer_material_composite to Bilingual("Composite", "كومبوزيت"),
    com.aoclinic.app.R.string.pc_val_veneer_material_porcelain to Bilingual("Porcelain", "بورسلين"),
    com.aoclinic.app.R.string.pc_val_veneer_material_emax to Bilingual("e.max", "اي ماكس"),
    com.aoclinic.app.R.string.pc_val_veneer_material_zirconia to Bilingual("Zirconia", "زركون"),

    com.aoclinic.app.R.string.pc_val_indirect_coverage_inlay to Bilingual("Inlay", "إنلاي"),
    com.aoclinic.app.R.string.pc_val_indirect_coverage_onlay to Bilingual("Onlay", "أونلاي"),
    com.aoclinic.app.R.string.pc_val_indirect_coverage_overlay to Bilingual("Overlay", "أوفرلاي"),
    com.aoclinic.app.R.string.pc_val_indirect_coverage_endocrown to Bilingual("Endocrown", "إندوكراون"),

    com.aoclinic.app.R.string.pc_val_indirect_material_composite to Bilingual("Composite", "كومبوزيت"),
    com.aoclinic.app.R.string.pc_val_indirect_material_pmma to Bilingual("PMMA", "PMMA"),
    com.aoclinic.app.R.string.pc_val_indirect_material_emax to Bilingual("e.max", "اي ماكس"),
    com.aoclinic.app.R.string.pc_val_indirect_material_zirconia to Bilingual("Zirconia", "زركون"),

    com.aoclinic.app.R.string.pc_val_extraction_type_simple to Bilingual("Simple", "بسيط"),
    com.aoclinic.app.R.string.pc_val_extraction_type_surgical to Bilingual("Surgical", "جراحي"),
    com.aoclinic.app.R.string.pc_val_extraction_type_retained_root to Bilingual("Retained root", "جذور متبقية"),

    com.aoclinic.app.R.string.pc_val_impaction_depth_soft_tissue to Bilingual("Soft tissue", "نسيج رخو"),
    com.aoclinic.app.R.string.pc_val_impaction_depth_partial_bony to Bilingual("Partial bony", "عظم جزئي"),
    com.aoclinic.app.R.string.pc_val_impaction_depth_full_bony to Bilingual("Full bony", "عظم كامل"),

    com.aoclinic.app.R.string.pc_val_crown_material_pfm to Bilingual("PFM", "PFM"),
    com.aoclinic.app.R.string.pc_val_crown_material_zirconia_layered to Bilingual("Zirconia layered", "زركون طبقات"),
    com.aoclinic.app.R.string.pc_val_crown_material_zirconia_monolithic to Bilingual("Zirconia monolithic", "زركون مونوليثك"),
    com.aoclinic.app.R.string.pc_val_crown_material_emax to Bilingual("e.max", "اي ماكس"),
    com.aoclinic.app.R.string.pc_val_crown_material_pmma to Bilingual("PMMA temporary", "PMMA مؤقت"),
    com.aoclinic.app.R.string.pc_val_crown_material_full_metal to Bilingual("Full metal", "معدن كامل"),

    com.aoclinic.app.R.string.pc_val_arch_upper to Bilingual("Upper", "علوي"),
    com.aoclinic.app.R.string.pc_val_arch_lower to Bilingual("Lower", "سفلي"),

    com.aoclinic.app.R.string.pc_val_denture_material_acrylic_standard to Bilingual("Standard acrylic", "أكريل عادي"),
    com.aoclinic.app.R.string.pc_val_denture_material_acrylic_premium to Bilingual("Premium acrylic", "أكريل ممتاز"),
    com.aoclinic.app.R.string.pc_val_denture_material_flexible to Bilingual("Flexible", "مرن"),

    com.aoclinic.app.R.string.pc_val_partial_material_acrylic to Bilingual("Acrylic", "أكريل"),
    com.aoclinic.app.R.string.pc_val_partial_material_flexible to Bilingual("Flexible", "مرن"),
    com.aoclinic.app.R.string.pc_val_partial_material_cast_metal to Bilingual("Cast metal framework", "هيكل معدني (Cast)"),

    com.aoclinic.app.R.string.pc_val_denture_repair_type_reline to Bilingual("Reline", "إعادة تبطين"),
    com.aoclinic.app.R.string.pc_val_denture_repair_type_rebase to Bilingual("Rebase", "إعادة قاعدة"),
    com.aoclinic.app.R.string.pc_val_denture_repair_type_repair_fracture to Bilingual("Fracture repair", "إصلاح كسر"),
    com.aoclinic.app.R.string.pc_val_denture_repair_type_add_tooth to Bilingual("Add a tooth", "إضافة سن"),

    com.aoclinic.app.R.string.pc_val_exam_type_new to Bilingual("New patient exam", "كشف جديد"),
    com.aoclinic.app.R.string.pc_val_exam_type_followup to Bilingual("Follow-up", "متابعة"),
    com.aoclinic.app.R.string.pc_val_exam_type_emergency to Bilingual("Emergency", "طوارئ"),
    com.aoclinic.app.R.string.pc_val_exam_type_consultation to Bilingual("Consultation", "استشارة"),

    com.aoclinic.app.R.string.pc_val_xray_type_periapical to Bilingual("Periapical", "أشعة حول الذروة"),
    com.aoclinic.app.R.string.pc_val_xray_type_bitewing to Bilingual("Bitewing", "أشعة عضّ"),
    com.aoclinic.app.R.string.pc_val_xray_type_occlusal to Bilingual("Occlusal", "أشعة إطباقية"),
    com.aoclinic.app.R.string.pc_val_xray_type_panoramic to Bilingual("Panoramic", "أشعة بانورامية"),
    com.aoclinic.app.R.string.pc_val_xray_type_cephalometric to Bilingual("Cephalometric", "أشعة سيفالومترية"),
    com.aoclinic.app.R.string.pc_val_xray_type_cbct_small to Bilingual("CBCT small", "CBCT صغير"),
    com.aoclinic.app.R.string.pc_val_xray_type_cbct_large to Bilingual("CBCT large", "CBCT كبير")
)

data class DimensionValue(
    val id: String,
    @StringRes val labelRes: Int
) {
    val label: Bilingual get() = labelMap[labelRes] ?: Bilingual(id, id)
}

data class Dimension(
    val id: String,
    @StringRes val labelRes: Int,
    val values: List<DimensionValue>
) {
    val label: Bilingual get() = labelMap[labelRes] ?: Bilingual(id, id)
}

data class PriceFamily(
    val id: String,
    val groupId: String,
    val name: Bilingual,
    val mode: PricingMode,
    val dimensionIds: List<String>
)

data class PriceGroup(
    val id: String,
    val name: Bilingual,
    val order: Int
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
