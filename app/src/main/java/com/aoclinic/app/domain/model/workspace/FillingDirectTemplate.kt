package com.aoclinic.app.domain.model.workspace

import com.aoclinic.app.domain.model.Bilingual
import com.aoclinic.app.domain.model.PriceCatalog
import com.aoclinic.app.domain.model.ToothKnowledge

val FILLING_DIRECT_TEMPLATE = WorkspaceTemplate(
    key = "filling_direct_v1",
    familyIds = listOf("filling_direct"),
    sections = listOf(
        WorkspaceSection(
            id = "main",
            title = Bilingual("What is being done", "ما يتم عمله"),
            fields = listOf(
                WorkspaceField(
                    id = "surfaces",
                    title = Bilingual("Surfaces", "الأسطح"),
                    type = WorkspaceFieldType.CHIPS_MULTI,
                    required = true,
                    optionsFor = { ctx ->
                        val isAnt = ctx.teeth.all { ToothKnowledge.isAnterior(it) }
                        val occlusalLabel = if (isAnt) Bilingual("Incisal", "قاطع") else Bilingual("Occlusal", "إطباقي")
                        listOf(
                            WorkspaceOption("M", Bilingual("Mesial", "إنسي")),
                            WorkspaceOption("D", Bilingual("Distal", "وحشي")),
                            WorkspaceOption("O", occlusalLabel),
                            WorkspaceOption("B", Bilingual("Buccal", "دهليزي")),
                            WorkspaceOption("L", Bilingual("Lingual", "لساني"))
                        )
                    }
                ),
                WorkspaceField(
                    id = "material",
                    title = Bilingual("Material", "خامة الحشو"),
                    type = WorkspaceFieldType.CHIPS_SINGLE,
                    required = true,
                    optionsFor = { ctx ->
                        val dim = PriceCatalog.dimensionById("fill_material")
                        val options = dim?.values?.map { v ->
                            WorkspaceOption(v.id, v.label)
                        } ?: emptyList()

                        val isAnt = ctx.teeth.all { ToothKnowledge.isAnterior(it) }
                        if (isAnt) {
                            options.filter { it.id != "amalgam" }
                        } else options
                    }
                ),
                WorkspaceField(
                    id = "shade",
                    title = Bilingual("Shade", "الدرجة (Shade)"),
                    type = WorkspaceFieldType.CHIPS_SINGLE,
                    remember = false,
                    visibleWhen = { _, data ->
                        val mat = data["material"] as? String ?: ""
                        mat.contains("composite") || mat.contains("rmgic") || mat == "gi"
                    },
                    options = listOf("A1", "A2", "A3", "A3.5", "A4", "B1", "B2", "C1", "C2", "D2", "Other").map {
                        WorkspaceOption(it.lowercase(), Bilingual(it, it))
                    }
                )
            )
        ),
        WorkspaceSection(
            id = "prep",
            title = Bilingual("Preparation", "التحضير والتخدير"),
            fields = listOf(
                WorkspaceField(
                    id = "anesthesiaType",
                    title = Bilingual("Anesthesia type", "نوع التخدير"),
                    type = WorkspaceFieldType.CHIPS_SINGLE,
                    remember = true,
                    options = listOf(
                        WorkspaceOption("none", Bilingual("None", "بدون")),
                        WorkspaceOption("topical", Bilingual("Topical", "موضعي سطحي")),
                        WorkspaceOption("infiltration", Bilingual("Infiltration", "ارتشاحي")),
                        WorkspaceOption("block", Bilingual("Nerve block", "ناحي (Block)")),
                        WorkspaceOption("intraligamentary", Bilingual("Intraligamentary", "داخل الرباط"))
                    )
                ),
                WorkspaceField(
                    id = "anesthesiaAgent",
                    title = Bilingual("Anesthesia agent", "نوع المادة المخدرة"),
                    type = WorkspaceFieldType.CHIPS_SINGLE,
                    remember = true,
                    visibleWhen = { _, data -> (data["anesthesiaType"] as? String) != "none" && data["anesthesiaType"] != null },
                    options = listOf(
                        WorkspaceOption("lido", Bilingual("Lidocaine 2% with epi", "ليدوكايين 2% مع إبينفرين")),
                        WorkspaceOption("arti", Bilingual("Articaine 4%", "أرتيكايين 4%")),
                        WorkspaceOption("mepi", Bilingual("Mepivacaine 3%", "ميبيفاكايين 3%")),
                        WorkspaceOption("prilo", Bilingual("Prilocaine", "بريلوكايين")),
                        WorkspaceOption("other", Bilingual("Other", "أخرى"))
                    )
                ),
                WorkspaceField(
                    id = "carpules",
                    title = Bilingual("Carpules", "عدد الكاربولات"),
                    type = WorkspaceFieldType.NUMBER_CHIPS,
                    remember = true,
                    visibleWhen = { _, data -> (data["anesthesiaType"] as? String) != "none" && data["anesthesiaType"] != null },
                    options = listOf(0.5, 1.0, 1.5, 2.0, 3.0).map {
                        WorkspaceOption(it.toString(), Bilingual(it.toString(), it.toString()))
                    }
                ),
                WorkspaceField(
                    id = "isolation",
                    title = Bilingual("Isolation", "العزل"),
                    type = WorkspaceFieldType.CHIPS_SINGLE,
                    remember = true,
                    options = listOf(
                        WorkspaceOption("rubber_dam", Bilingual("Rubber dam", "رابر دام")),
                        WorkspaceOption("cotton_rolls", Bilingual("Cotton rolls", "قطن")),
                        WorkspaceOption("dry_guard", Bilingual("Dry guard", "Dry guard")),
                        WorkspaceOption("none", Bilingual("None", "بدون"))
                    )
                ),
                WorkspaceField(
                    id = "cariesDepth",
                    title = Bilingual("Caries depth", "عمق النخر"),
                    type = WorkspaceFieldType.CHIPS_SINGLE,
                    options = listOf(
                        WorkspaceOption("superficial", Bilingual("Superficial", "سطحي")),
                        WorkspaceOption("moderate", Bilingual("Moderate", "متوسط")),
                        WorkspaceOption("deep", Bilingual("Deep", "عميق"))
                    )
                ),
                WorkspaceField(
                    id = "pulpExposure",
                    title = Bilingual("Pulp exposure", "انكشاف اللب"),
                    type = WorkspaceFieldType.CHIPS_SINGLE,
                    options = listOf(
                        WorkspaceOption("no", Bilingual("No", "لا")),
                        WorkspaceOption("pinpoint", Bilingual("Pinpoint", "نقطي")),
                        WorkspaceOption("exposed", Bilingual("Exposed", "مكشوف"))
                    )
                ),
                WorkspaceField(
                    id = "liner",
                    title = Bilingual("Liner / Base", "تبطين (Liner / Base)"),
                    type = WorkspaceFieldType.CHIPS_SINGLE,
                    visibleWhen = { _, data ->
                        val depth = data["cariesDepth"] as? String
                        val exp = data["pulpExposure"] as? String
                        depth == "deep" || (exp != null && exp != "no")
                    },
                    options = listOf(
                        WorkspaceOption("none", Bilingual("None", "بدون")),
                        WorkspaceOption("calcium_hydroxide", Bilingual("Calcium hydroxide", "هيدروكسيد كالسيوم")),
                        WorkspaceOption("gic", Bilingual("GIC", "جلاس أيونومر")),
                        WorkspaceOption("rmgic", Bilingual("RMGIC", "RMGIC")),
                        WorkspaceOption("mta", Bilingual("MTA", "MTA")),
                        WorkspaceOption("biodentine", Bilingual("Biodentine", "Biodentine"))
                    )
                )
            )
        ),
        WorkspaceSection(
            id = "resto",
            title = Bilingual("Restoration", "الترميم والربط"),
            fields = listOf(
                WorkspaceField(
                    id = "adhesive",
                    title = Bilingual("Adhesive", "نظام الربط (Adhesive)"),
                    type = WorkspaceFieldType.CHIPS_SINGLE,
                    remember = true,
                    visibleWhen = { _, data ->
                        val mat = data["material"] as? String ?: ""
                        mat.contains("composite") || mat.contains("rmgic")
                    },
                    options = listOf(
                        WorkspaceOption("total_etch", Bilingual("Total-etch", "إتش كامل")),
                        WorkspaceOption("self_etch", Bilingual("Self-etch", "ذاتي الحفر")),
                        WorkspaceOption("universal", Bilingual("Universal", "شامل"))
                    )
                ),
                WorkspaceField(
                    id = "matrix",
                    title = Bilingual("Matrix system", "الماトリكس (Matrix)"),
                    type = WorkspaceFieldType.CHIPS_SINGLE,
                    remember = true,
                    visibleWhen = { ctx, data ->
                        @Suppress("UNCHECKED_CAST")
                        val surfaces = (data["surfaces"] as? List<String>)?.toSet() ?: emptySet()
                        val fdi = ctx.teeth.firstOrNull() ?: 0
                        val gv = ToothKnowledge.classify(fdi, surfaces)
                        gv.classCode in setOf("II", "III", "IV")
                    },
                    optionsFor = { ctx ->
                        val fdi = ctx.teeth.firstOrNull() ?: 0
                        val isAnt = ToothKnowledge.isAnterior(fdi)
                        if (isAnt) {
                            listOf(
                                WorkspaceOption("mylar", Bilingual("Mylar strip", "شريط ميلار")),
                                WorkspaceOption("anatomic", Bilingual("Anatomic", "تشريحي"))
                            )
                        } else {
                            listOf(
                                WorkspaceOption("sectional", Bilingual("Sectional", "سيكشنال")),
                                WorkspaceOption("circumferential", Bilingual("Circumferential", "دائري (Tofflemire)")),
                                WorkspaceOption("anatomic", Bilingual("Anatomic", "تشريحي"))
                            )
                        }
                    }
                ),
                WorkspaceField(
                    id = "technique",
                    title = Bilingual("Technique", "أسلوب الوضع"),
                    type = WorkspaceFieldType.CHIPS_SINGLE,
                    remember = true,
                    visibleWhen = { _, data ->
                        val mat = data["material"] as? String ?: ""
                        mat.contains("composite")
                    },
                    options = listOf(
                        WorkspaceOption("incremental", Bilingual("Incremental", "طبقات")),
                        WorkspaceOption("bulk_fill", Bilingual("Bulk-fill", "Bulk-fill"))
                    )
                ),
                WorkspaceField(
                    id = "occlusionChecked",
                    title = Bilingual("Occlusion checked", "فحص الإطباق"),
                    type = WorkspaceFieldType.BOOLEAN,
                    visibleWhen = { ctx, _ ->
                        val fdi = ctx.teeth.firstOrNull() ?: 0
                        ToothKnowledge.isPosterior(fdi)
                    }
                )
            )
        ),
        WorkspaceSection(
            id = "finish",
            title = Bilingual("Finish", "الإنهاء والتوصيات"),
            fields = listOf(
                WorkspaceField(
                    id = "postOpGiven",
                    title = Bilingual("Post-operative instructions given", "تم إعطاء تعليمات ما بعد العلاج"),
                    type = WorkspaceFieldType.BOOLEAN
                )
            )
        )
    )
)

object WorkspaceTemplates {
    fun forFamily(familyId: String): WorkspaceTemplate? {
        return if (familyId == "filling_direct") FILLING_DIRECT_TEMPLATE else null
    }
}
