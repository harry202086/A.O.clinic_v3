package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.ImportPreview
import com.aoclinic.app.domain.model.ImportReport
import com.aoclinic.app.domain.model.ImportResult

interface ClinicImportRepository {
    suspend fun preview(clinicId: String): ImportResult<ImportPreview>
    suspend fun importClinic(clinicId: String): ImportResult<ImportReport>
}
