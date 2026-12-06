package com.aoclinic.app.feature.patients

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class FileTabCleanTest {

    @get:Rule
    val rule = createComposeRule()

    private val samplePatient = Patient(
        id = "p1",
        clinicId = "c1",
        fullName = "Test Patient",
        gender = PatientGender.MALE,
        phone = "01000000000",
        phoneOwner = PhoneOwner.PATIENT,
        notes = "Penicillin Allergy"
    )

    private val sampleMember = ClinicMember(
        uid = "u1",
        clinicId = "c1",
        email = "test@clinic.com",
        name = "Dr. Test",
        role = ClinicRole.OWNER,
        status = MemberStatus.ACTIVE
    )

    private class FakePatientRepo : PatientRepository {
        override val patientsCache = MutableStateFlow<List<Patient>>(emptyList())
        override val isCacheLoaded = MutableStateFlow(true)
        override val syncEvents = MutableSharedFlow<PatientSyncEvent>()

        override fun startObservingPatients(clinicId: String) {}
        override fun stopObservingPatients() {}
        override fun addPatient(clinicId: String, patient: Patient, createdByUid: String, familyLink: FamilyLink?): PatientAddResult =
            PatientAddResult(patient, false)
        override fun updatePatient(clinicId: String, patientId: String, edit: PatientEdit, role: ClinicRole) {}
        override fun setArchived(clinicId: String, patientId: String, archived: Boolean) {}
        override fun observePatient(patientId: String): Flow<Patient?> = flowOf(null)
        override fun checkDuplicate(phone: String, fullName: String, excludePatientId: String?, dismissedIds: Set<String>): DuplicateCheckResult = DuplicateCheckResult.None
        override suspend fun getPatient(clinicId: String, patientId: String): Patient? = null
    }

    private class FakeLedgerRepo : LedgerRepository {
        override val entries = MutableStateFlow<List<LedgerEntry>>(emptyList())
        override val syncEvents = MutableSharedFlow<LedgerSyncEvent>()
        override fun observePatient(clinicId: String, patientId: String) {}
        override fun stopObserving() {}
        override fun addPayment(clinicId: String, patientId: String, amount: Double, method: PaymentMethod, note: String?, byUid: String, role: ClinicRole) {}
        override fun recalculateBalance(clinicId: String, patientId: String, byUid: String, role: ClinicRole) {}
    }

    private class FakeTxRepo : TransactionRepository {
        override val entries = MutableStateFlow<List<MoneyTx>>(emptyList())
        override val syncEvents = MutableSharedFlow<TxSyncEvent>()
        override fun observeDay(clinicId: String, dayKey: String, paymentsOnly: Boolean) {}
        override fun observePatient(clinicId: String, patientId: String, paymentsOnly: Boolean) {}
        override fun stopObserving() {}
        override fun post(clinicId: String, tx: MoneyTx, role: ClinicRole): PostOutcome = PostOutcome.Posted
    }

    @Test
    fun testNoComingSoonInFileTab() {
        val vm = PatientCenterViewModel(FakePatientRepo(), FakeLedgerRepo(), FakeTxRepo())

        rule.setContent {
            AOClinicTheme(darkTheme = false) {
                FileTab(
                    patient = samplePatient,
                    patientsCache = emptyList(),
                    member = sampleMember,
                    effectiveRole = ClinicRole.OWNER,
                    state = PatientCenterUiState(),
                    viewModel = vm,
                    onNavigateToPatient = {},
                    onShowSnackbarMessage = {}
                )
            }
        }

        rule.onNodeWithText("Coming soon", substring = true).assertDoesNotExist()
    }
}
