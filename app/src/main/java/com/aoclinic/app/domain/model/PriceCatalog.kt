package com.aoclinic.app.domain.model

import com.aoclinic.app.R

const val CATALOG_VERSION = 2

object PriceCatalog {

    val GROUPS = listOf(
        PriceGroup("endo", Bilingual("Endodontics", "علاج العصب"), 1),
        PriceGroup("restorative", Bilingual("Restorative", "الحشو والترميم"), 2),
        PriceGroup("surgery", Bilingual("Surgery", "الجراحة"), 3),
        PriceGroup("prosth_fixed", Bilingual("Fixed prosthodontics", "التركيبات الثابتة"), 4),
        PriceGroup("prosth_removable", Bilingual("Removable prosthodontics", "التركيبات المتحركة"), 5),
        PriceGroup("diagnostic", Bilingual("Diagnosis and X-ray", "التشخيص والأشعة"), 6),
        PriceGroup("perio", Bilingual("Periodontics and prevention", "اللثة والوقاية"), 7)
    )

    val DIMENSIONS = mapOf(
        "tooth3" to Dimension(
            id = "tooth3",
            labelRes = R.string.pc_dim_tooth3,
            values = listOf(
                DimensionValue("anterior", R.string.pc_val_tooth3_anterior),
                DimensionValue("premolar", R.string.pc_val_tooth3_premolar),
                DimensionValue("molar", R.string.pc_val_tooth3_molar)
            )
        ),
        "tooth_all" to Dimension(
            id = "tooth_all",
            labelRes = R.string.pc_dim_tooth_all,
            values = listOf(
                DimensionValue("anterior", R.string.pc_val_tooth_all_anterior),
                DimensionValue("premolar", R.string.pc_val_tooth_all_premolar),
                DimensionValue("molar", R.string.pc_val_tooth_all_molar),
                DimensionValue("third_molar", R.string.pc_val_tooth_all_third_molar),
                DimensionValue("primary_anterior", R.string.pc_val_tooth_all_primary_anterior),
                DimensionValue("primary_molar", R.string.pc_val_tooth_all_primary_molar)
            )
        ),
        "tooth_primary" to Dimension(
            id = "tooth_primary",
            labelRes = R.string.pc_dim_tooth_primary,
            values = listOf(
                DimensionValue("primary_anterior", R.string.pc_val_tooth_primary_primary_anterior),
                DimensionValue("primary_molar", R.string.pc_val_tooth_primary_primary_molar)
            )
        ),
        "stage" to Dimension(
            id = "stage",
            labelRes = R.string.pc_dim_stage,
            values = listOf(
                DimensionValue("initial", R.string.pc_val_stage_initial),
                DimensionValue("interim", R.string.pc_val_stage_interim),
                DimensionValue("final", R.string.pc_val_stage_final)
            )
        ),
        "fill_material" to Dimension(
            id = "fill_material",
            labelRes = R.string.pc_dim_fill_material,
            values = listOf(
                DimensionValue("amalgam", R.string.pc_val_fill_material_amalgam),
                DimensionValue("composite", R.string.pc_val_fill_material_composite),
                DimensionValue("gic", R.string.pc_val_fill_material_gic),
                DimensionValue("rmgic", R.string.pc_val_fill_material_rmgic),
                DimensionValue("temporary", R.string.pc_val_fill_material_temporary)
            )
        ),
        "fill_extent" to Dimension(
            id = "fill_extent",
            labelRes = R.string.pc_dim_fill_extent,
            values = listOf(
                DimensionValue("one_surface", R.string.pc_val_fill_extent_one_surface),
                DimensionValue("two_surfaces", R.string.pc_val_fill_extent_two_surfaces),
                DimensionValue("three_plus", R.string.pc_val_fill_extent_three_plus)
            )
        ),
        "buildup_material" to Dimension(
            id = "buildup_material",
            labelRes = R.string.pc_dim_buildup_material,
            values = listOf(
                DimensionValue("composite", R.string.pc_val_buildup_material_composite),
                DimensionValue("gic", R.string.pc_val_buildup_material_gic),
                DimensionValue("amalgam", R.string.pc_val_buildup_material_amalgam)
            )
        ),
        "post_type" to Dimension(
            id = "post_type",
            labelRes = R.string.pc_dim_post_type,
            values = listOf(
                DimensionValue("fiber", R.string.pc_val_post_type_fiber),
                DimensionValue("cast_metal", R.string.pc_val_post_type_cast_metal)
            )
        ),
        "veneer_material" to Dimension(
            id = "veneer_material",
            labelRes = R.string.pc_dim_veneer_material,
            values = listOf(
                DimensionValue("composite", R.string.pc_val_veneer_material_composite),
                DimensionValue("porcelain", R.string.pc_val_veneer_material_porcelain),
                DimensionValue("emax", R.string.pc_val_veneer_material_emax),
                DimensionValue("zirconia", R.string.pc_val_veneer_material_zirconia)
            )
        ),
        "indirect_coverage" to Dimension(
            id = "indirect_coverage",
            labelRes = R.string.pc_dim_indirect_coverage,
            values = listOf(
                DimensionValue("inlay", R.string.pc_val_indirect_coverage_inlay),
                DimensionValue("onlay", R.string.pc_val_indirect_coverage_onlay),
                DimensionValue("overlay", R.string.pc_val_indirect_coverage_overlay),
                DimensionValue("endocrown", R.string.pc_val_indirect_coverage_endocrown)
            )
        ),
        "indirect_material" to Dimension(
            id = "indirect_material",
            labelRes = R.string.pc_dim_indirect_material,
            values = listOf(
                DimensionValue("composite", R.string.pc_val_indirect_material_composite),
                DimensionValue("pmma", R.string.pc_val_indirect_material_pmma),
                DimensionValue("emax", R.string.pc_val_indirect_material_emax),
                DimensionValue("zirconia", R.string.pc_val_indirect_material_zirconia)
            )
        ),
        "extraction_type" to Dimension(
            id = "extraction_type",
            labelRes = R.string.pc_dim_extraction_type,
            values = listOf(
                DimensionValue("simple", R.string.pc_val_extraction_type_simple),
                DimensionValue("surgical", R.string.pc_val_extraction_type_surgical),
                DimensionValue("retained_root", R.string.pc_val_extraction_type_retained_root)
            )
        ),
        "impaction_depth" to Dimension(
            id = "impaction_depth",
            labelRes = R.string.pc_dim_impaction_depth,
            values = listOf(
                DimensionValue("soft_tissue", R.string.pc_val_impaction_depth_soft_tissue),
                DimensionValue("partial_bony", R.string.pc_val_impaction_depth_partial_bony),
                DimensionValue("full_bony", R.string.pc_val_impaction_depth_full_bony)
            )
        ),
        "crown_material" to Dimension(
            id = "crown_material",
            labelRes = R.string.pc_dim_crown_material,
            values = listOf(
                DimensionValue("pfm", R.string.pc_val_crown_material_pfm),
                DimensionValue("zirconia_layered", R.string.pc_val_crown_material_zirconia_layered),
                DimensionValue("zirconia_monolithic", R.string.pc_val_crown_material_zirconia_monolithic),
                DimensionValue("emax", R.string.pc_val_crown_material_emax),
                DimensionValue("pmma", R.string.pc_val_crown_material_pmma),
                DimensionValue("full_metal", R.string.pc_val_crown_material_full_metal)
            )
        ),
        "arch" to Dimension(
            id = "arch",
            labelRes = R.string.pc_dim_arch,
            values = listOf(
                DimensionValue("upper", R.string.pc_val_arch_upper),
                DimensionValue("lower", R.string.pc_val_arch_lower)
            )
        ),
        "denture_material" to Dimension(
            id = "denture_material",
            labelRes = R.string.pc_dim_denture_material,
            values = listOf(
                DimensionValue("acrylic_standard", R.string.pc_val_denture_material_acrylic_standard),
                DimensionValue("acrylic_premium", R.string.pc_val_denture_material_acrylic_premium),
                DimensionValue("flexible", R.string.pc_val_denture_material_flexible)
            )
        ),
        "partial_material" to Dimension(
            id = "partial_material",
            labelRes = R.string.pc_dim_partial_material,
            values = listOf(
                DimensionValue("acrylic", R.string.pc_val_partial_material_acrylic),
                DimensionValue("flexible", R.string.pc_val_partial_material_flexible),
                DimensionValue("cast_metal", R.string.pc_val_partial_material_cast_metal)
            )
        ),
        "denture_repair_type" to Dimension(
            id = "denture_repair_type",
            labelRes = R.string.pc_dim_denture_repair_type,
            values = listOf(
                DimensionValue("reline", R.string.pc_val_denture_repair_type_reline),
                DimensionValue("rebase", R.string.pc_val_denture_repair_type_rebase),
                DimensionValue("repair_fracture", R.string.pc_val_denture_repair_type_repair_fracture),
                DimensionValue("add_tooth", R.string.pc_val_denture_repair_type_add_tooth)
            )
        ),
        "exam_type" to Dimension(
            id = "exam_type",
            labelRes = R.string.pc_dim_exam_type,
            values = listOf(
                DimensionValue("new", R.string.pc_val_exam_type_new),
                DimensionValue("followup", R.string.pc_val_exam_type_followup),
                DimensionValue("emergency", R.string.pc_val_exam_type_emergency),
                DimensionValue("consultation", R.string.pc_val_exam_type_consultation)
            )
        ),
        "xray_type" to Dimension(
            id = "xray_type",
            labelRes = R.string.pc_dim_xray_type,
            values = listOf(
                DimensionValue("periapical", R.string.pc_val_xray_type_periapical),
                DimensionValue("bitewing", R.string.pc_val_xray_type_bitewing),
                DimensionValue("occlusal", R.string.pc_val_xray_type_occlusal),
                DimensionValue("panoramic", R.string.pc_val_xray_type_panoramic),
                DimensionValue("cephalometric", R.string.pc_val_xray_type_cephalometric),
                DimensionValue("cbct_small", R.string.pc_val_xray_type_cbct_small),
                DimensionValue("cbct_large", R.string.pc_val_xray_type_cbct_large)
            )
        )
    )

