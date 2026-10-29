package com.aoclinic.app.data.repository

import android.util.Log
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
        Log.w("ImportDiag", "preview start") // TEMPORARY - remove later

        // Diagnostic for Auth User
        try {
            val user = auth.currentUser
            val providerIds = user?.providerData?.map { it.providerId } ?: emptyList()
            val tokenResult = user?.getIdToken(false)?.await()
            val emailVerifiedClaim = tokenResult?.claims?.get("email_verified") as? Boolean
            Log.w("ImportDiag", "AuthUser providers=$providerIds email_verified_claim=$emailVerifiedClaim") // TEMPORARY - remove later
        } catch (e: Exception) {
            Log.w("ImportDiag", "AuthUser check failed: ${e.javaClass.simpleName}") // TEMPORARY - remove later
        }

        // Step 1: Read legacy clinic doc
        val legacyClinicDoc = try {
            Log.w("ImportDiag", "Step 1: read clinics/{id} start") // TEMPORARY - remove later
            val doc = firestore.collection("clinics").document(clinicId).get().await()
            Log.w("ImportDiag", "Step 1: read clinics/{id} ok") // TEMPORARY - remove later
            doc
        } catch (e: Exception) {
            val errCode = (e as? FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
            Log.w("ImportDiag", "Step 1: read clinics/{id} failed: $errCode on template clinics/{id}") // TEMPORARY - remove later
            return ImportResult.Failure(ImportFailureReason.PreviewFailed(mapExceptionToKind(e)))
        }

        val rawName = legacyClinicDoc.getString("name")
        val clinicName = if (rawName.isNullOrBlank()) "AO Clinic" else rawName.trim().take(100)

        // Step 2: Read current user's legacy member doc for diagnostic info
        val currentUid = auth.currentUser?.uid
        if (currentUid != null) {
            try {
                Log.w("ImportDiag", "Step 2: read legacy member doc start") // TEMPORARY - remove later
                val legacyMemberDoc = firestore.collection("clinics")
                    .document(clinicId)
                    .collection("members")
                    .document(currentUid)
                    .get()
                    .await()
                if (legacyMemberDoc.exists()) {
                    val fieldNames = legacyMemberDoc.data?.keys?.toList() ?: emptyList()
                    val rawRole = legacyMemberDoc.get("role")
                    val rawStatus = legacyMemberDoc.get("status")
                    val roleValue = rawRole?.toString()
                    val statusValue = rawStatus?.toString()
                    val roleType = rawRole?.javaClass?.simpleName ?: "null"
                    val statusType = rawStatus?.javaClass?.simpleName ?: "null"
                    Log.w("ImportDiag", "LegacyMemberDoc fields=$fieldNames roleValue=$roleValue (type=$roleType) statusValue=$statusValue (type=$statusType)") // TEMPORARY - remove later
                } else {
                    Log.w("ImportDiag", "LegacyMemberDoc does not exist on template clinics/{id}/members/{uid}") // TEMPORARY - remove later
                }
            } catch (e: Exception) {
                val errCode = (e as? FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
                Log.w("ImportDiag", "LegacyMemberDoc read failed: $errCode on template clinics/{id}/members/{uid}") // TEMPORARY - remove later
            }
        }

        // Step 3: Read legacy members list
        val legacyMembersSnapshot = try {
            Log.w("ImportDiag", "Step 3: read clinics/{id}/members start") // TEMPORARY - remove later
            val snap = firestore.collection("clinics")
                .document(clinicId)
                .collection("members")
                .get()
                .await()
            Log.w("ImportDiag", "Step 3: read clinics/{id}/members ok count=${snap.size()}") // TEMPORARY - remove later
            snap
        } catch (e: Exception) {
            val errCode = (e as? FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
            Log.w("ImportDiag", "Step 3: read clinics/{id}/members failed: $errCode on template clinics/{id}/members") // TEMPORARY - remove later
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

        // Step 4: Check single doc clinics_v3/{id}/members/{currentUid}
        var alreadyImported = 0
        if (currentUid != null) {
            try {
                Log.w("ImportDiag", "Step 4: read clinics_v3/{id}/members/{uid} start") // TEMPORARY - remove later
                val myNewMemberDoc = firestore.collection("clinics_v3")
                    .document(clinicId)
                    .collection("members")
                    .document(currentUid)
                    .get()
                    .await()
                Log.w("ImportDiag", "Step 4: read clinics_v3/{id}/members/{uid} ok exists=${myNewMemberDoc.exists()}") // TEMPORARY - remove later

                if (myNewMemberDoc.exists() && myNewMemberDoc.getString("status") == "ACTIVE") {
                    try {
                        Log.w("ImportDiag", "Step 4b: list clinics_v3/{id}/members start") // TEMPORARY - remove later
                        val newMembersSnap = firestore.collection("clinics_v3")
                            .document(clinicId)
                            .collection("members")
                            .get()
                            .await()
                        alreadyImported = newMembersSnap.size()
                        Log.w("ImportDiag", "Step 4b: list clinics_v3/{id}/members ok count=$alreadyImported") // TEMPORARY - remove later
                    } catch (e: Exception) {
                        val errCode = (e as? FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
                        Log.w("ImportDiag", "Step 4b: list clinics_v3/{id}/members failed: $errCode on template clinics_v3/{id}/members") // TEMPORARY - remove later
                        alreadyImported = 0
                    }
                }
            } catch (e: Exception) {
                val errCode = (e as? FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
                Log.w("ImportDiag", "Step 4: read clinics_v3/{id}/members/{uid} result: $errCode on template clinics_v3/{id}/members/{uid}") // TEMPORARY - remove later
                alreadyImported = 0
            }
        }

        Log.w("ImportDiag", "preview ok") // TEMPORARY - remove later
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
        Log.w("ImportDiag", "importClinic start") // TEMPORARY - remove later
        return try {
            val currentUid = auth.currentUser?.uid ?: return ImportResult.Failure(ImportFailureReason.PermissionDenied)

            // Step 1: Re-verify current user's legacy member doc is OWNER and ACTIVE
            Log.w("ImportDiag", "importStep1 verifyLegacyOwner start") // TEMPORARY - remove later
            val legacyOwnerDoc = try {
                firestore.collection("clinics")
                    .document(clinicId)
                    .collection("members")
                    .document(currentUid)
                    .get()
                    .await()
            } catch (e: Exception) {
                val errCode = (e as? FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
                Log.w("ImportDiag", "importStep1 failed: $errCode on template clinics/{id}/members/{uid}") // TEMPORARY - remove later
                return ImportResult.Failure(mapException(e))
            }

            if (legacyOwnerDoc.getString("role") != "OWNER" || legacyOwnerDoc.getString("status") != "ACTIVE") {
                Log.w("ImportDiag", "importStep1 result: NotOwner") // TEMPORARY - remove later
                return ImportResult.Failure(ImportFailureReason.NotOwner)
            }
            Log.w("ImportDiag", "importStep1 ok") // TEMPORARY - remove later

            // Read legacy clinic name for creation
            val legacyClinicDoc = try {
                firestore.collection("clinics").document(clinicId).get().await()
            } catch (e: Exception) {
                null
            }
            val rawName = legacyClinicDoc?.getString("name")
            val clinicName = if (rawName.isNullOrBlank()) "AO Clinic" else rawName.trim().take(100)

            // Step 2: Read current user's new member doc clinics_v3/{id}/members/{currentUid}
            Log.w("ImportDiag", "importStep2 checkNewMemberDoc start") // TEMPORARY - remove later
            val newClinicDocRef = firestore.collection("clinics_v3").document(clinicId)
            val ownerMemberRef = newClinicDocRef.collection("members").document(currentUid)

            var isAlreadyActiveMember = false
            try {
                val ownerMemberDoc = ownerMemberRef.get().await()
                if (ownerMemberDoc.exists() && ownerMemberDoc.getString("status") == "ACTIVE") {
                    isAlreadyActiveMember = true
                }
            } catch (e: Exception) {
                val errCode = (e as? FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
                Log.w("ImportDiag", "importStep2 read member result: $errCode on template clinics_v3/{id}/members/{uid}") // TEMPORARY - remove later
                isAlreadyActiveMember = false
            }

            val now = System.currentTimeMillis()
            var clinicCreated = false

            if (isAlreadyActiveMember) {
                Log.w("ImportDiag", "importStep2 owner is already active member") // TEMPORARY - remove later
                clinicCreated = false
                // Make sure user_index_v3/{currentUid} exists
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
                Log.w("ImportDiag", "importStep3 batchCommit start") // TEMPORARY - remove later
                try {
                    val batch = firestore.batch()

                    // 1. clinics_v3/{id}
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

                    // 2. clinics_v3/{id}/members/{currentUid}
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

                    // 3. user_index_v3/{currentUid}
                    val userIndexRef = firestore.collection("user_index_v3").document(currentUid)
                    val userIndexData = mapOf(
                        "uid" to currentUid,
                        "clinicId" to clinicId,
                        "updatedAt" to now
                    )
                    batch.set(userIndexRef, userIndexData)

                    batch.commit().await()
                    clinicCreated = true
                    Log.w("ImportDiag", "importStep3 batchCommit ok") // TEMPORARY - remove later
                } catch (e: Exception) {
                    val errCode = (e as? FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
                    Log.w("ImportDiag", "importStep3 batchCommit failed: $errCode on template clinics_v3/{id} batch") // TEMPORARY - remove later
                    return ImportResult.Failure(mapException(e))
                }
            }

            // Step 4: Import other legacy members
            Log.w("ImportDiag", "importStep4 importMembers start") // TEMPORARY - remove later
            val legacyMembersSnapshot = try {
                firestore.collection("clinics")
                    .document(clinicId)
                    .collection("members")
                    .get()
                    .await()
            } catch (e: Exception) {
                val errCode = (e as? FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
                Log.w("ImportDiag", "importStep4 read legacy members failed: $errCode on template clinics/{id}/members") // TEMPORARY - remove later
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
                } catch (e: Exception) {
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
                    } catch (e: Exception) {
                        failed.add(memberUid)
                    }
                }
            }
            Log.w("ImportDiag", "importStep4 importMembers finished imported=$imported skippedExisting=$skippedExisting failedCount=${failed.size}") // TEMPORARY - remove later

            // Step 5: Best effort team event
            Log.w("ImportDiag", "importStep5 teamEvent start") // TEMPORARY - remove later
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
                Log.w("ImportDiag", "importStep5 teamEvent ok") // TEMPORARY - remove later
            } catch (e: Exception) {
                val errCode = (e as? FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
                Log.w("ImportDiag", "importStep5 teamEvent failed: $errCode on template clinics_v3/{id}/team_events/{eventId}") // TEMPORARY - remove later
            }

            Log.w("ImportDiag", "importClinic finished ok") // TEMPORARY - remove later
            ImportResult.Success(
                ImportReport(
                    clinicCreated = clinicCreated,
                    imported = imported,
                    skippedExisting = skippedExisting,
                    failed = failed
                )
            )
        } catch (e: Exception) {
            val errCode = (e as? FirebaseFirestoreException)?.code?.name ?: e.javaClass.simpleName
            Log.w("ImportDiag", "importClinic top-level exception: $errCode") // TEMPORARY - remove later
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
