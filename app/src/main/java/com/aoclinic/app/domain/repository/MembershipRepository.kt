package com.aoclinic.app.domain.repository

import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicResolution
import kotlinx.coroutines.flow.Flow

interface MembershipRepository {
    suspend fun resolve(uid: String): ClinicResolution
    fun observeMember(clinicId: String, uid: String): Flow<ClinicMember?>
}
