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
}
