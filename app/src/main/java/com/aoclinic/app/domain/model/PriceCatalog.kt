package com.aoclinic.app.domain.model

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
            label = Bilingual("Tooth group", "مجموعة السن"),
            values = listOf(
                DimensionValue("anterior", Bilingual("Anterior (incisors and canines)", "أمامية (قواطع وأنياب)")),
                DimensionValue("premolar", Bilingual("Premolars", "ضواحك")),
                DimensionValue("molar", Bilingual("Molars", "ضروس"))
            )
        ),
        "tooth_all" to Dimension(
            id = "tooth_all",
            label = Bilingual("Tooth group", "مجموعة السن"),
            values = listOf(
                DimensionValue("anterior", Bilingual("Anterior (incisors and canines)", "أمامية (قواطع وأنياب)")),
                DimensionValue("premolar", Bilingual("Premolars", "ضواحك")),
                DimensionValue("molar", Bilingual("Molars", "ضروس")),
                DimensionValue("third_molar", Bilingual("Third molar", "ضرس عقل")),
                DimensionValue("primary_anterior", Bilingual("Primary anterior", "لبنية أمامية")),
                DimensionValue("primary_molar", Bilingual("Primary molars", "لبنية ضروس"))
            )
        ),
        "tooth_primary" to Dimension(
            id = "tooth_primary",
            label = Bilingual("Tooth group", "مجموعة السن"),
            values = listOf(
                DimensionValue("primary_anterior", Bilingual("Primary anterior", "لبنية أمامية")),
                DimensionValue("primary_molar", Bilingual("Primary molars", "لبنية ضروس"))
            )
        ),
        "stage" to Dimension(
            id = "stage",
            label = Bilingual("Stage", "المرحلة"),
            values = listOf(
                DimensionValue("initial", Bilingual("Initial", "أولى")),
                DimensionValue("interim", Bilingual("Interim", "وسيطة")),
                DimensionValue("final", Bilingual("Final", "نهائية"))
            )
        ),
        "fill_material" to Dimension(
            id = "fill_material",
            label = Bilingual("Material", "الخامة"),
            values = listOf(
                DimensionValue("amalgam", Bilingual("Amalgam", "أملجم")),
                DimensionValue("composite", Bilingual("Composite", "كومبوزيت")),
                DimensionValue("gic", Bilingual("Glass ionomer", "جلاس أيونومر")),
                DimensionValue("rmgic", Bilingual("RMGIC", "جلاس أيونومر معدّل")),
                DimensionValue("temporary", Bilingual("Temporary", "مؤقت"))
            )
        ),
        "fill_extent" to Dimension(
            id = "fill_extent",
            label = Bilingual("Extent", "المدى"),
            values = listOf(
                DimensionValue("one_surface", Bilingual("One surface", "سطح واحد")),
                DimensionValue("two_surfaces", Bilingual("Two surfaces", "سطحين")),
                DimensionValue("three_plus", Bilingual("Three or more surfaces", "3 أسطح فأكثر"))
            )
        ),
        "buildup_material" to Dimension(
            id = "buildup_material",
            label = Bilingual("Material", "الخامة"),
            values = listOf(
                DimensionValue("composite", Bilingual("Composite", "كومبوزيت")),
                DimensionValue("gic", Bilingual("Glass ionomer", "جلاس أيونومر")),
                DimensionValue("amalgam", Bilingual("Amalgam", "أملجم"))
            )
        ),
        "post_type" to Dimension(
            id = "post_type",
            label = Bilingual("Type", "النوع"),
            values = listOf(
                DimensionValue("fiber", Bilingual("Fiber", "فايبر")),
                DimensionValue("cast_metal", Bilingual("Cast metal", "معدن مصبوب"))
            )
        ),
        "veneer_material" to Dimension(
            id = "veneer_material",
            label = Bilingual("Material", "الخامة"),
            values = listOf(
                DimensionValue("composite", Bilingual("Composite", "كومبوزيت")),
                DimensionValue("porcelain", Bilingual("Porcelain", "بورسلين")),
                DimensionValue("emax", Bilingual("e.max", "اي ماكس")),
                DimensionValue("zirconia", Bilingual("Zirconia", "زركون"))
            )
        ),
        "indirect_coverage" to Dimension(
            id = "indirect_coverage",
            label = Bilingual("Coverage", "التغطية"),
            values = listOf(
                DimensionValue("inlay", Bilingual("Inlay", "إنلاي")),
                DimensionValue("onlay", Bilingual("Onlay", "أونلاي")),
                DimensionValue("overlay", Bilingual("Overlay", "أوفرلاي")),
                DimensionValue("endocrown", Bilingual("Endocrown", "إندوكراون"))
            )
        ),
        "indirect_material" to Dimension(
            id = "indirect_material",
            label = Bilingual("Material", "الخامة"),
            values = listOf(
                DimensionValue("composite", Bilingual("Composite", "كومبوزيت")),
                DimensionValue("pmma", Bilingual("PMMA", "PMMA")),
                DimensionValue("emax", Bilingual("e.max", "اي ماكس")),
                DimensionValue("zirconia", Bilingual("Zirconia", "زركون"))
            )
        ),
        "extraction_type" to Dimension(
            id = "extraction_type",
            label = Bilingual("Type", "النوع"),
            values = listOf(
                DimensionValue("simple", Bilingual("Simple", "بسيط")),
                DimensionValue("surgical", Bilingual("Surgical", "جراحي")),
                DimensionValue("retained_root", Bilingual("Retained root", "جذور متبقية"))
            )
        ),
        "impaction_depth" to Dimension(
            id = "impaction_depth",
            label = Bilingual("Depth", "العمق"),
            values = listOf(
                DimensionValue("soft_tissue", Bilingual("Soft tissue", "نسيج رخو")),
                DimensionValue("partial_bony", Bilingual("Partial bony", "عظم جزئي")),
                DimensionValue("full_bony", Bilingual("Full bony", "عظم كامل"))
            )
        ),
        "crown_material" to Dimension(
            id = "crown_material",
            label = Bilingual("Material", "الخامة"),
            values = listOf(
                DimensionValue("pfm", Bilingual("PFM", "PFM")),
                DimensionValue("zirconia_layered", Bilingual("Zirconia layered", "زركون طبقات")),
                DimensionValue("zirconia_monolithic", Bilingual("Zirconia monolithic", "زركون مونوليثك")),
                DimensionValue("emax", Bilingual("e.max", "اي ماكس")),
                DimensionValue("pmma", Bilingual("PMMA temporary", "PMMA مؤقت")),
                DimensionValue("full_metal", Bilingual("Full metal", "معدن كامل"))
            )
        ),
        "arch" to Dimension(
            id = "arch",
            label = Bilingual("Arch", "القوس"),
            values = listOf(
                DimensionValue("upper", Bilingual("Upper", "علوي")),
                DimensionValue("lower", Bilingual("Lower", "سفلي"))
            )
        ),
        "denture_material" to Dimension(
            id = "denture_material",
            label = Bilingual("Material", "الخامة"),
            values = listOf(
                DimensionValue("acrylic_standard", Bilingual("Standard acrylic", "أكريل عادي")),
                DimensionValue("acrylic_premium", Bilingual("Premium acrylic", "أكريل ممتاز")),
                DimensionValue("flexible", Bilingual("Flexible", "مرن"))
            )
        ),
        "partial_material" to Dimension(
            id = "partial_material",
            label = Bilingual("Material", "الخامة"),
            values = listOf(
                DimensionValue("acrylic", Bilingual("Acrylic", "أكريل")),
                DimensionValue("flexible", Bilingual("Flexible", "مرن")),
                DimensionValue("cast_metal", Bilingual("Cast metal framework", "هيكل معدني (Cast)"))
            )
        ),
        "denture_repair_type" to Dimension(
            id = "denture_repair_type",
            label = Bilingual("Type", "النوع"),
            values = listOf(
                DimensionValue("reline", Bilingual("Reline", "إعادة تبطين")),
                DimensionValue("rebase", Bilingual("Rebase", "إعادة قاعدة")),
                DimensionValue("repair_fracture", Bilingual("Fracture repair", "إصلاح كسر")),
                DimensionValue("add_tooth", Bilingual("Add a tooth", "إضافة سن"))
            )
        ),
        "exam_type" to Dimension(
            id = "exam_type",
            label = Bilingual("Type", "النوع"),
            values = listOf(
                DimensionValue("new", Bilingual("New patient exam", "كشف جديد")),
                DimensionValue("followup", Bilingual("Follow-up", "متابعة")),
                DimensionValue("emergency", Bilingual("Emergency", "طوارئ")),
                DimensionValue("consultation", Bilingual("Consultation", "استشارة"))
            )
        ),
        "xray_type" to Dimension(
            id = "xray_type",
            label = Bilingual("Type", "النوع"),
            values = listOf(
                DimensionValue("periapical", Bilingual("Periapical", "أشعة حول الذروة")),
                DimensionValue("bitewing", Bilingual("Bitewing", "أشعة عضّ")),
                DimensionValue("occlusal", Bilingual("Occlusal", "أشعة إطباقية")),
                DimensionValue("panoramic", Bilingual("Panoramic", "أشعة بانورامية")),
                DimensionValue("cephalometric", Bilingual("Cephalometric", "أشعة سيفالومترية")),
                DimensionValue("cbct_small", Bilingual("CBCT small", "CBCT صغير")),
                DimensionValue("cbct_large", Bilingual("CBCT large", "CBCT كبير"))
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
