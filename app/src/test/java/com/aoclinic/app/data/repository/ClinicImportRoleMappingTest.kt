package com.aoclinic.app.data.repository

import com.aoclinic.app.domain.model.ClinicRole
import org.junit.Assert.assertEquals
import org.junit.Test

class ClinicImportRoleMappingTest {

    private fun mapImportRole(memberUid: String, currentUid: String, legacyRole: String): ClinicRole {
        return if (memberUid == currentUid) {
            ClinicRole.OWNER
        } else {
            ClinicRole.ASSISTANT
        }
    }

    @Test
    fun currentUidBecomesOwner() {
        val currentUid = "user_owner_123"
        val role = mapImportRole(memberUid = currentUid, currentUid = currentUid, legacyRole = "OWNER")
        assertEquals(ClinicRole.OWNER, role)
    }

    @Test
    fun legacyDoctorBecomesAssistant() {
        val currentUid = "user_owner_123"
        val role = mapImportRole(memberUid = "user_doc_456", currentUid = currentUid, legacyRole = "DOCTOR")
        assertEquals(ClinicRole.ASSISTANT, role)
    }

    @Test
    fun legacyOwnerBecomesAssistant() {
        val currentUid = "user_owner_123"
        val role = mapImportRole(memberUid = "user_other_owner_789", currentUid = currentUid, legacyRole = "OWNER")
        assertEquals(ClinicRole.ASSISTANT, role)
    }
}
