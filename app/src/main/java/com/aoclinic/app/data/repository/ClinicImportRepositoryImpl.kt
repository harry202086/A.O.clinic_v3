package com.aoclinic.app.data.repository

import com.aoclinic.app.domain.model.ImportFailureKind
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
        val legacyClinicDoc = try {
            firestore.collection("clinics").document(clinicId).get().await()
        } catch (e: Exception) {
            return ImportResult.Failure(ImportFailureReason.PreviewFailed(mapExceptionToKind(e)))
        }

        val rawName = legacyClinicDoc.getString("name")
        val clinicName = if (rawName.isNullOrBlank()) "AO Clinic" else rawName.trim().take(100)

        val currentUid = auth.currentUser?.uid

        val legacyMembersSnapshot = try {
            firestore.collection("clinics")
                .document(clinicId)
                .collection("members")
                .get()
                .await()
        } catch (e: Exception) {
            return ImportResult.Failure(ImportFailureReason.PreviewFailed(mapExceptionToKind(e)))
        }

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

        var alreadyImported = 0
        if (currentUid != null) {
            try {
                val myNewMemberDoc = firestore.collection("clinics_v3")
                    .document(clinicId)
                    .collection("members")
                    .document(currentUid)
                    .get()
                    .await()

                if (myNewMemberDoc.exists() && myNewMemberDoc.getString("status") == "ACTIVE") {
                    try {
                        val newMembersSnap = firestore.collection("clinics_v3")
                            .document(clinicId)
                            .collection("members")
                            .get()
                            .await()
                        alreadyImported = newMembersSnap.size()
                    } catch (_: Exception) {
                        alreadyImported = 0
                    }
                }
            } catch (_: Exception) {
                alreadyImported = 0
            }
        }

        return ImportResult.Success(
            ImportPreview(
                clinicId = clinicId,
                clinicName = clinicName,
                doctors = doctors,
                assistants = assistants,
                suspended = suspended,
                alreadyImported = alreadyImported
            )
        )
    }

    override suspend fun importClinic(clinicId: String): ImportResult<ImportReport> {
        return try {
            val currentUid = auth.currentUser?.uid ?: return ImportResult.Failure(ImportFailureReason.PermissionDenied)

            // Step 1: Re-verify current user's legacy member doc is OWNER and ACTIVE
            val legacyOwnerDoc = try {
                firestore.collection("clinics")
                    .document(clinicId)
                    .collection("members")
                    .document(currentUid)
                    .get()
                    .await()
            } catch (e: Exception) {
                return ImportResult.Failure(mapException(e))
            }

            if (legacyOwnerDoc.getString("role") != "OWNER" || legacyOwnerDoc.getString("status") != "ACTIVE") {
                return ImportResult.Failure(ImportFailureReason.NotOwner)
            }

            // Read legacy clinic name for creation
            val legacyClinicDoc = try {
                firestore.collection("clinics").document(clinicId).get().await()
            } catch (_: Exception) {
                null
            }
            val rawName = legacyClinicDoc?.getString("name")
            val clinicName = if (rawName.isNullOrBlank()) "AO Clinic" else rawName.trim().take(100)

            // Step 2: Read current user's new member doc
            val newClinicDocRef = firestore.collection("clinics_v3").document(clinicId)
            val ownerMemberRef = newClinicDocRef.collection("members").document(currentUid)

            var isAlreadyActiveMember = false
            try {
                val ownerMemberDoc = ownerMemberRef.get().await()
                if (ownerMemberDoc.exists() && ownerMemberDoc.getString("status") == "ACTIVE") {
                    isAlreadyActiveMember = true
                }
            } catch (_: Exception) {
                isAlreadyActiveMember = false
            }

            val now = System.currentTimeMillis()
            var clinicCreated = false

            if (isAlreadyActiveMember) {
                clinicCreated = false
                try {
                    val userIndexRef = firestore.collection("user_index_v3").document(currentUid)
                    val userIndexDoc = userIndexRef.get().await()
                    if (!userIndexDoc.exists()) {
                        val userIndexData = mapOf(
                            "uid" to currentUid,
                            "clinicId" to clinicId,
                            "updatedAt" to now
                        )
                        userIndexRef.set(userIndexData).await()
                    }
                } catch (_: Exception) {
                    // ignore failure
                }
            } else {
                // Step 3: Creation batch
                try {
                    val batch = firestore.batch()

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

                    val userIndexRef = firestore.collection("user_index_v3").document(currentUid)
                    val userIndexData = mapOf(
                        "uid" to currentUid,
                        "clinicId" to clinicId,
                        "updatedAt" to now
                    )
                    batch.set(userIndexRef, userIndexData)

                    batch.commit().await()
                    clinicCreated = true
                } catch (e: Exception) {
                    return ImportResult.Failure(mapException(e))
                }
            }

            // Step 4: Import other legacy members
            val legacyMembersSnapshot = try {
                firestore.collection("clinics")
                    .document(clinicId)
                    .collection("members")
                    .get()
                    .await()
            } catch (e: Exception) {
                return ImportResult.Failure(mapException(e))
            }

            var imported = 0
            var skippedExisting = 0
            val failed = mutableListOf<String>()

            for (doc in legacyMembersSnapshot.documents) {
                val memberUid = doc.id
                if (memberUid == currentUid) continue

                val legacyRole = doc.getString("role") ?: ""
                val legacyStatus = doc.getString("status") ?: ""

                val role = when (legacyRole) {
                    "SPECIALIST", "DOCTOR" -> "DOCTOR"
                    "ASSISTANT", "RECEPTION" -> "ASSISTANT"
                    "OWNER" -> "OWNER"
                    else -> continue
                }

                val status = if (legacyStatus == "ACTIVE") "ACTIVE" else "SUSPENDED"
                val canTreat = (role == "DOCTOR" || role == "OWNER")

                val memberRef = newClinicDocRef.collection("members").document(memberUid)
                val existingMemberDoc = try {
                    memberRef.get().await()
                } catch (_: Exception) {
                    null
                }

                if (existingMemberDoc != null && existingMemberDoc.exists()) {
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

            // Step 5: Best effort team event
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

    private fun mapExceptionToKind(e: Exception): ImportFailureKind {
        return when (e) {
            is FirebaseNetworkException -> ImportFailureKind.Network
            is FirebaseFirestoreException -> {
                when (e.code) {
                    FirebaseFirestoreException.Code.UNAVAILABLE -> ImportFailureKind.Network
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> ImportFailureKind.PermissionDenied
                    else -> ImportFailureKind.Unknown
                }
            }
            else -> ImportFailureKind.Unknown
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
