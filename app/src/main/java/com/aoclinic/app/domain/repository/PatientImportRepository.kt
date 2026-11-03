package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.PatientImportPreview
import com.aoclinic.app.domain.model.PatientImportReport
import com.aoclinic.app.domain.model.PatientImportResult

interface PatientImportRepository {
    suspend fun preview(clinicId: String): PatientImportResult<PatientImportPreview>
    suspend fun import(clinicId: String, onProgress: (done: Int, total: Int) -> Unit): PatientImportResult<PatientImportReport>
}
