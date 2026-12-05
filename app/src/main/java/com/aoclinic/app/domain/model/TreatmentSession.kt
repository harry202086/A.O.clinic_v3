package com.aoclinic.app.domain.model

data class TreatmentSession(
    val id: String,
    val patientId: String,
    val treatmentId: String,
    val teeth: List<Int> = emptyList(),
    val sessionDate: Long,
    val done: String,
    val anesthesia: String? = null,
    val material: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: String
)

object SessionMapper {
    fun toMap(s: TreatmentSession): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        map["id"] = s.id
        map["patientId"] = s.patientId
        map["treatmentId"] = s.treatmentId
        map["teeth"] = s.teeth.map { it.toLong() }
        map["sessionDate"] = s.sessionDate
        map["done"] = s.done
        s.anesthesia?.let { map["anesthesia"] = it }
        s.material?.let { map["material"] = it }
        map["createdAt"] = s.createdAt
        map["createdBy"] = s.createdBy
        map["schemaVersion"] = 1L
        return map
    }

    fun fromMap(docId: String, m: Map<String, Any?>): TreatmentSession? {
        val patientId = m["patientId"] as? String ?: return null
        val treatmentId = m["treatmentId"] as? String ?: return null
        val done = m["done"] as? String ?: return null
        val createdBy = m["createdBy"] as? String ?: return null
        val sessionDate = (m["sessionDate"] as? Number)?.toLong() ?: return null
        val teeth = (m["teeth"] as? List<*>)
            ?.mapNotNull { (it as? Number)?.toInt() }
            ?: emptyList()
        return TreatmentSession(
            id = (m["id"] as? String) ?: docId,
            patientId = patientId,
            treatmentId = treatmentId,
            teeth = teeth,
            sessionDate = sessionDate,
            done = done,
            anesthesia = m["anesthesia"] as? String,
            material = m["material"] as? String,
            createdAt = (m["createdAt"] as? Number)?.toLong() ?: 0L,
            createdBy = createdBy
        )
    }
}