    val FAMILIES = listOf(
        PriceFamily("endo_rct", "endo", Bilingual("Root canal treatment", "علاج عصب كامل"), PricingMode.FIXED, listOf("tooth3")),
        PriceFamily("endo_retreat", "endo", Bilingual("Root canal retreatment", "إعادة علاج عصب"), PricingMode.FIXED, listOf("tooth3")),
        PriceFamily("endo_apexification", "endo", Bilingual("Apexification", "إغلاق الذروة"), PricingMode.STAGED, listOf("stage", "tooth3")),
        PriceFamily("endo_apexogenesis", "endo", Bilingual("Apexogenesis", "استكمال نمو الذروة"), PricingMode.FIXED, listOf("tooth3")),
        PriceFamily("endo_revasc", "endo", Bilingual("Revascularization", "إعادة تكوين الأوعية"), PricingMode.STAGED, listOf("stage", "tooth3")),
        PriceFamily("vpt_direct_cap", "endo", Bilingual("Direct pulp capping", "تغطية لب مباشرة"), PricingMode.FIXED, listOf("tooth3")),
        PriceFamily("vpt_partial_pulpotomy", "endo", Bilingual("Partial pulpotomy", "بتر لب جزئي"), PricingMode.FIXED, listOf("tooth3")),
        PriceFamily("vpt_adult_pulpotomy", "endo", Bilingual("Adult pulpotomy", "بتر لب كامل للبالغين"), PricingMode.FIXED, listOf("tooth3")),
        PriceFamily("endo_emergency", "endo", Bilingual("Emergency pulpectomy", "إسعاف عصب"), PricingMode.FIXED, listOf("tooth3")),
        PriceFamily("endo_extra_canal", "endo", Bilingual("Additional canal", "قناة إضافية"), PricingMode.FIXED, emptyList()),
        PriceFamily("pedo_pulpotomy", "endo", Bilingual("Primary tooth pulpotomy", "بتر لب لبني"), PricingMode.FIXED, listOf("tooth_primary")),
        PriceFamily("pedo_pulpectomy", "endo", Bilingual("Primary tooth pulpectomy", "استئصال لب لبني"), PricingMode.FIXED, listOf("tooth_primary")),
        PriceFamily("apicoectomy", "endo", Bilingual("Apicoectomy", "جراحة جذر"), PricingMode.FIXED, listOf("tooth3")),
        PriceFamily("apicoectomy_extra_root", "endo", Bilingual("Additional root in apicoectomy", "جذر إضافي في جراحة الجذر"), PricingMode.FIXED, emptyList()),

        PriceFamily("filling_direct", "restorative", Bilingual("Direct filling", "حشو مباشر"), PricingMode.FIXED, listOf("fill_material", "fill_extent")),
        PriceFamily("build_up", "restorative", Bilingual("Core build-up", "بناء قلب"), PricingMode.FIXED, listOf("buildup_material")),
        PriceFamily("post", "restorative", Bilingual("Post", "وتد"), PricingMode.FIXED, listOf("post_type")),
        PriceFamily("veneer", "restorative", Bilingual("Veneer", "فينير"), PricingMode.PER_TOOTH, listOf("veneer_material")),
        PriceFamily("indirect_restoration", "restorative", Bilingual("Indirect restoration", "ترميم غير مباشر"), PricingMode.PER_TOOTH, listOf("indirect_coverage", "indirect_material")),

        PriceFamily("extraction", "surgery", Bilingual("Extraction", "خلع"), PricingMode.FIXED, listOf("extraction_type", "tooth_all")),
        PriceFamily("impacted_extraction", "surgery", Bilingual("Impacted tooth surgery", "جراحة ضرس منطمر"), PricingMode.FIXED, listOf("impaction_depth")),

        PriceFamily("crown_single", "prosth_fixed", Bilingual("Single crown", "تاج فردي"), PricingMode.PER_TOOTH, listOf("crown_material")),
        PriceFamily("bridge_unit", "prosth_fixed", Bilingual("Bridge unit", "وحدة جسر"), PricingMode.PER_UNIT, listOf("crown_material")),

        PriceFamily("complete_denture", "prosth_removable", Bilingual("Complete denture", "طقم كامل"), PricingMode.PER_ARCH, listOf("denture_material", "arch")),
        PriceFamily("partial_denture", "prosth_removable", Bilingual("Partial denture", "طقم جزئي"), PricingMode.BASE_PLUS_PER_TOOTH, listOf("partial_material")),
        PriceFamily("denture_repair", "prosth_removable", Bilingual("Denture repair", "تعويضات الأطقم"), PricingMode.FIXED, listOf("denture_repair_type")),

        PriceFamily("exam", "diagnostic", Bilingual("Examination", "كشف"), PricingMode.FIXED, listOf("exam_type")),
        PriceFamily("xray", "diagnostic", Bilingual("X-ray", "أشعة"), PricingMode.FIXED, listOf("xray_type")),

        PriceFamily("scaling_polish", "perio", Bilingual("Scaling and polishing", "تنظيف وتلميع"), PricingMode.FIXED, emptyList()),
        PriceFamily("deep_scaling", "perio", Bilingual("Deep scaling (per quadrant)", "تنظيف عميق (لكل ربع)"), PricingMode.PER_UNIT, emptyList())
    )

    fun familyById(id: String): PriceFamily? = FAMILIES.firstOrNull { it.id == id }

    fun groupById(id: String): PriceGroup? = GROUPS.firstOrNull { it.id == id }

    fun dimensionById(id: String): Dimension? = DIMENSIONS[id]

    data class CatalogSelfCheck(
        val familyCount: Int,
        val dimensionCount: Int,
        val totalCellCount: Int
    )

    fun catalogSelfCheck(): CatalogSelfCheck {
        var cellCount = 0
        for (f in FAMILIES) {
            if (f.dimensionIds.isEmpty()) {
                cellCount += 1
            } else {
                var familyCells = 1
                for (dimId in f.dimensionIds) {
                    val dim = DIMENSIONS[dimId]
                    val valuesCount = dim?.values?.size ?: 0
                    familyCells *= valuesCount
                }
                cellCount += familyCells
            }
        }
        return CatalogSelfCheck(
            familyCount = FAMILIES.size,
            dimensionCount = DIMENSIONS.size,
            totalCellCount = cellCount
        )
    }
}
