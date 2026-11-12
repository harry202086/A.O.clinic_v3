package com.aoclinic.app.domain.model

data class DiagnosisUpdate(
    val key: String,
    val isResolve: Boolean,
    val findingId: String? = null,
    val newFinding: NewFinding? = null,
    val labelText: String,
    val defaultChecked: Boolean = true
)

object DiagnosisUpdateSuggester {

    fun suggest(
        procedure: Procedure,
        findings: List<Finding>,
        linkedFindingIds: List<String> = emptyList()
    ): List<DiagnosisUpdate> {
        val updates = mutableListOf<DiagnosisUpdate>()

        val activeFindings = findings.filter { it.status == FindingStatus.ACTIVE }
        val targetTeeth = procedure.teeth.toSet()

        // 1. Findings to RESOLVE
        val toResolve = mutableListOf<Finding>()

        for (f in activeFindings) {
            val isOnTooth = f.teeth.any { it in targetTeeth }
            val isLinked = f.id in linkedFindingIds

            val treatsFinding = when (procedure.familyId) {
                "filling_direct" -> {
                    f.typeId in setOf("caries", "secondary_caries", "defective_restoration", "pulpitis_reversible") ||
                            (f.typeId == "fracture" && f.severityId == "enamel")
                }
                "endo_rct", "endo_retreat", "endo_emergency", "pedo_pulpectomy", "pedo_pulpotomy" -> {
                    f.typeId in setOf("pulpitis_reversible", "pulpitis_irreversible", "pulp_necrosis", "periapical_lesion")
                }
                "crown_single" -> {
                    f.typeId == "defective_restoration" || (f.typeId == "fracture" && f.severityId == "crown")
                }
                "extraction", "impacted_extraction" -> {
                    f.typeId !in setOf("missing", "extracted")
                }
                "apicoectomy" -> {
                    f.typeId == "periapical_lesion"
                }
                "scaling_polish" -> {
                    f.typeId in setOf("calculus", "gingivitis")
                }
                "deep_scaling" -> {
                    f.typeId == "perio_pocket" && (procedure.quadrant == null || f.quadrant == procedure.quadrant || f.teeth.any { (it / 10) % 4 == procedure.quadrant % 4 })
                }
                else -> {
                    if (procedure.familyId.startsWith("vpt_")) {
                        f.typeId in setOf("pulpitis_reversible", "pulpitis_irreversible", "pulp_necrosis", "periapical_lesion")
                    } else false
                }
            }

            if ((isOnTooth && treatsFinding) || isLinked) {
                toResolve.add(f)
            }
        }

        val distinctResolve = toResolve.distinctBy { it.id }
        for (f in distinctResolve) {
            val typeName = FindingCatalog.getType(f.typeId)?.name?.en ?: f.typeId
            val toothStr = if (f.teeth.isNotEmpty()) f.teeth.joinToString(", ") else ""
            val label = "Mark treated: $typeName $toothStr".trim()
            updates.add(
                DiagnosisUpdate(
                    key = "resolve_${f.id}",
                    isResolve = true,
                    findingId = f.id,
                    labelText = label,
                    defaultChecked = true
                )
            )
        }

        // 2. New findings to ADD
        val now = procedure.completedAt ?: System.currentTimeMillis()

        for (fdi in procedure.teeth) {
            when (procedure.familyId) {
                "filling_direct" -> {
                    val resolvedCaries = distinctResolve.firstOrNull { it.teeth.contains(fdi) && it.typeId in setOf("caries", "secondary_caries", "defective_restoration") }
                    val surfacesToUse = resolvedCaries?.surfaces ?: emptyList()

                    val newF = NewFinding(
                        scope = FindingScope.TOOTH,
                        teeth = listOf(fdi),
                        typeId = "existing_filling",
                        surfaces = surfacesToUse,
                        examDate = now
                    )
                    updates.add(
                        DiagnosisUpdate(
                            key = "add_existing_filling_$fdi",
                            isResolve = false,
                            newFinding = newF,
                            labelText = "Record: Existing filling $fdi",
                            defaultChecked = true
                        )
                    )
                }

                "crown_single" -> {
                    val newF = NewFinding(
                        scope = FindingScope.TOOTH,
                        teeth = listOf(fdi),
                        typeId = "existing_crown",
                        examDate = now
                    )
                    updates.add(
                        DiagnosisUpdate(
                            key = "add_existing_crown_$fdi",
                            isResolve = false,
                            newFinding = newF,
                            labelText = "Record: Existing crown $fdi",
                            defaultChecked = true
                        )
                    )
                }

                "endo_rct", "endo_retreat", "pedo_pulpectomy" -> {
                    val newF = NewFinding(
                        scope = FindingScope.TOOTH,
                        teeth = listOf(fdi),
                        typeId = "existing_rct",
                        examDate = now
                    )
                    updates.add(
                        DiagnosisUpdate(
                            key = "add_existing_rct_$fdi",
                            isResolve = false,
                            newFinding = newF,
                            labelText = "Record: Existing RCT $fdi",
                            defaultChecked = true
                        )
                    )
                }

                "extraction", "impacted_extraction" -> {
                    val newF = NewFinding(
                        scope = FindingScope.TOOTH,
                        teeth = listOf(fdi),
                        typeId = "extracted",
                        examDate = now
                    )
                    updates.add(
                        DiagnosisUpdate(
                            key = "add_extracted_$fdi",
                            isResolve = false,
                            newFinding = newF,
                            labelText = "Record: Extracted $fdi",
                            defaultChecked = true
                        )
                    )
                }

                "veneer" -> {
                    val newF = NewFinding(
                        scope = FindingScope.TOOTH,
                        teeth = listOf(fdi),
                        typeId = "existing_veneer",
                        examDate = now
                    )
                    updates.add(
                        DiagnosisUpdate(
                            key = "add_existing_veneer_$fdi",
                            isResolve = false,
                            newFinding = newF,
                            labelText = "Record: Existing veneer $fdi",
                            defaultChecked = true
                        )
                    )
                }
            }
        }

        return updates
    }
}
