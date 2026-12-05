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

private val groupNameMap = mapOf(
    com.aoclinic.app.R.string.pc_group_endo to Bilingual("Endodontics", "علاج العصب"),
    com.aoclinic.app.R.string.pc_group_restorative to Bilingual("Restorative", "الحشو والترميم"),
    com.aoclinic.app.R.string.pc_group_surgery to Bilingual("Surgery", "الجراحة"),
    com.aoclinic.app.R.string.pc_group_prosth_fixed to Bilingual("Fixed prosthodontics", "التركيبات الثابتة"),
    com.aoclinic.app.R.string.pc_group_prosth_removable to Bilingual("Removable prosthodontics", "التركيبات المتحركة"),
    com.aoclinic.app.R.string.pc_group_diagnostic to Bilingual("Diagnosis and X-ray", "التشخيص والأشعة"),
    com.aoclinic.app.R.string.pc_group_perio to Bilingual("Periodontics and prevention", "اللثة والوقاية")
)

private val familyNameMap = mapOf(
    com.aoclinic.app.R.string.pc_family_endo_rct to Bilingual("Root canal treatment", "علاج عصب كامل"),
    com.aoclinic.app.R.string.pc_family_endo_retreat to Bilingual("Root canal retreatment", "إعادة علاج عصب"),
    com.aoclinic.app.R.string.pc_family_endo_apexification to Bilingual("Apexification", "إغلاق الذروة"),
    com.aoclinic.app.R.string.pc_family_endo_apexogenesis to Bilingual("Apexogenesis", "استكمال نمو الذروة"),
    com.aoclinic.app.R.string.pc_family_endo_revasc to Bilingual("Revascularization", "إعادة تكوين الأوعية"),
    com.aoclinic.app.R.string.pc_family_vpt_direct_cap to Bilingual("Direct pulp capping", "تغطية لب مباشرة"),
    com.aoclinic.app.R.string.pc_family_vpt_partial_pulpotomy to Bilingual("Partial pulpotomy", "بتر لب جزئي"),
    com.aoclinic.app.R.string.pc_family_vpt_adult_pulpotomy to Bilingual("Adult pulpotomy", "بتر لب كامل للبالغين"),
    com.aoclinic.app.R.string.pc_family_endo_emergency to Bilingual("Emergency pulpectomy", "إسعاف عصب"),
    com.aoclinic.app.R.string.pc_family_endo_extra_canal to Bilingual("Additional canal", "قناة إضافية"),
    com.aoclinic.app.R.string.pc_family_pedo_pulpotomy to Bilingual("Primary tooth pulpotomy", "بتر لب لبني"),
    com.aoclinic.app.R.string.pc_family_pedo_pulpectomy to Bilingual("Primary tooth pulpectomy", "استئصال لب لبني"),
    com.aoclinic.app.R.string.pc_family_apicoectomy to Bilingual("Apicoectomy", "جراحة جذر"),
    com.aoclinic.app.R.string.pc_family_apicoectomy_extra_root to Bilingual("Additional root in apicoectomy", "جذر إضافي في جراحة الجذر"),
    com.aoclinic.app.R.string.pc_family_filling_direct to Bilingual("Direct filling", "حشو مباشر"),
    com.aoclinic.app.R.string.pc_family_build_up to Bilingual("Core build-up", "بناء قلب"),
    com.aoclinic.app.R.string.pc_family_post to Bilingual("Post", "وتد"),
    com.aoclinic.app.R.string.pc_family_veneer to Bilingual("Veneer", "فينير"),
    com.aoclinic.app.R.string.pc_family_indirect_restoration to Bilingual("Indirect restoration", "ترميم غير مباشر"),
    com.aoclinic.app.R.string.pc_family_extraction to Bilingual("Extraction", "خلع"),
    com.aoclinic.app.R.string.pc_family_impacted_extraction to Bilingual("Impacted tooth surgery", "جراحة ضرس منطمر"),
    com.aoclinic.app.R.string.pc_family_crown_single to Bilingual("Single crown", "تاج فردي"),
    com.aoclinic.app.R.string.pc_family_bridge_unit to Bilingual("Bridge unit", "وحدة جسر"),
    com.aoclinic.app.R.string.pc_family_complete_denture to Bilingual("Complete denture", "طقم كامل"),
    com.aoclinic.app.R.string.pc_family_partial_denture to Bilingual("Partial denture", "طقم جزئي"),
    com.aoclinic.app.R.string.pc_family_denture_repair to Bilingual("Denture repair", "تعويضات الأطقم"),
    com.aoclinic.app.R.string.pc_family_exam to Bilingual("Examination", "كشف"),
    com.aoclinic.app.R.string.pc_family_xray to Bilingual("X-ray", "أشعة"),
    com.aoclinic.app.R.string.pc_family_scaling_polish to Bilingual("Scaling and polishing", "تنظيف وتلميع"),
    com.aoclinic.app.R.string.pc_family_deep_scaling to Bilingual("Deep scaling (per quadrant)", "تنظيف عميق (لكل ربع)")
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
    @StringRes val nameRes: Int,
    val mode: PricingMode,
    val dimensionIds: List<String>
) {
    val name: Bilingual get() = familyNameMap[nameRes] ?: Bilingual(id, id)
}

data class PriceGroup(
    val id: String,
    @StringRes val nameRes: Int,
    val order: Int
) {
    val name: Bilingual get() = groupNameMap[nameRes] ?: Bilingual(id, id)
}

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
