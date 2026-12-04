package com.aoclinic.app.feature.patients

import androidx.compose.runtime.*
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.TreatmentRepository
import org.koin.compose.koinInject

@Composable
fun AttendanceSection(
    clinicId: String, patientId: String, ledger: List<LedgerEntry>, isArabic: Boolean, showAmounts: Boolean,
    repo: TreatmentRepository = koinInject(), notation: ToothNotation = ToothNotation.PALMER
) {
    DisposableEffect(repo, clinicId, patientId) {
        repo.observePatient(clinicId, patientId)
        onDispose { repo.stopObserving() }
    }
    val list by repo.treatments.collectAsState()
    AttendanceList(AttendanceSummary.build(list, ledger), isArabic, showAmounts, notation)
}
