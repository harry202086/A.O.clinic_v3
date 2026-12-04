package com.aoclinic.app.domain.model

import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ComplaintNotesTest {
    private fun ms(s: String) = Instant.parse(s).toEpochMilli()
    private fun n(text: String, at: String, type: NoteType = NoteType.COMPLAINT) = TreatmentNote("i", "p", null, type, text, ms(at), "u")

    @Test
    fun byDayKeepsLatestComplaintPerDay() {
        val notes = listOf(n("old", "2026-01-09T10:00:00Z"), n("a", "2026-01-10T08:00:00Z"),
            n("b", "2026-01-10T09:00:00Z"), n("x", "2026-01-10T10:00:00Z", NoteType.NOTE))
        val m = ComplaintNotes.byDay(notes, ZoneOffset.UTC)
        assertEquals("b", m[java.time.LocalDate.of(2026, 1, 10)])
        assertEquals("old", m[java.time.LocalDate.of(2026, 1, 9)])
        assertEquals(2, m.size)
    }

    @Test
    fun todayIsLatestComplaintOfThatDay() {
        val notes = listOf(n("old", "2026-01-09T10:00:00Z"), n("a", "2026-01-10T08:00:00Z"),
            n("b", "2026-01-10T09:00:00Z"), n("x", "2026-01-10T10:00:00Z", NoteType.NOTE))
        assertEquals("b", ComplaintNotes.today(notes, ms("2026-01-10T12:00:00Z"), ZoneOffset.UTC))
        assertNull(ComplaintNotes.today(notes, ms("2026-01-11T12:00:00Z"), ZoneOffset.UTC))
    }

    @Test
    fun onlyOwnerCanCreateAndBlankIsRejected() {
        val c = ComplaintNotes.create("p", "  pain  ", "u", ClinicRole.OWNER, "i", 5L)
        assertEquals("pain", c?.text)
        assertEquals(NoteType.COMPLAINT, c?.type)
        assertNull(ComplaintNotes.create("p", "pain", "u", ClinicRole.ASSISTANT, "i", 5L))
        assertNull(ComplaintNotes.create("p", "   ", "u", ClinicRole.OWNER, "i", 5L))
    }
}
