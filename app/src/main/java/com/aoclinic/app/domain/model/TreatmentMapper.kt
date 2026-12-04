package com.aoclinic.app.domain.model

object TreatmentMapper {

    fun toMap(t: Treatment): Map<String, Any> {
        val list = requireNotNull(t.listAmount) { "listAmount required" }
        val final = requireNotNull(t.finalAmount) { "finalAmount required" }
        val map = mutableMapOf<String, Any>()
        map["id"] = t.id
        map["patientId"] = t.patientId
        map["familyId"] = t.familyId
        map["selections"] = t.selections
        map["scope"] = t.scope.name
        map["teeth"] = t.teeth.map { it.toLong() }
        t.arch?.let { map["arch"] = it }
        t.quadrant?.let { map["quadrant"] = it.toLong() }
        t.unitsCount?.let { map["unitsCount"] = it.toLong() }
        map["status"] = t.status.name
        map["listAmount"] = list
        map["finalAmount"] = final
        t.overrideReason?.let { map["overrideReason"] = it }
        t.overriddenBy?.let { map["overriddenBy"] = it }
        t.overriddenAt?.let { map["overriddenAt"] = it }
        t.findingId?.let { map["findingId"] = it }
        map["doctorId"] = t.doctorId
        map["createdAt"] = t.createdAt
        map["createdBy"] = t.createdBy
        t.startedAt?.let { map["startedAt"] = it }
        t.startedBy?.let { map["startedBy"] = it }
        t.doneAt?.let { map["doneAt"] = it }
        t.doneBy?.let { map["doneBy"] = it }
        t.cancelledAt?.let { map["cancelledAt"] = it }
        t.cancelledBy?.let { map["cancelledBy"] = it }
        t.cancelReason?.let { map["cancelReason"] = it }
        t.updatedAt?.let { map["updatedAt"] = it }
        map["schemaVersion"] = 1L
        return map
    }

    fun fromMap(docId: String, m: Map<String, Any?>): Treatment? {
        val scope = (m["scope"] as? String)?.let {
            try { FindingScope.valueOf(it) } catch (_: Exception) { null }
        } ?: return null
        val status = (m["status"] as? String)?.let {
            try { TreatmentStatus.valueOf(it) } catch (_: Exception) { null }
        } ?: return null
        val patientId = m["patientId"] as? String ?: return null
        val familyId = m["familyId"] as? String ?: return null
        val doctorId = m["doctorId"] as? String ?: return null
        val createdBy = m["createdBy"] as? String ?: return null
        val selections = (m["selections"] as? Map<*, *>)
            ?.entries
            ?.mapNotNull { e ->
                val k = e.key as? String
                val v = e.value as? String
                if (k != null && v != null) k to v else null
            }
            ?.toMap()
            ?: emptyMap()
        val teeth = (m["teeth"] as? List<*>)
            ?.mapNotNull { (it as? Number)?.toInt() }
            ?: emptyList()
        return Treatment(
            id = (m["id"] as? String) ?: docId,
            patientId = patientId,
            familyId = familyId,
            selections = selections,
            scope = scope,
            teeth = teeth,
            arch = m["arch"] as? String,
            quadrant = (m["quadrant"] as? Number)?.toInt(),
            unitsCount = (m["unitsCount"] as? Number)?.toInt(),
            status = status,
            listAmount = (m["listAmount"] as? Number)?.toLong(),
            finalAmount = (m["finalAmount"] as? Number)?.toLong(),
            overrideReason = m["overrideReason"] as? String,
            overriddenBy = m["overriddenBy"] as? String,
            overriddenAt = (m["overriddenAt"] as? Number)?.toLong(),
            findingId = m["findingId"] as? String,
            doctorId = doctorId,
            createdAt = (m["createdAt"] as? Number)?.toLong() ?: 0L,
            createdBy = createdBy,
            startedAt = (m["startedAt"] as? Number)?.toLong(),
            startedBy = m["startedBy"] as? String,
            doneAt = (m["doneAt"] as? Number)?.toLong(),
            doneBy = m["doneBy"] as? String,
            cancelledAt = (m["cancelledAt"] as? Number)?.toLong(),
            cancelledBy = m["cancelledBy"] as? String,
            cancelReason = m["cancelReason"] as? String,
            updatedAt = (m["updatedAt"] as? Number)?.toLong()
        )
    }
}
