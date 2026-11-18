package com.aoclinic.app.domain.model.workspace

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.aoclinic.app.domain.model.Bilingual
import com.aoclinic.app.domain.model.Finding
import com.aoclinic.app.domain.model.FindingStatus
import com.aoclinic.app.domain.model.PlanItem
import com.aoclinic.app.domain.model.Procedure

data class WorkspaceOption(
    val id: String,
    val label: Bilingual
)

enum class WorkspaceFieldType {
    CHIPS_SINGLE,
    CHIPS_MULTI,
    BOOLEAN,
    NUMBER_CHIPS
}

data class WorkspaceField(
    val id: String,
    val title: Bilingual,
    val type: WorkspaceFieldType,
    val options: List<WorkspaceOption> = emptyList(),
    val remember: Boolean = false,
    val required: Boolean = false,
    val visibleWhen: (ctx: WorkspaceContext, data: Map<String, Any>) -> Boolean = { _, _ -> true },
    val optionsFor: (ctx: WorkspaceContext) -> List<WorkspaceOption> = { options }
)

data class WorkspaceSection(
    val id: String,
    val title: Bilingual,
    val fields: List<WorkspaceField>
)

data class WorkspaceTemplate(
    val key: String,
    val familyIds: List<String>,
    val sections: List<WorkspaceSection>
)

data class WorkspaceContext(
    val teeth: List<Int>,
    val ageYears: Int,
    val procedure: Procedure,
    val planItem: PlanItem?,
    val linkedFindings: List<Finding>,
    val lastUsed: Map<String, Any>,
    val isArabic: Boolean
)

enum class ProposedSource {
    PLAN,
    FINDING,
    LAST_USED,
    RULE
}

data class ProposedValue(
    val fieldId: String,
    val value: Any,
    val source: ProposedSource
)

object WorkspaceEngine {

    fun proposals(
        template: WorkspaceTemplate,
        ctx: WorkspaceContext,
        confirmed: Map<String, Any>
    ): Map<String, ProposedValue> {
        val result = mutableMapOf<String, ProposedValue>()

        val dataState = confirmed.toMutableMap()

        for (section in template.sections) {
            for (field in section.fields) {
                if (field.id in confirmed) continue
                if (!field.visibleWhen(ctx, dataState)) continue

                // 1. Finding proposal
                when (field.id) {
                    "surfaces" -> {
                        val activeFindings = ctx.linkedFindings.filter {
                            it.status == FindingStatus.ACTIVE &&
                                it.typeId in setOf("caries", "secondary_caries", "defective_restoration", "existing_filling")
                        }
                        val unionSurfaces = activeFindings.flatMap { it.surfaces }.distinct()
                        if (unionSurfaces.isNotEmpty()) {
                            result[field.id] = ProposedValue(field.id, unionSurfaces, ProposedSource.FINDING)
                            continue
                        }
                    }
                    "cariesDepth" -> {
                        val cariesFinding = ctx.linkedFindings.firstOrNull {
                            it.status == FindingStatus.ACTIVE &&
                                (it.typeId == "caries" || it.typeId == "secondary_caries")
                        }
                        val depth = when (cariesFinding?.severityId) {
                            "initial" -> "superficial"
                            "moderate" -> "moderate"
                            "deep" -> "deep"
                            else -> null
                        }
                        if (depth != null) {
                            result[field.id] = ProposedValue(field.id, depth, ProposedSource.FINDING)
                            continue
                        }
                    }
                }

                // 2. Plan proposal
                if (field.id == "material") {
                    val selMat = ctx.planItem?.selections?.get("fill_material")
                    if (!selMat.isNullOrBlank()) {
                        result[field.id] = ProposedValue(field.id, selMat, ProposedSource.PLAN)
                        continue
                    }
                }

                // 3. Last used proposal (if field flagged remember = true)
                if (field.remember && field.id in ctx.lastUsed) {
                    val lastVal = ctx.lastUsed[field.id]
                    if (lastVal != null) {
                        result[field.id] = ProposedValue(field.id, lastVal, ProposedSource.LAST_USED)
                        continue
                    }
                }
            }
        }

        return result
    }
}

class WorkspaceState(
    initialConfirmed: Map<String, Any> = emptyMap()
) {
    private val _confirmed = mutableStateMapOf<String, Any>().apply {
        putAll(initialConfirmed)
    }
    var version by mutableStateOf(0)
        private set

    val confirmed: Map<String, Any> get() = _confirmed

    fun confirmField(id: String, value: Any) {
        _confirmed[id] = value
        version++
    }

    fun confirmProposal(proposal: ProposedValue) {
        _confirmed[proposal.fieldId] = proposal.value
        version++
    }

    fun setValue(id: String, value: Any) {
        _confirmed[id] = value
        version++
    }

    fun clearField(id: String) {
        _confirmed.remove(id)
        version++
    }

    fun resetFromMap(map: Map<String, Any>) {
        _confirmed.clear()
        _confirmed.putAll(map)
        version++
    }

    fun toSaveMap(): Map<String, Any> {
        val result = mutableMapOf<String, Any>()
        for ((k, v) in _confirmed) {
            when (v) {
                is String -> if (v.isNotBlank()) result[k] = v
                is Number -> result[k] = v.toDouble()
                is Boolean -> result[k] = v
                is List<*> -> {
                    val cleanList = v.filterIsInstance<String>().filter { it.isNotBlank() }
                    if (cleanList.isNotEmpty()) result[k] = cleanList
                }
            }
        }
        return result
    }
}
