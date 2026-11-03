package com.aoclinic.app.domain.model

data class LegacyPatientRecord(
    val docId: String,
    val name: String?,
    val ageRaw: Any?,
    val phoneRaw: Any?,
    val addressRaw: Any?,
    val genderRaw: Any?,
    val assignedDoctorId: String?,
    val familyId: String?,
    val familyRole: String?,
    val isDeleted: Boolean,
    val updatedAt: Long?,
    val legacyMedical: Map<String, Any>
)

data class ImportCandidate(
    val record: LegacyPatientRecord,
    val fullName: String,
    val nameSearch: String,
    val gender: PatientGender,
    val ageYears: Int,
    val phone: String,
    val address: String,
    val archived: Boolean,
    val createdAt: Long,
    val assignedDoctorId: String?,
    val familyId: String?,
    val familyRole: String?,
    val legacyMedical: Map<String, Any>,
    val missingPhone: Boolean,
    val missingAddress: Boolean
)

enum class SkipReason {
    UNKNOWN_GENDER,
    INVALID_AGE,
    BLANK_NAME,
    ALREADY_IMPORTED
}

data class SkippedRecord(
    val docId: String,
    val displayName: String,
    val reason: SkipReason
)

data class DuplicateGroup(
    val names: List<String>,
    val phone: String
)

data class PatientImportPreview(
    val totalLegacy: Int,
    val activeCount: Int,
    val archivedCount: Int,
    val alreadyImported: Int,
    val importable: Int,
    val needsReviewGender: Int,
    val needsReviewAge: Int,
    val needsReviewName: Int,
    val missingPhoneCount: Int,
    val missingAddressCount: Int,
    val genderValueCounts: Map<String, Int>,
    val skipped: List<SkippedRecord>,
    val duplicateGroups: List<DuplicateGroup>
)

data class PatientImportReport(
    val imported: Int,
    val skippedExisting: Int,
    val failed: List<String>
)

sealed class PatientImportResult<out T> {
    data class Success<T>(val data: T) : PatientImportResult<T>()
    data class Failure(val reason: PatientImportFailureReason) : PatientImportResult<Nothing>()
}

enum class PatientImportFailureReason {
    Offline,
    PermissionDenied,
    Network,
    Unknown
}
