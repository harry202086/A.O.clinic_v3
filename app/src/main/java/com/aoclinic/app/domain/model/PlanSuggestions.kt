package com.aoclinic.app.domain.model

data class SuggestedOption(
    val familyId: String,
    val selections: Map<String, String> = emptyMap(),
    val teeth: List<Int> = emptyList(),
    val scope: FindingScope = FindingScope.TOOTH,
    val quadrant: Int? = null,
    val unitsCount: Int? = null,
    val noteCode: String? = null
)

data class Suggestion(
    val key: String,
    val findingIds: List<String>,
    val toothLabelTeeth: List<Int> = emptyList(),
    val findingTypeId: String,
    val severityOrSurfacesText: String? = null,
    val primary: SuggestedOption,
    val alternatives: List<SuggestedOption> = emptyList()
)

object PlanSuggestions {

    fun compute(
        findings: List<Finding>,
        planItems: List<PlanItem>,
        ageYears: Int,
        ctx: PlanContext
    ): List<Suggestion> {
        val eligibleFindings = findings.filter { f ->
            f.status == FindingStatus.ACTIVE &&
                    !f.planDismissed &&
                    FindingPlanLink.statusFor(f, planItems).status == FindingPlanStatus.NONE
        }

        if (eligibleFindings.isEmpty()) return emptyList()

        val candidateSuggestions = mutableListOf<Suggestion>()

        // 1. Tooth-level findings
        val toothFindings = eligibleFindings.filter { it.scope == FindingScope.TOOTH }

        for (f in toothFindings) {
            for (fdi in f.teeth) {
                val isPrimaryTooth = fdi >= 50
                val tf = ctx.facts[fdi]

                when (f.typeId) {
                    "caries", "secondary_caries", "defective_restoration" -> {
                        val extent = when {
                            f.surfaces.size >= 3 -> "three_plus"
                            f.surfaces.size == 2 -> "two_surfaces"
                            else -> "one_surface"
                        }
                        val primary = SuggestedOption(
                            familyId = "filling_direct",
                            selections = mapOf("fill_material" to "composite", "fill_extent" to extent),
                            teeth = listOf(fdi),
                            scope = FindingScope.TOOTH,
                            unitsCount = 1
                        )
                        val alts = mutableListOf<SuggestedOption>()
                        if (f.severityId == "deep") {
                            val altFamily = if (!isPrimaryTooth) "endo_rct" else "pedo_pulpectomy"
                            alts.add(
                                SuggestedOption(
                                    familyId = altFamily,
                                    teeth = listOf(fdi),
                                    scope = FindingScope.TOOTH,
                                    unitsCount = 1
                                )
                            )
                        }
                        candidateSuggestions.add(
                            Suggestion(
                                key = "${f.id}_${fdi}_${primary.familyId}",
                                findingIds = listOf(f.id),
                                toothLabelTeeth = listOf(fdi),
                                findingTypeId = f.typeId,
                                severityOrSurfacesText = formatSurfacesOrSeverity(f),
                                primary = primary,
                                alternatives = alts
                            )
                        )
                    }

                    "fracture" -> {
                        when (f.severityId) {
                            "enamel" -> {
                                val primary = SuggestedOption(
                                    familyId = "filling_direct",
                                    selections = mapOf("fill_material" to "composite", "fill_extent" to "one_surface"),
                                    teeth = listOf(fdi),
                                    scope = FindingScope.TOOTH,
                                    unitsCount = 1
                                )
                                candidateSuggestions.add(
                                    Suggestion(
                                        key = "${f.id}_${fdi}_${primary.familyId}",
                                        findingIds = listOf(f.id),
                                        toothLabelTeeth = listOf(fdi),
                                        findingTypeId = f.typeId,
                                        severityOrSurfacesText = formatSurfacesOrSeverity(f),
                                        primary = primary
                                    )
                                )
                            }
                            "crown" -> {
                                val primary = SuggestedOption(
                                    familyId = "crown_single",
                                    selections = emptyMap(),
                                    teeth = listOf(fdi),
                                    scope = FindingScope.TOOTH,
                                    unitsCount = 1
                                )
                                candidateSuggestions.add(
                                    Suggestion(
                                        key = "${f.id}_${fdi}_${primary.familyId}",
                                        findingIds = listOf(f.id),
                                        toothLabelTeeth = listOf(fdi),
                                        findingTypeId = f.typeId,
                                        severityOrSurfacesText = formatSurfacesOrSeverity(f),
                                        primary = primary
                                    )
                                )
                            }
                            "crown_root", "root" -> {
                                val primary = SuggestedOption(
                                    familyId = "extraction",
                                    selections = mapOf("extraction_type" to "simple"),
                                    teeth = listOf(fdi),
                                    scope = FindingScope.TOOTH,
                                    unitsCount = 1
                                )
                                val alts = mutableListOf<SuggestedOption>()
                                if (!isPrimaryTooth) {
                                    alts.add(
                                        SuggestedOption(
                                            familyId = "endo_rct",
                                            teeth = listOf(fdi),
                                            scope = FindingScope.TOOTH,
                                            unitsCount = 1
                                        )
                                    )
                                }
                                candidateSuggestions.add(
                                    Suggestion(
                                        key = "${f.id}_${fdi}_${primary.familyId}",
                                        findingIds = listOf(f.id),
                                        toothLabelTeeth = listOf(fdi),
                                        findingTypeId = f.typeId,
                                        severityOrSurfacesText = formatSurfacesOrSeverity(f),
                                        primary = primary,
                                        alternatives = alts
                                    )
                                )
                            }
                        }
                    }

                    "pulpitis_reversible" -> {
                        val primary = SuggestedOption(
                            familyId = "filling_direct",
                            selections = mapOf("fill_material" to "composite", "fill_extent" to "one_surface"),
                            teeth = listOf(fdi),
                            scope = FindingScope.TOOTH,
                            unitsCount = 1
                        )
                        val alt = SuggestedOption(
                            familyId = "vpt_direct_cap",
                            teeth = listOf(fdi),
                            scope = FindingScope.TOOTH,
                            unitsCount = 1
                        )
                        candidateSuggestions.add(
                            Suggestion(
                                key = "${f.id}_${fdi}_${primary.familyId}",
                                findingIds = listOf(f.id),
                                toothLabelTeeth = listOf(fdi),
                                findingTypeId = f.typeId,
                                severityOrSurfacesText = formatSurfacesOrSeverity(f),
                                primary = primary,
                                alternatives = listOf(alt)
                            )
                        )
                    }

                    "pulpitis_irreversible", "pulp_necrosis" -> {
                        val primFam = if (!isPrimaryTooth) "endo_rct" else "pedo_pulpectomy"
                        val primary = SuggestedOption(
                            familyId = primFam,
                            teeth = listOf(fdi),
                            scope = FindingScope.TOOTH,
                            unitsCount = 1
                        )
                        val alt = SuggestedOption(
                            familyId = "extraction",
                            selections = mapOf("extraction_type" to "simple"),
                            teeth = listOf(fdi),
                            scope = FindingScope.TOOTH,
                            unitsCount = 1
                        )
                        candidateSuggestions.add(
                            Suggestion(
                                key = "${f.id}_${fdi}_${primary.familyId}",
                                findingIds = listOf(f.id),
                                toothLabelTeeth = listOf(fdi),
                                findingTypeId = f.typeId,
                                severityOrSurfacesText = formatSurfacesOrSeverity(f),
                                primary = primary,
                                alternatives = listOf(alt)
                            )
                        )
                    }

                    "periapical_lesion" -> {
                        val hasExistingRctFinding = findings.any {
                            it.teeth.contains(fdi) && it.typeId == "existing_rct"
                        }
                        val hasCompletedEndoItem = planItems.any {
                            it.teeth.contains(fdi) && it.familyId == "endo_rct" && it.status == PlanItemStatus.COMPLETED
                        }
                        val hasPriorEndo = tf?.hasExistingRct == true || hasExistingRctFinding || hasCompletedEndoItem

                        val primFam = when {
                            isPrimaryTooth -> "pedo_pulpectomy"
                            hasPriorEndo -> "endo_retreat"
                            else -> "endo_rct"
                        }
                        val primary = SuggestedOption(
                            familyId = primFam,
                            teeth = listOf(fdi),
                            scope = FindingScope.TOOTH,
                            unitsCount = 1
                        )

                        val alts = mutableListOf<SuggestedOption>()
                        if (!isPrimaryTooth) {
                            alts.add(
                                SuggestedOption(
                                    familyId = "apicoectomy",
                                    teeth = listOf(fdi),
                                    scope = FindingScope.TOOTH,
                                    unitsCount = 1
                                )
                            )
                        }
                        alts.add(
                            SuggestedOption(
                                familyId = "extraction",
                                selections = mapOf("extraction_type" to "simple"),
                                teeth = listOf(fdi),
                                scope = FindingScope.TOOTH,
                                unitsCount = 1
                            )
                        )

                        candidateSuggestions.add(
                            Suggestion(
                                key = "${f.id}_${fdi}_${primary.familyId}",
                                findingIds = listOf(f.id),
                                toothLabelTeeth = listOf(fdi),
                                findingTypeId = f.typeId,
                                severityOrSurfacesText = formatSurfacesOrSeverity(f),
                                primary = primary,
                                alternatives = alts
                            )
                        )
                    }

                    "mobility" -> {
                        if (f.severityId in listOf("g3", "grade3", "3")) {
                            val primary = SuggestedOption(
                                familyId = "extraction",
                                selections = mapOf("extraction_type" to "simple"),
                                teeth = listOf(fdi),
                                scope = FindingScope.TOOTH,
                                unitsCount = 1
                            )
                            candidateSuggestions.add(
                                Suggestion(
                                    key = "${f.id}_${fdi}_${primary.familyId}",
                                    findingIds = listOf(f.id),
                                    toothLabelTeeth = listOf(fdi),
                                    findingTypeId = f.typeId,
                                    severityOrSurfacesText = formatSurfacesOrSeverity(f),
                                    primary = primary
                                )
                            )
                        }
                    }

                    "impacted" -> {
                        val primary = SuggestedOption(
                            familyId = "impacted_extraction",
                            teeth = listOf(fdi),
                            scope = FindingScope.TOOTH,
                            unitsCount = 1
                        )
                        candidateSuggestions.add(
                            Suggestion(
                                key = "${f.id}_${fdi}_${primary.familyId}",
                                findingIds = listOf(f.id),
                                toothLabelTeeth = listOf(fdi),
                                findingTypeId = f.typeId,
                                severityOrSurfacesText = formatSurfacesOrSeverity(f),
                                primary = primary
                            )
                        )
                    }

                    "retained_root" -> {
                        val primary = SuggestedOption(
                            familyId = "extraction",
                            selections = mapOf("extraction_type" to "retained_root"),
                            teeth = listOf(fdi),
                            scope = FindingScope.TOOTH,
                            unitsCount = 1
                        )
                        candidateSuggestions.add(
                            Suggestion(
                                key = "${f.id}_${fdi}_${primary.familyId}",
                                findingIds = listOf(f.id),
                                toothLabelTeeth = listOf(fdi),
                                findingTypeId = f.typeId,
                                severityOrSurfacesText = formatSurfacesOrSeverity(f),
                                primary = primary
                            )
                        )
                    }
                }
            }
        }

        // 2. Missing / Extracted permanent teeth
        val missingFindings = eligibleFindings.filter { it.typeId in listOf("missing", "extracted") }
        val missingPermanentPairs = mutableListOf<Pair<Int, String>>() // fdi to findingId
        for (f in missingFindings) {
            for (fdi in f.teeth) {
                if (fdi < 50) {
                    missingPermanentPairs.add(fdi to f.id)
                }
            }
        }

        if (missingPermanentPairs.isNotEmpty()) {
            val upperRow = ToothDentitionRules.UPPER_PERM
            val lowerRow = ToothDentitionRules.LOWER_PERM

            val rowsToProcess = listOf(upperRow, lowerRow)
            for (row in rowsToProcess) {
                val missingInRow = row.filter { fdi -> missingPermanentPairs.any { it.first == fdi } }
                if (missingInRow.isEmpty()) continue

                // Build maximal runs of consecutive missing teeth in row order
                val runs = mutableListOf<List<Int>>()
                var currentRun = mutableListOf<Int>()

                for (fdi in row) {
                    if (missingInRow.contains(fdi)) {
                        currentRun.add(fdi)
                    } else {
                        if (currentRun.isNotEmpty()) {
                            runs.add(currentRun)
                            currentRun = mutableListOf()
                        }
                    }
                }
                if (currentRun.isNotEmpty()) {
                    runs.add(currentRun)
                }

                for (run in runs) {
                    val runFindingIds = run.mapNotNull { fdi ->
                        missingPermanentPairs.firstOrNull { it.first == fdi }?.second
                    }.distinct()

                    val primary = SuggestedOption(
                        familyId = "partial_denture",
                        teeth = run,
                        scope = FindingScope.TOOTH,
                        unitsCount = run.size
                    )

                    val alts = mutableListOf<SuggestedOption>()
                    if (run.size in 1..3) {
                        val firstIdx = row.indexOf(run.first())
                        val lastIdx = row.indexOf(run.last())

                        if (firstIdx > 0 && lastIdx < row.size - 1) {
                            val leftNeighbor = row[firstIdx - 1]
                            val rightNeighbor = row[lastIdx + 1]

                            val leftFact = ctx.facts[leftNeighbor]
                            val rightFact = ctx.facts[rightNeighbor]

                            val leftPresent = leftFact?.isAbsent == false && leftNeighbor in ctx.selectableTeeth.all && leftNeighbor < 50
                            val rightPresent = rightFact?.isAbsent == false && rightNeighbor in ctx.selectableTeeth.all && rightNeighbor < 50

                            if (leftPresent && rightPresent) {
                                val bridgeTeeth = listOf(leftNeighbor) + run + listOf(rightNeighbor)
                                alts.add(
                                    SuggestedOption(
                                        familyId = "bridge_unit",
                                        teeth = bridgeTeeth,
                                        scope = FindingScope.TOOTH,
                                        unitsCount = run.size + 2
                                    )
                                )
                            }
                        }
                    }

                    candidateSuggestions.add(
                        Suggestion(
                            key = "${runFindingIds.joinToString("_")}_partial_denture",
                            findingIds = runFindingIds,
                            toothLabelTeeth = run,
                            findingTypeId = "missing",
                            primary = primary,
                            alternatives = alts
                        )
                    )
                }
            }
        }

        // 3. Calculus and Gingivitis (General or Tooth)
        val perioGeneralFindings = eligibleFindings.filter { it.typeId in listOf("calculus", "gingivitis") }
        if (perioGeneralFindings.isNotEmpty()) {
            val perioFindingIds = perioGeneralFindings.map { it.id }.distinct()
            val primary = SuggestedOption(
                familyId = "scaling_polish",
                scope = FindingScope.FULL_MOUTH,
                unitsCount = 1
            )
            candidateSuggestions.add(
                Suggestion(
                    key = "${perioFindingIds.joinToString("_")}_scaling_polish",
                    findingIds = perioFindingIds,
                    findingTypeId = if (perioGeneralFindings.any { it.typeId == "calculus" }) "calculus" else "gingivitis",
                    primary = primary
                )
            )
        }

        // 4. Perio pocket (Tooth)
        val pocketFindings = eligibleFindings.filter { it.typeId == "perio_pocket" }
        if (pocketFindings.isNotEmpty()) {
            val pocketTeethWithFindings = mutableListOf<Pair<Int, String>>()
            for (f in pocketFindings) {
                for (fdi in f.teeth) {
                    pocketTeethWithFindings.add(fdi to f.id)
                }
            }

            val quadsMap = pocketTeethWithFindings.groupBy { (fdi, _) ->
                val q = (fdi / 10) % 4
                if (q == 0) 4 else q
            }

            for ((qVal, pairs) in quadsMap) {
                val qTeeth = pairs.map { it.first }.distinct().sorted()
                val qFindingIds = pairs.map { it.second }.distinct()

                val primary = SuggestedOption(
                    familyId = "deep_scaling",
                    teeth = qTeeth,
                    scope = FindingScope.QUADRANT,
                    quadrant = qVal,
                    unitsCount = 1
                )
                candidateSuggestions.add(
                    Suggestion(
                        key = "${qFindingIds.joinToString("_")}_deep_scaling",
                        findingIds = qFindingIds,
                        toothLabelTeeth = qTeeth,
                        findingTypeId = "perio_pocket",
                        primary = primary
                    )
                )
            }
        }

        // Filter applicability for primary and alternative options
        val applicableSuggestions = candidateSuggestions.mapNotNull { sug ->
            val appPrimary = PlanRules.applicability(sug.primary.familyId, sug.primary.teeth, ctx)
            if (sug.primary.familyId !in listOf("scaling_polish", "deep_scaling", "partial_denture") &&
                sug.primary.teeth.isNotEmpty() && appPrimary.applicable.isEmpty()
            ) {
                return@mapNotNull null
            }

            val validAlts = sug.alternatives.filter { alt ->
                val appAlt = PlanRules.applicability(alt.familyId, alt.teeth, ctx)
                alt.teeth.isEmpty() || appAlt.applicable.isNotEmpty()
            }.distinctBy { it.familyId to it.teeth }

            sug.copy(alternatives = validAlts)
        }

        // Precedence & Merging per tooth
        val resultSuggestions = mutableListOf<Suggestion>()
        val toothGroups = applicableSuggestions.filter { it.toothLabelTeeth.size == 1 }.groupBy { it.toothLabelTeeth.first() }
        val nonToothSuggestions = applicableSuggestions.filter { it.toothLabelTeeth.size != 1 }

        for ((_, suggestionsOnTooth) in toothGroups) {
            val extractionSug = suggestionsOnTooth.firstOrNull { it.primary.familyId == "extraction" }
            if (extractionSug != null) {
                resultSuggestions.add(extractionSug)
                continue
            }

            val endoSug = suggestionsOnTooth.firstOrNull {
                it.primary.familyId in listOf("endo_rct", "endo_retreat", "pedo_pulpectomy")
            }

            if (endoSug != null) {
                val restorativeSugs = suggestionsOnTooth.filter { sug ->
                    sug.primary.familyId in listOf("filling_direct", "crown_single") &&
                            sug.findingTypeId in listOf("caries", "secondary_caries", "defective_restoration", "fracture")
                }

                val extraFindingIds = restorativeSugs.flatMap { it.findingIds }
                val mergedFindingIds = (endoSug.findingIds + extraFindingIds).distinct()

                val mergedEndoSug = endoSug.copy(findingIds = mergedFindingIds)
                resultSuggestions.add(mergedEndoSug)

                val otherSugs = suggestionsOnTooth.filter { sug ->
                    sug != endoSug && sug !in restorativeSugs
                }
                resultSuggestions.addAll(otherSugs)
            } else {
                resultSuggestions.addAll(suggestionsOnTooth)
            }
        }

        resultSuggestions.addAll(nonToothSuggestions)

        return resultSuggestions.distinctBy { it.key }
    }

    private fun formatSurfacesOrSeverity(f: Finding): String? {
        val parts = mutableListOf<String>()
        if (f.surfaces.isNotEmpty()) {
            parts.add(f.surfaces.joinToString(""))
        }
        if (!f.severityId.isNullOrBlank()) {
            parts.add(f.severityId)
        }
        return if (parts.isNotEmpty()) parts.joinToString(" ") else null
    }
}
