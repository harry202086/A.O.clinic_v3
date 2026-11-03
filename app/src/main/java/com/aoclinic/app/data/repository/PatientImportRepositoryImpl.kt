package com.aoclinic.app.data.repository

import com.aoclinic.app.core.util.ArabicNormalizer
import com.aoclinic.app.core.util.FileCodeGenerator
import com.aoclinic.app.core.util.NetworkMonitor
import com.aoclinic.app.domain.model.DuplicateGroup
import com.aoclinic.app.domain.model.FamilyRole
import com.aoclinic.app.domain.model.ImportCandidate
import com.aoclinic.app.domain.model.LegacyPatientRecord
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PatientImportFailureReason
import com.aoclinic.app.domain.model.PatientImportPreview
import com.aoclinic.app.domain.model.PatientImportReport
import com.aoclinic.app.domain.model.PatientImportResult
import com.aoclinic.app.domain.model.SkipReason
import com.aoclinic.app.domain.model.SkippedRecord
import com.aoclinic.app.domain.repository.PatientImportRepository
import com.aoclinic.app.domain.repository.PatientRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class PatientImportRepositoryImpl(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val networkMonitor: NetworkMonitor,
    private val patientRepository: PatientRepository
) : PatientImportRepository {

    override suspend fun preview(clinicId: String): PatientImportResult<PatientImportPreview> = withContext(Dispatchers.IO) {
        try {
            val legacyDocs = firestore.collection("clinics")
                .document(clinicId)
                .collection("patients")
                .get()
                .await()
                .documents

            val validDoctorUids = firestore.collection("clinics_v3")
                .document(clinicId)
                .collection("members")
                .get()
                .await()
                .documents
                .map { it.id }
                .toSet()

            val existingDocIds = firestore.collection("clinics_v3")
                .document(clinicId)
                .collection("patients")
                .get()
                .await()
                .documents
                .map { it.id }
                .toSet()

            val preview = processPreview(legacyDocs, validDoctorUids, existingDocIds)
            PatientImportResult.Success(preview)
        } catch (e: FirebaseFirestoreException) {
            val reason = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> PatientImportFailureReason.PermissionDenied
                FirebaseFirestoreException.Code.UNAVAILABLE -> PatientImportFailureReason.Network
                else -> PatientImportFailureReason.Unknown
            }
            PatientImportResult.Failure(reason)
        } catch (e: Exception) {
            PatientImportResult.Failure(PatientImportFailureReason.Unknown)
        }
    }

    override suspend fun import(
        clinicId: String,
        onProgress: (done: Int, total: Int) -> Unit
    ): PatientImportResult<PatientImportReport> = withContext(Dispatchers.IO) {
        if (!networkMonitor.isOnline.value) {
            return@withContext PatientImportResult.Failure(PatientImportFailureReason.Offline)
        }

        try {
            val currentUid = auth.currentUser?.uid
                ?: return@withContext PatientImportResult.Failure(PatientImportFailureReason.PermissionDenied)

            val legacyDocs = firestore.collection("clinics")
                .document(clinicId)
                .collection("patients")
                .get()
                .await()
                .documents

            val validDoctorUids = firestore.collection("clinics_v3")
                .document(clinicId)
                .collection("members")
                .get()
                .await()
                .documents
                .map { it.id }
                .toSet()

            val existingDocIds = firestore.collection("clinics_v3")
                .document(clinicId)
                .collection("patients")
                .get()
                .await()
                .documents
                .map { it.id }
                .toSet()

            val parsedCandidates = mutableListOf<ImportCandidate>()
            val skippedExistingCount = legacyDocs.count { it.id in existingDocIds }

            legacyDocs.forEach { doc ->
                if (doc.id !in existingDocIds) {
                    val candidate = parseCandidate(doc, validDoctorUids)
                    if (candidate != null) {
                        parsedCandidates.add(candidate)
                    }
                }
            }

            if (parsedCandidates.isEmpty()) {
                return@withContext PatientImportResult.Success(
                    PatientImportReport(imported = 0, skippedExisting = skippedExistingCount, failed = emptyList())
                )
            }

            val sortedCandidates = parsedCandidates.sortedWith(
                compareBy<ImportCandidate> { it.createdAt }.thenBy { it.record.docId }
            )

            val totalImportable = sortedCandidates.size

            val counterRef = firestore.collection("clinics_v3")
                .document(clinicId)
                .collection("counters")
                .document("patients")

            val now = System.currentTimeMillis()

            val reservedStartSeq = firestore.runTransaction { transaction ->
                val snapshot = transaction.get(counterRef)
                val currentSeq = snapshot.getLong("lastSequence")?.toInt() ?: 0
                val newSeq = currentSeq + totalImportable
                if (snapshot.exists()) {
                    transaction.update(counterRef, mapOf("lastSequence" to newSeq, "updatedAt" to now))
                } else {
                    transaction.set(counterRef, mapOf("lastSequence" to newSeq, "updatedAt" to now))
                }
                currentSeq + 1
            }.await()

            val chunks = sortedCandidates.chunked(400)
            var importedCount = 0
            val failedDocIds = mutableListOf<String>()

            var codeIndex = reservedStartSeq

            chunks.forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { candidate ->
                    val docRef = firestore.collection("clinics_v3")
                        .document(clinicId)
                        .collection("patients")
                        .document(candidate.record.docId)

                    val fileCode = FileCodeGenerator.fromNumber(codeIndex++.toLong())

                    val data = buildImportPatientMap(
                        candidate = candidate,
                        clinicId = clinicId,
                        fileCode = fileCode,
                        createdByUid = currentUid,
                        now = now
                    )
                    batch.set(docRef, data)
                }

                try {
                    batch.commit().await()
                    importedCount += chunk.size
                    onProgress(importedCount, totalImportable)
                } catch (e: Exception) {
                    failedDocIds.addAll(chunk.map { it.record.docId })
                }
            }

            PatientImportResult.Success(
                PatientImportReport(
                    imported = importedCount,
                    skippedExisting = skippedExistingCount,
                    failed = failedDocIds
                )
            )
        } catch (e: FirebaseFirestoreException) {
            val reason = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> PatientImportFailureReason.PermissionDenied
                FirebaseFirestoreException.Code.UNAVAILABLE -> PatientImportFailureReason.Network
                else -> PatientImportFailureReason.Unknown
            }
            PatientImportResult.Failure(reason)
        } catch (e: Exception) {
            PatientImportResult.Failure(PatientImportFailureReason.Unknown)
        }
    }

    private fun processPreview(
        legacyDocs: List<DocumentSnapshot>,
        validDoctorUids: Set<String>,
        existingDocIds: Set<String>
    ): PatientImportPreview {
        val totalLegacy = legacyDocs.size
        var activeCount = 0
        var archivedCount = 0
        var alreadyImportedCount = 0
        var needsReviewGenderCount = 0
        var needsReviewAgeCount = 0
        var needsReviewNameCount = 0
        var missingPhoneCount = 0
        var missingAddressCount = 0

        val genderValueCounts = mutableMapOf<String, Int>()
        val skippedList = mutableListOf<SkippedRecord>()
        val importableCandidates = mutableListOf<ImportCandidate>()

        legacyDocs.forEach { doc ->
            val rawGender = doc.get("gender")?.toString()?.trim() ?: ""
            val genderKey = rawGender.ifBlank { "(empty)" }
            genderValueCounts[genderKey] = (genderValueCounts[genderKey] ?: 0) + 1

            val rawName = doc.getString("name")?.trim() ?: ""
            val displayName = rawName.ifBlank { "(no name)" }

            if (doc.id in existingDocIds) {
                alreadyImportedCount++
                if (skippedList.size < 100) {
                    skippedList.add(SkippedRecord(doc.id, displayName, SkipReason.ALREADY_IMPORTED))
                }
                return@forEach
            }

            if (rawName.isBlank()) {
                needsReviewNameCount++
                if (skippedList.size < 100) {
                    skippedList.add(SkippedRecord(doc.id, "(no name)", SkipReason.BLANK_NAME))
                }
                return@forEach
            }

            val gender = parseGender(doc.get("gender"))
            if (gender == null) {
                needsReviewGenderCount++
                if (skippedList.size < 100) {
                    skippedList.add(SkippedRecord(doc.id, displayName, SkipReason.UNKNOWN_GENDER))
                }
                return@forEach
            }

            val age = parseAge(doc.get("age"))
            if (age == null) {
                needsReviewAgeCount++
                if (skippedList.size < 100) {
                    skippedList.add(SkippedRecord(doc.id, displayName, SkipReason.INVALID_AGE))
                }
                return@forEach
            }

            val candidate = parseCandidate(doc, validDoctorUids, gender, age) ?: return@forEach
            importableCandidates.add(candidate)

            if (candidate.archived) archivedCount++ else activeCount++
            if (candidate.missingPhone) missingPhoneCount++
            if (candidate.missingAddress) missingAddressCount++
        }

        val duplicateGroups = calculateDuplicateGroups(importableCandidates)

        return PatientImportPreview(
            totalLegacy = totalLegacy,
            activeCount = activeCount,
            archivedCount = archivedCount,
            alreadyImported = alreadyImportedCount,
            importable = importableCandidates.size,
            needsReviewGender = needsReviewGenderCount,
            needsReviewAge = needsReviewAgeCount,
            needsReviewName = needsReviewNameCount,
            missingPhoneCount = missingPhoneCount,
            missingAddressCount = missingAddressCount,
            genderValueCounts = genderValueCounts,
            skipped = skippedList,
            duplicateGroups = duplicateGroups
        )
    }

    private fun parseCandidate(
        doc: DocumentSnapshot,
        validDoctorUids: Set<String>,
        preParsedGender: PatientGender? = null,
        preParsedAge: Int? = null
    ): ImportCandidate? {
        val rawName = doc.getString("name")?.trim() ?: ""
        if (rawName.isBlank()) return null

        val gender = preParsedGender ?: parseGender(doc.get("gender")) ?: return null
        val age = preParsedAge ?: parseAge(doc.get("age")) ?: return null

        val rawPhone = doc.getString("phone")
        val phone = if (!rawPhone.isNullOrBlank()) ArabicNormalizer.normalizePhone(rawPhone) else ""

        val rawAddress = doc.getString("address")?.trim() ?: ""

        val isDeleted = doc.getBoolean("isDeleted") == true

        val rawUpdatedAt = (doc.get("updatedAt") as? Number)?.toLong()
        val createdAt = if (rawUpdatedAt != null && rawUpdatedAt > 0L) rawUpdatedAt else System.currentTimeMillis()

        val rawAssignedDoctor = doc.getString("assignedDoctorId")
        val assignedDoctorId = if (rawAssignedDoctor in validDoctorUids) rawAssignedDoctor else null

        val familyId = doc.getString("familyId")?.trim()?.takeIf { it.isNotBlank() }
        val rawRole = doc.getString("familyRole")?.trim()
        val familyRole = parseFamilyRole(rawRole)

        val legacyMedical = parseLegacyMedical(doc)

        val record = LegacyPatientRecord(
            docId = doc.id,
            name = rawName,
            ageRaw = doc.get("age"),
            phoneRaw = doc.get("phone"),
            addressRaw = doc.get("address"),
            genderRaw = doc.get("gender"),
            assignedDoctorId = assignedDoctorId,
            familyId = familyId,
            familyRole = familyRole,
            isDeleted = isDeleted,
            updatedAt = rawUpdatedAt,
            legacyMedical = legacyMedical
        )

        return ImportCandidate(
            record = record,
            fullName = rawName,
            nameSearch = ArabicNormalizer.normalize(rawName),
            gender = gender,
            ageYears = age,
            phone = phone,
            address = rawAddress,
            archived = isDeleted,
            createdAt = createdAt,
            assignedDoctorId = assignedDoctorId,
            familyId = familyId,
            familyRole = familyRole,
            legacyMedical = legacyMedical,
            missingPhone = phone.isBlank(),
            missingAddress = rawAddress.isBlank()
        )
    }

    private fun calculateDuplicateGroups(candidates: List<ImportCandidate>): List<DuplicateGroup> {
        val result = mutableListOf<DuplicateGroup>()
        val phoneGroups = candidates
            .filter { it.phone.isNotBlank() }
            .groupBy { it.phone }

        phoneGroups.forEach { (phone, candidateList) ->
            if (candidateList.size >= 2) {
                val similarNames = mutableListOf<String>()
                for (i in candidateList.indices) {
                    for (j in i + 1 until candidateList.size) {
                        val nameA = candidateList[i].nameSearch
                        val nameB = candidateList[j].nameSearch
                        if (isNamesSimilar(nameA, nameB)) {
                            if (candidateList[i].fullName !in similarNames) similarNames.add(candidateList[i].fullName)
                            if (candidateList[j].fullName !in similarNames) similarNames.add(candidateList[j].fullName)
                        }
                    }
                }
                if (similarNames.size >= 2) {
                    result.add(DuplicateGroup(names = similarNames, phone = phone))
                }
            }
        }
        return result.take(20)
    }

    private fun isNamesSimilar(a: String, b: String): Boolean {
        if (a == b) return true
        val wordsA = a.split(" ").filter { it.isNotBlank() }
        val wordsB = b.split(" ").filter { it.isNotBlank() }
        if (wordsA.size >= 2 && wordsB.size >= 2) {
            return wordsA[0] == wordsB[0] && wordsA[1] == wordsB[1]
        }
        return false
    }

    private fun buildImportPatientMap(
        candidate: ImportCandidate,
        clinicId: String,
        fileCode: String,
        createdByUid: String,
        now: Long
    ): Map<String, Any?> {
        return hashMapOf(
            "id" to candidate.record.docId,
            "clinicId" to clinicId,
            "fullName" to candidate.fullName,
            "nameSearch" to candidate.nameSearch,
            "gender" to candidate.gender.name,
            "ageYears" to candidate.ageYears,
            "ageMonths" to null,
            "ageAsOf" to now,
            "phone" to candidate.phone,
            "phoneOwner" to "PATIENT",
            "phone2" to null,
            "address" to candidate.address,
            "source" to null,
            "assignedDoctorId" to candidate.assignedDoctorId,
            "familyId" to candidate.familyId,
            "familyRole" to candidate.familyRole,
            "notes" to null,
            "fileCode" to fileCode,
            "status" to if (candidate.archived) "ARCHIVED" else "ACTIVE",
            "balance" to 0.0,
            "walletBalance" to 0.0,
            "lastVisitAt" to null,
            "nextAppointmentAt" to null,
            "activeCasesCount" to 0,
            "createdBy" to createdByUid,
            "createdAt" to candidate.createdAt,
            "updatedAt" to now,
            "legacyId" to candidate.record.docId,
            "legacyMedical" to candidate.legacyMedical,
            "schemaVersion" to 3
        )
    }

    companion object {
        fun parseGender(raw: Any?): PatientGender? {
            if (raw == null) return null
            val rawStr = raw.toString().trim()
            if (rawStr.isEmpty()) return null
            val normalized = ArabicNormalizer.normalize(rawStr).lowercase()
            return when (normalized) {
                "male", "m", "man", "boy", "ذكر", "رجل", "ولد" -> PatientGender.MALE
                "female", "f", "woman", "girl", "انثى", "امرأة", "بنت", "سيدة" -> PatientGender.FEMALE
                else -> null
            }
        }

        fun parseAge(raw: Any?): Int? {
            if (raw == null) return null
            val num: Int? = when (raw) {
                is Number -> raw.toDouble().toInt()
                is String -> raw.trim().toDoubleOrNull()?.toInt()
                else -> null
            }
            return if (num != null && num in 0..130) num else null
        }

        fun parseFamilyRole(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim()
            return try {
                FamilyRole.valueOf(trimmed.uppercase()).name
            } catch (e: Exception) {
                trimmed
            }
        }

        fun parseLegacyMedical(snapshot: DocumentSnapshot): Map<String, Any> {
            val map = mutableMapOf<String, Any>()

            listOf("medicalHistory", "chronicMeds", "surgicalHistory", "forbiddenDrugs").forEach { key ->
                val v = snapshot.get(key)
                if (v is String && v.isNotBlank()) map[key] = v.trim()
            }

            listOf(
                "hasHeartDisease",
                "hasAllergy",
                "isOnBloodThinners",
                "hasDiabetes",
                "hasHepatitis",
                "hasPregnancy"
            ).forEach { key ->
                val v = snapshot.get(key)
                if (v is Boolean) map[key] = v
            }

            val version = snapshot.get("version")
            if (version is Number) map["legacyVersion"] = version.toInt()

            val updatedAt = snapshot.get("updatedAt")
            if (updatedAt is Number) map["legacyUpdatedAt"] = updatedAt.toLong()

            return map
        }
    }
}
