package com.aoclinic.app.data.repository

import com.aoclinic.app.domain.model.AuthFailureReason
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicResolution
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.MemberStatus
import com.aoclinic.app.domain.repository.MembershipRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class MembershipRepositoryImpl(
    private val firestore: FirebaseFirestore
) : MembershipRepository {

    override suspend fun resolve(uid: String): ClinicResolution {
        return try {
            // Step 1: Read user_index_v3/{uid}
            var candidateClinicId: String? = null
            val indexDoc = firestore.collection("user_index_v3").document(uid).get().await()
            if (indexDoc.exists()) {
                candidateClinicId = indexDoc.getString("clinicId")
            }

            // Step 2: Read users/{uid} if index not found
            if (candidateClinicId.isNullOrBlank()) {
                val legacyUserDoc = firestore.collection("users").document(uid).get().await()
                if (legacyUserDoc.exists()) {
                    val directClinicId = legacyUserDoc.getString("clinicId")
                    if (!directClinicId.isNullOrBlank()) {
                        candidateClinicId = directClinicId
                    } else {
                        @Suppress("UNCHECKED_CAST")
                        val idsList = legacyUserDoc.get("clinicIds") as? List<String>
                        candidateClinicId = idsList?.firstOrNull { it.isNotBlank() }
                    }
                }
            }

            if (candidateClinicId.isNullOrBlank()) {
                return ClinicResolution.NoClinic
            }

            // Step 3: Read clinics_v3/{candidateClinicId}/members/{uid}
            val memberDoc = firestore.collection("clinics_v3")
                .document(candidateClinicId)
                .collection("members")
                .document(uid)
                .get()
                .await()

            if (memberDoc.exists()) {
                val statusStr = memberDoc.getString("status")
                val member = memberDoc.toClinicMember()
                if (statusStr == "ACTIVE" && member != null) {
                    // Best effort write to user_index_v3 if missing
                    if (!indexDoc.exists()) {
                        try {
                            val indexData = mapOf(
                                "uid" to uid,
                                "clinicId" to candidateClinicId,
                                "updatedAt" to System.currentTimeMillis()
                            )
                            firestore.collection("user_index_v3")
                                .document(uid)
                                .set(indexData)
                        } catch (_: Exception) {
                            // Ignore write failure
                        }
                    }
                    return ClinicResolution.Ready(member)
                } else if (statusStr == "SUSPENDED" && member != null) {
                    return ClinicResolution.Suspended(member)
                }
            }

            // Step 4: Check legacy member doc clinics/{candidateClinicId}/members/{uid}
            val legacyMemberDoc = firestore.collection("clinics")
                .document(candidateClinicId)
                .collection("members")
                .document(uid)
                .get()
                .await()

            if (legacyMemberDoc.exists()) {
                val legacyRole = legacyMemberDoc.getString("role")
                val legacyStatus = legacyMemberDoc.getString("status")
                if (legacyRole == "OWNER" && legacyStatus == "ACTIVE") {
                    return ClinicResolution.ImportAvailable(candidateClinicId)
                } else if (legacyRole in listOf("SPECIALIST", "DOCTOR", "ASSISTANT", "RECEPTION") && legacyStatus == "ACTIVE") {
                    return ClinicResolution.WaitingForOwner
                }
            }

            ClinicResolution.NoClinic
        } catch (e: Exception) {
            ClinicResolution.Failure(mapException(e))
        }
    }

    override fun observeMember(clinicId: String, uid: String): Flow<ClinicMember?> = callbackFlow {
        val registration = firestore.collection("clinics_v3")
            .document(clinicId)
            .collection("members")
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    trySend(snapshot.toClinicMember())
                } else {
                    trySend(null)
                }
            }
        awaitClose {
            registration.remove()
        }
    }

    private fun DocumentSnapshot.toClinicMember(): ClinicMember? {
        if (!exists()) return null
        val memberUid = getString("uid") ?: id
        val memberClinicId = getString("clinicId") ?: ""
        val email = getString("email")
        val name = getString("name")
        val roleStr = getString("role") ?: "ASSISTANT"
        val role = when (roleStr) {
            "OWNER" -> ClinicRole.OWNER
            "DOCTOR" -> ClinicRole.DOCTOR
            else -> ClinicRole.ASSISTANT
        }
        val statusStr = getString("status") ?: "ACTIVE"
        val status = when (statusStr) {
            "SUSPENDED" -> MemberStatus.SUSPENDED
            else -> MemberStatus.ACTIVE
        }
        val canTreat = getBoolean("canTreat") ?: false
        return ClinicMember(
            uid = memberUid,
            clinicId = memberClinicId,
            email = email,
            name = name,
            role = role,
            status = status,
            canTreat = canTreat
        )
    }

    private fun mapException(e: Exception): AuthFailureReason {
        return when (e) {
            is FirebaseNetworkException -> AuthFailureReason.Network
            is FirebaseFirestoreException -> {
                if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    AuthFailureReason.Network
                } else {
                    AuthFailureReason.Unknown
                }
            }
            else -> AuthFailureReason.Unknown
        }
    }
}
