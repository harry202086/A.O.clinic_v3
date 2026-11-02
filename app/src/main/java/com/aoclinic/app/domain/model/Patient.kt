package com.aoclinic.app.domain.model

const val CHILD_CUTOFF_AGE_YEARS = 12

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

enum class FamilyRole {
    FATHER,
    MOTHER,
    SON,
    DAUGHTER,
    HUSBAND,
    WIFE,
    BROTHER,
    SISTER,
    OTHER
}

data class FamilyLink(
    val candidateId: String,
    val familyId: String,
    val newPatientRole: FamilyRole,
    val candidateRoleToStore: FamilyRole?
)

fun inverseRole(newPatientRole: FamilyRole, candidateGender: PatientGender): FamilyRole {
    return when (newPatientRole) {
        FamilyRole.SON, FamilyRole.DAUGHTER -> {
            if (candidateGender == PatientGender.MALE) FamilyRole.FATHER else FamilyRole.MOTHER
        }
        FamilyRole.FATHER, FamilyRole.MOTHER -> {
            if (candidateGender == PatientGender.MALE) FamilyRole.SON else FamilyRole.DAUGHTER
        }
        FamilyRole.HUSBAND -> FamilyRole.WIFE
        FamilyRole.WIFE -> FamilyRole.HUSBAND
        FamilyRole.BROTHER, FamilyRole.SISTER -> {
            if (candidateGender == PatientGender.MALE) FamilyRole.BROTHER else FamilyRole.SISTER
        }
        FamilyRole.OTHER -> FamilyRole.OTHER
    }
}

enum class PatientAvatarType {
    MAN,
    WOMAN,
    BOY,
    GIRL;

    companion object {
        fun resolve(gender: PatientGender, ageYears: Int, childCutoffAge: Int = CHILD_CUTOFF_AGE_YEARS): PatientAvatarType {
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
) {
    fun currentAgeYears(nowMillis: Long = System.currentTimeMillis()): Int {
        val diffMs = (nowMillis - ageAsOf).coerceAtLeast(0L)
        val yearInMs = 365.25 * 24 * 60 * 60 * 1000L
        val additionalYears = (diffMs / yearInMs).toInt()
        return (ageYears + additionalYears).coerceAtLeast(ageYears)
    }

    fun shouldShowAgeMonths(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (ageMonths == null) return false
        if (ageYears >= 3) return false
        val registrationAgeMs = (nowMillis - createdAt).coerceAtLeast(0L)
        val oneYearMs = (365.25 * 24 * 60 * 60 * 1000L).toLong()
        return registrationAgeMs < oneYearMs
    }
}
