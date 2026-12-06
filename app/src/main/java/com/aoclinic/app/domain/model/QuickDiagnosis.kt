package com.aoclinic.app.domain.model

object QuickDiagnosis {
    val typeIds = listOf("caries", "pulpitis_reversible", "periapical_lesion", "fracture")

    fun labels(isArabic: Boolean): List<Pair<String, String>> {
        return typeIds.map { id ->
            id to (FindingCatalog.getType(id)?.name?.forLocale(isArabic) ?: id)
        }
    }

    fun toNewFindings(teeth: Set<Int>, typeId: String, now: Long): List<NewFinding> {
        return teeth.sorted().map { tooth ->
            NewFinding(
                scope = FindingScope.TOOTH,
                teeth = listOf(tooth),
                typeId = typeId,
                examDate = now
            )
        }
    }
}
