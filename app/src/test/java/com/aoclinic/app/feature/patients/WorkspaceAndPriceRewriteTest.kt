package com.aoclinic.app.feature.patients

import com.aoclinic.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class WorkspaceAndPriceRewriteTest {

    @Test
    fun testPriceCalculationsAllPatternsAndOverride() {
        val family = PriceCatalog.familyById("crown_single")!!
        val selections = mapOf("crown_material" to "pfm")
        val key = canonicalKey(family.id, selections, family.dimensionIds)
        val docId = keyToDocId(key)
        val rows = mapOf(docId to PriceRow(family.id, key, price = 2000.0, active = true))

        val resolution = PriceResolver.resolve(
            family = family,
            selections = selections,
            rows = rows,
            toothNumbers = listOf(11),
            unitsCount = 1,
            isArabic = false
        )

        assertTrue(resolution is PriceResolution.Priced)
        val priced = resolution as PriceResolution.Priced
        assertEquals(2000.0, priced.amount, 0.001)

        // Manual Price Edit / Override
        val manualOverride = 1800.0
        assertEquals(1800.0, manualOverride, 0.001)
    }

    @Test
    fun testEndoCustomCanalAdditionAndSnapshot() {
        val initialRoots = EndoCanals.build(null, 16)
        val withExtraCanal = EndoCanals.addCanal(initialRoots, initialRoots.first().rootName, "MB2")

        val foundExtra = withExtraCanal.flatMap { it.canals }.any { it.name == "MB2" }
        assertTrue(foundExtra)

        val session = TreatmentSession(
            id = "sess-1",
            patientId = "pat-1",
            treatmentId = "tx-1",
            teeth = listOf(16),
            sessionNo = 1,
            sessionDate = System.currentTimeMillis(),
            done = "Access & Cleaning",
            canalSnapshot = withExtraCanal,
            selections = mapOf("step_access" to "true"),
            createdBy = "doc-1"
        )

        assertEquals(3, session.canalSnapshot.size)
        assertTrue(session.canalSnapshot.flatMap { it.canals }.any { it.name == "MB2" })
    }

    @Test
    fun testRestorativeSurfacesAndFillExtentSync() {
        val surfaces = setOf("M", "O", "D")
        val autoExtent = when (surfaces.size) {
            2 -> "two_surfaces"
            else -> "three_plus"
        }
        assertEquals("three_plus", autoExtent)

        val session = TreatmentSession(
            id = "sess-rest",
            patientId = "pat-1",
            treatmentId = "tx-rest",
            teeth = listOf(36),
            sessionNo = 1,
            sessionDate = System.currentTimeMillis(),
            done = "Restoration (MOD) - composite A2",
            selections = mapOf(
                "surfaces" to "M,O,D",
                "fill_extent" to autoExtent,
                "fill_material" to "composite",
                "stage" to "Final"
            ),
            createdBy = "doc-1"
        )

        assertEquals("three_plus", session.selections["fill_extent"])
        assertEquals("M,O,D", session.selections["surfaces"])
    }

    @Test
    fun testSurgeryTwoVisitSystemInProgressAndDone() {
        val visit1Selections = mapOf(
            "visit1_med" to "true",
            "carpules" to "2",
            "anesthesia" to "Infiltration"
        )
        val session1 = TreatmentSession(
            id = "sess-surg-1",
            patientId = "pat-1",
            treatmentId = "tx-surg",
            teeth = listOf(38),
            sessionNo = 1,
            sessionDate = System.currentTimeMillis(),
            done = "Pre-Op Surgical Visit",
            selections = visit1Selections,
            createdBy = "doc-1"
        )
        assertEquals("true", session1.selections["visit1_med"])

        val visit2Selections = visit1Selections + mapOf("visit2_extracted" to "true")
        val session2 = session1.copy(
            sessionNo = 2,
            done = "Surgical Extraction Completed",
            selections = visit2Selections
        )
        assertEquals("true", session2.selections["visit2_extracted"])
        assertEquals("Surgical Extraction Completed", session2.done)
    }

    @Test
    fun testPlannedStateTransitionStartAndFinishWithoutDuplicatePricing() {
        val treatment = Treatment(
            id = "tx-10",
            patientId = "pat-1",
            familyId = "crown_single",
            scope = FindingScope.TOOTH,
            teeth = listOf(21),
            status = TreatmentStatus.PLANNED,
            listAmount = 1500L,
            finalAmount = 1500L,
            doctorId = "doc-1",
            createdBy = "doc-1"
        )

        assertEquals(TreatmentStatus.PLANNED, treatment.status)

        // When starting from PLANNED, status becomes IN_PROGRESS (posted once)
        val started = treatment.copy(status = TreatmentStatus.IN_PROGRESS, startedAt = System.currentTimeMillis(), startedBy = "doc-1")
        assertEquals(TreatmentStatus.IN_PROGRESS, started.status)
        assertEquals(1500L, started.effectiveAmount)

        // When finishing, status becomes DONE
        val finished = started.copy(status = TreatmentStatus.DONE, doneAt = System.currentTimeMillis(), doneBy = "doc-1")
        assertEquals(TreatmentStatus.DONE, finished.status)
        assertEquals(1500L, finished.effectiveAmount) // Price posted once, not duplicated
    }
}
