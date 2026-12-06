package com.aoclinic.app.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object ComplaintNotes {
    fun first(notes: List<TreatmentNote>): String? =
        notes.filter { it.type == NoteType.COMPLAINT }.minByOrNull { it.createdAt }?.text

    fun today(notes: List<TreatmentNote>, now: Long, zone: ZoneId = ZoneId.systemDefault()): String? {
        fun day(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
        return notes.filter { it.type == NoteType.COMPLAINT && day(it.createdAt) == day(now) }
            .maxByOrNull { it.createdAt }?.text
    }

    fun byDay(notes: List<TreatmentNote>, zone: ZoneId = ZoneId.systemDefault()): Map<LocalDate, String> {
        fun day(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
        return notes.filter { it.type == NoteType.COMPLAINT }
            .groupBy { day(it.createdAt) }
            .mapValues { (_, v) -> v.maxByOrNull { it.createdAt }!!.text }
    }

    fun create(patientId: String, text: String?, uid: String, role: ClinicRole, id: String, now: Long): TreatmentNote? {
        val t = text?.trim()?.take(300)
        if (t.isNullOrEmpty() || !TreatmentRules.canWriteNote(role)) return null
        return TreatmentNote(id, patientId, null, NoteType.COMPLAINT, t, now, uid)
    }
}
