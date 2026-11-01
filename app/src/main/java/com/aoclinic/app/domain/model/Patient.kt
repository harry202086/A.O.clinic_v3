package com.aoclinic.app.domain.model

enum class PatientGender {
    MALE,
    FEMALE
}

enum class PhoneOwner {
    PATIENT,
    FATHER,
    MOTHER,
    SPOUSE,
    OTHER
}

enum class PatientStatus {
    ACTIVE,
    ARCHIVED
}

enum class PatientAvatarType {
    MAN,
    WOMAN,
    BOY,
    GIRL;

    companion object {
        fun resolve(gender: PatientGender, ageYears: Int, childCutoffAge: Int = 12): PatientAvatarType {
            return when {
                ageYears < childCutoffAge && gender == PatientGender.MALE -> BOY
                ageYears < childCutoffAge && gender == PatientGender.FEMALE -> GIRL
                gender == PatientGender.MALE -> MAN
                else -> WOMAN
            }
        }
    }
}

data class Patient(
    val id: String = "",
    val clinicId: String = "",
    val fullName: String = "",
    val nameSearch: String = "",
    val gender: PatientGender = PatientGender.MALE,
    val ageYears: Int = 0,
    val ageMonths: Int? = null,
    val ageAsOf: Long = System.currentTimeMillis(),
    val phone: String = "",
    val phoneOwner: PhoneOwner = PhoneOwner.PATIENT,
    val phone2: String? = null,
    val address: String = "",
    val source: String? = null,
    val assignedDoctorId: String? = null,
    val familyId: String? = null,
    val familyRole: String? = null,
    val notes: String? = null,
    val fileCode: String? = null,
    val status: PatientStatus = PatientStatus.ACTIVE,
    val balance: Double = 0.0,
    val walletBalance: Double = 0.0,
    val lastVisitAt: Long? = null,
    val nextAppointmentAt: Long? = null,
    val activeCasesCount: Int = 0,
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val legacyId: String? = null,
    val schemaVersion: Int = 3
)
