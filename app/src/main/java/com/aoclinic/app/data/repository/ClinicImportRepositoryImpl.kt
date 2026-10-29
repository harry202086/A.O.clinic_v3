package com.aoclinic.app.data.repository

import com.aoclinic.app.domain.model.ImportFailureReason
import com.aoclinic.app.domain.model.ImportPreview
import com.aoclinic.app.domain.model.ImportReport
import com.aoclinic.app.domain.model.ImportResult
import com.aoclinic.app.domain.repository.ClinicImportRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await

class ClinicImportRepositoryImpl(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : ClinicImportRepository {

    override suspend fun preview(clinicId: String): ImportResult<ImportPreview> {
        return try {
            val legacyClinicDoc = firestore.collection("clinics").document(clinicId).get().await()
            val rawName = legacyClinicDoc.getString("name")
            val clinicName = if (rawName.isNullOrBlank()) "AO Clinic" else rawName.trim().take(100)

            val legacyMembersSnapshot = firestore.collection("clinics")
                .document(clinicId)
                .collection("members")
                .get()
                .await()

            var doctors = 0
            var assistants = 0
            var suspended = 0

            for (doc in legacyMembersSnapshot.documents) {
                val role = doc.getString("role") ?: ""
                val status = doc.getString("status") ?: ""
                val active = (status == "ACTIVE")

                if (!active) {
                    if (role == "OWNER" || role in listOf("SPECIALIST", "DOCTOR", "ASSISTANT", "RECEPTION")) {
                        suspended++
                    }
                    continue
                }

                when (role) {
                    "OWNER" -> assistants++
                    "SPECIALIST", "DOCTOR" -> doctors++
                    "ASSISTANT", "RECEPTION" -> assistants++
                    else -> { /* skip NONE or unknown */ }
                }
            }

            val newMembersSnapshot = firestore.collection("clinics_v3")
                .document(clinicId)
                .collection("members")
                .get()
                .await()

            val alreadyImported = newMembersSnapshot.size()

            ImportResult.Success(
                ImportPreview(
                    clinicId = clinicId,
                    clinicName = clinicName,
                    doctors = doctors,
                    assistants = assistants,
                    suspended = suspended,
                    alreadyImported = alreadyImported
                )
            )
        } catch (e: Exception) {
            ImportResult.Failure(mapException(e))
        }
    }

    override suspend fun importClinic(clinicId: String): ImportResult<ImportReport> {
        return try {
            val currentUid = auth.currentUser?.uid ?: return ImportResult.Failure(ImportFailureReason.PermissionDenied)

            // Step 1: Re-verify current user's legacy member doc is OWNER and ACTIVE
            val legacyOwnerDoc = firestore.collection("clinics")
                .document(clinicId)
                .collection("members")
                .document(currentUid)
                .get()
                .await()

            if (legacyOwnerDoc.getString("role") != "OWNER" || legacyOwnerDoc.getString("status") != "ACTIVE") {
                return ImportResult.Failure(ImportFailureReason.NotOwner)
            }

            // Step 2: Check if clinics_v3/{id} exists
            val newClinicDocRef = firestore.collection("clinics_v3").document(clinicId)
            val newClinicDoc = newClinicDocRef.get().await()
            val now = System.currentTimeMillis()
            var clinicCreated = false

            val legacyClinicDoc = firestore.collection("clinics").document(clinicId).get().await()
            val rawName = legacyClinicDoc.getString("name")
            val clinicName = if (rawName.isNullOrBlank()) "AO Clinic" else rawName.trim().take(100)

            if (!newClinicDoc.exists()) {
                clinicCreated = true
                val batch = firestore.batch()

                // clinics_v3/{id}
                val clinicData = mapOf(
                    "id" to clinicId,
                    "name" to clinicName,
                    "ownerUid" to currentUid,
                    "source" to "LEGACY_IMPORT",
                    "schemaVersion" to 1,
                    "createdAt" to now,
                    "updatedAt" to now
                )
                batch.set(newClinicDocRef, clinicData)

                // clinics_v3/{id}/members/{currentUid}
                val ownerMemberRef = newClinicDocRef.collection("members").document(currentUid)
                val ownerMemberData = mapOf(
                    "uid" to currentUid,
                    "clinicId" to clinicId,
                    "email" to (legacyOwnerDoc.getString("email") ?: auth.currentUser?.email ?: ""),
                    "name" to (legacyOwnerDoc.getString("name") ?: ""),
                    "role" to "OWNER",
                    "status" to "ACTIVE",
                    "canTreat" to true,
                    "perms" to emptyMap<String, Any>(),
                    "source" to "LEGACY_IMPORT",
                    "createdBy" to currentUid,
                    "createdAt" to now,
                    "updatedAt" to now
                )
                batch.set(ownerMemberRef, ownerMemberData)

                // user_index_v3/{currentUid}
                val userIndexRef = firestore.collection("user_index_v3").document(currentUid)
                val userIndexData = mapOf(
                    "uid" to currentUid,
                    "clinicId" to clinicId,
                    "updatedAt" to now
                )
                batch.set(userIndexRef, userIndexData)

                batch.commit().await()
            } else {
                val userIndexRef = firestore.collection("user_index_v3").document(currentUid)
                val userIndexDoc = userIndexRef.get().await()
                if (!userIndexDoc.exists()) {
                    try {
                        val userIndexData = mapOf(
                            "uid" to currentUid,
                            "clinicId" to clinicId,
                            "updatedAt" to now
                        )
                        userIndexRef.set(userIndexData).await()
                    } catch (_: Exception) {
                        // ignore
                    }
                }
            }

            // Step 3: For every other legacy member
            val legacyMembersSnapshot = firestore.collection("clinics")
                .document(clinicId)
                .collection("members")
                .get()
                .await()

            var imported = 0
            var skippedExisting = 0
            val failed = mutableListOf<String>()

            for (doc in legacyMembersSnapshot.documents) {
                val memberUid = doc.id
                if (memberUid == currentUid) continue // Owner handled in step 2

                val legacyRole = doc.getString("role") ?: ""
                val legacyStatus = doc.getString("status") ?: ""

                val role = when (legacyRole) {
                    "SPECIALIST", "DOCTOR" -> "DOCTOR"
                    "ASSISTANT", "RECEPTION" -> "ASSISTANT"
                    "OWNER" -> "OWNER"
                    else -> continue // Skip NONE or unknown
                }

                val status = if (legacyStatus == "ACTIVE") "ACTIVE" else "SUSPENDED"
                val canTreat = (role == "DOCTOR" || role == "OWNER")

                val memberRef = newClinicDocRef.collection("members").document(memberUid)
                val existingMemberDoc = memberRef.get().await()

                if (existingMemberDoc.exists()) {
                    skippedExisting++
                } else {
                    try {
                        val memberData = mapOf(
                            "uid" to memberUid,
                            "clinicId" to clinicId,
                            "email" to (doc.getString("email") ?: ""),
                            "name" to (doc.getString("name") ?: ""),
                            "role" to role,
                            "status" to status,
                            "canTreat" to canTreat,
                            "perms" to emptyMap<String, Any>(),
                            "source" to "LEGACY_IMPORT",
                            "createdBy" to currentUid,
                            "createdAt" to now,
                            "updatedAt" to now
                        )
                        memberRef.set(memberData).await()
                        imported++
                    } catch (_: Exception) {
                        failed.add(memberUid)
                    }
                }
            }

            // Step 4: Best effort team event
            try {
                val eventRef = newClinicDocRef.collection("team_events").document()
                val eventData = mapOf(
                    "actorUid" to currentUid,
                    "type" to "CLINIC_IMPORTED",
                    "at" to now,
                    "details" to mapOf(
                        "imported" to imported,
                        "skippedExisting" to skippedExisting,
                        "failed" to failed
                    )
                )
                eventRef.set(eventData).await()
            } catch (_: Exception) {
                // Ignore failure
            }

            ImportResult.Success(
                ImportReport(
                    clinicCreated = clinicCreated,
                    imported = imported,
                    skippedExisting = skippedExisting,
                    failed = failed
                )
            )
        } catch (e: Exception) {
            ImportResult.Failure(mapException(e))
        }
    }

    private fun mapException(e: Exception): ImportFailureReason {
        return when (e) {
            is FirebaseNetworkException -> ImportFailureReason.Network
            is FirebaseFirestoreException -> {
                when (e.code) {
                    FirebaseFirestoreException.Code.UNAVAILABLE -> ImportFailureReason.Network
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> ImportFailureReason.PermissionDenied
                    else -> ImportFailureReason.Unknown
                }
            }
            else -> ImportFailureReason.Unknown
        }
    }
}
