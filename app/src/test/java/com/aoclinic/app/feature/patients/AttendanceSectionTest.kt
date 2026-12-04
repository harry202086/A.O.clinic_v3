package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.TreatmentRepository
import com.aoclinic.app.domain.repository.TreatmentSyncEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class AttendanceSectionTest {
    @get:Rule
    val rule = createComposeRule()

    private class Fake(list: List<Treatment>) : TreatmentRepository {
        val log = mutableListOf<String>()
        override val treatments = MutableStateFlow(list)
        override val notes = MutableStateFlow<List<TreatmentNote>>(emptyList())
        override val syncEvents = MutableSharedFlow<TreatmentSyncEvent>()
        override fun observePatient(c: String, p: String) { log += "open $p" }
        override fun stopObserving() {}
        override fun add(c: String, t: Treatment) {}
        override fun start(c: String, t: Treatment, u: String) {}
        override fun finish(c: String, t: Treatment, u: String) {}
        override fun cancel(c: String, t: Treatment, r: String, u: String) {}
        override fun changePrice(c: String, t: Treatment, n: Long, r: String, u: String) {}
        override fun addNote(c: String, note: TreatmentNote) {}
    }

    @Test
    fun opensPatientAndShowsTreatmentAndPaid() {
        val now = System.currentTimeMillis()
        val t = Treatment("t", "p", "veneer", scope = FindingScope.TOOTH, status = TreatmentStatus.DONE, startedAt = now, doctorId = "u", createdBy = "u")
        val pay = LedgerEntry(id = "x", type = LedgerType.PAYMENT, amount = 500.0, createdAt = now)
        val f = Fake(listOf(t))
        rule.setContent { AttendanceSection("c", "p", listOf(pay), false, true, f) }
        rule.onNodeWithText("Veneer", substring = true).assertExists()
        rule.onNodeWithText("Paid: 500 EGP").assertExists()
        assertEquals(listOf("open p"), f.log)
    }
}
