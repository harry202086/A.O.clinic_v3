package com.aoclinic.app.domain.model

object TransactionMapper {

    fun toMap(tx: MoneyTx): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        map["id"] = tx.id
        map["kind"] = tx.kind.name
        map["amount"] = tx.amount
        map["balanceEffect"] = tx.balanceEffect
        map["cashEffect"] = tx.cashEffect
        tx.patientId?.let { map["patientId"] = it }
        tx.method?.let { map["method"] = it.name }
        tx.procedureId?.let { map["procedureId"] = it }
        tx.planItemId?.let { map["planItemId"] = it }
        tx.visitId?.let { map["visitId"] = it }
        tx.listAmount?.let { map["listAmount"] = it }
        tx.discountAmount?.let { map["discountAmount"] = it }
        tx.discountReason?.let { map["discountReason"] = it }
        tx.category?.let { map["category"] = it }
        tx.note?.let { map["note"] = it }
        tx.reason?.let { map["reason"] = it }
        tx.reverses?.let { map["reverses"] = it }
        tx.treatmentId?.let { map["treatmentId"] = it }
        tx.adjustmentAmount?.let { map["adjustmentAmount"] = it }
        map["dayKey"] = tx.dayKey
        map["createdAtMs"] = tx.createdAtMs
        map["createdBy"] = tx.createdBy
        map["schemaVersion"] = tx.schemaVersion
        return map
    }

    fun fromMap(docId: String, m: Map<String, Any?>): MoneyTx? {
        val kindStr = m["kind"] as? String ?: return null
        val kind = try {
            TxKind.valueOf(kindStr)
        } catch (_: Exception) {
            return null
        }

        val id = (m["id"] as? String) ?: docId
        val amount = (m["amount"] as? Number)?.toLong() ?: 0L
        val balanceEffect = (m["balanceEffect"] as? Number)?.toLong() ?: 0L
        val cashEffect = (m["cashEffect"] as? Number)?.toLong() ?: 0L
        val patientId = m["patientId"] as? String
        val methodStr = m["method"] as? String
        val method = methodStr?.let {
            try {
                PaymentMethod.valueOf(it)
            } catch (_: Exception) {
                null
            }
        }
        val procedureId = m["procedureId"] as? String
        val planItemId = m["planItemId"] as? String
        val visitId = m["visitId"] as? String
        val listAmount = (m["listAmount"] as? Number)?.toLong()
        val discountAmount = (m["discountAmount"] as? Number)?.toLong()
        val discountReason = m["discountReason"] as? String
        val category = m["category"] as? String
        val note = m["note"] as? String
        val reason = m["reason"] as? String
        val reverses = m["reverses"] as? String
        val treatmentId = m["treatmentId"] as? String
        val adjustmentAmount = (m["adjustmentAmount"] as? Number)?.toLong()
        val dayKey = (m["dayKey"] as? String) ?: ""
        val createdAtMs = (m["createdAtMs"] as? Number)?.toLong() ?: 0L
        val createdBy = (m["createdBy"] as? String) ?: ""
        val schemaVersion = (m["schemaVersion"] as? Number)?.toInt() ?: 2

        return MoneyTx(
            id = id,
            kind = kind,
            amount = amount,
            balanceEffect = balanceEffect,
            cashEffect = cashEffect,
            patientId = patientId,
            method = method,
            procedureId = procedureId,
            planItemId = planItemId,
            visitId = visitId,
            listAmount = listAmount,
            discountAmount = discountAmount,
            discountReason = discountReason,
            category = category,
            note = note,
            reason = reason,
            reverses = reverses,
            treatmentId = treatmentId,
            adjustmentAmount = adjustmentAmount,
            dayKey = dayKey,
            createdAtMs = createdAtMs,
            createdBy = createdBy,
            schemaVersion = schemaVersion
        )
    }
}
