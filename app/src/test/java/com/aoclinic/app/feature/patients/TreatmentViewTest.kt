package com.aoclinic.app.feature.patients

import com.aoclinic.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class TreatmentViewTest {

    private fun st(s: TreatmentStatus) = TreatmentScreen.build(
        listOf(Treatment("a", "p", "veneer", scope = FindingScope.TOOTH, status = s, doctorId = "u", createdBy = "u")), ClinicRole.OWNER)

    @Test
    fun historyNeedsClosedTreatments() {
        assertFalse(TreatmentView.HISTORY.hasRows(st(TreatmentStatus.PLANNED)))
        assertTrue(TreatmentView.HISTORY.hasRows(st(TreatmentStatus.CANCELLED)))
    }

}
