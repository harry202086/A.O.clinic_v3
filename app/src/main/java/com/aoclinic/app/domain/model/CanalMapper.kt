package com.aoclinic.app.domain.model

object CanalMapper {
    fun toMap(c: TreatmentCanals): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        map["treatmentId"] = c.treatmentId
        map["patientId"] = c.patientId
        map["roots"] = c.roots.map { r ->
            mapOf("rootName" to r.rootName, "canals" to r.canals.map { canalToMap(it) })
        }
        c.updatedAt?.let { map["updatedAt"] = it }
        c.updatedBy?.let { map["updatedBy"] = it }
        map["schemaVersion"] = 1L
        return map
    }

    private fun canalToMap(c: Canal): Map<String, Any> {
        val m = mutableMapOf<String, Any>("name" to c.name, "obturated" to c.obturated)
        c.workingLengthTenths?.let { m["workingLengthTenths"] = it.toLong() }
        c.referencePoint?.let { m["referencePoint"] = it }
        c.apicalSize?.let { m["apicalSize"] = it.toLong() }
        c.taper?.let { m["taper"] = it.toLong() }
        c.note?.let { m["note"] = it }
        return m
    }

    fun fromMap(docId: String, m: Map<String, Any?>): TreatmentCanals? {
        val patientId = m["patientId"] as? String ?: return null
        val roots = (m["roots"] as? List<*>)?.mapNotNull { item ->
            val rm = item as? Map<*, *> ?: return@mapNotNull null
            val name = rm["rootName"] as? String ?: return@mapNotNull null
            val canals = (rm["canals"] as? List<*>)?.mapNotNull { canalFromMap(it) } ?: emptyList()
            RootCanals(name, canals)
        } ?: emptyList()
        return TreatmentCanals(
            treatmentId = (m["treatmentId"] as? String) ?: docId,
            patientId = patientId,
            roots = roots,
            updatedAt = (m["updatedAt"] as? Number)?.toLong(),
            updatedBy = m["updatedBy"] as? String
        )
    }

    private fun canalFromMap(item: Any?): Canal? {
        val m = item as? Map<*, *> ?: return null
        val name = m["name"] as? String ?: return null
        return Canal(
            name = name,
            workingLengthTenths = (m["workingLengthTenths"] as? Number)?.toInt(),
            referencePoint = m["referencePoint"] as? String,
            apicalSize = (m["apicalSize"] as? Number)?.toInt(),
            taper = (m["taper"] as? Number)?.toInt(),
            obturated = m["obturated"] as? Boolean ?: false,
            note = m["note"] as? String
        )
    }
}
