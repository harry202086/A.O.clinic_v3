package com.aoclinic.app.core.ui.chart

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import com.aoclinic.app.domain.model.ToothDentitionRules
import com.aoclinic.app.feature.chart.ChartViewMode

data class ToothPlacement(
    val fdi: Int,
    val outlinePath: Path,
    val shadowPath: Path,
    val detailPaths: List<Path>,
    val bounds: Rect,
    val center: Offset,
    val ghost: Boolean,
    val isPrimary: Boolean
)

object ToothGeometry {

    private val SRC = intArrayOf(1, 2, 3, 6, 7)
    private val SC = floatArrayOf(0.56f, 0.54f, 0.58f, 0.38f, 0.40f)

    fun computePlacements(
        teethArtMap: Map<Int, ToothArt>,
        ageYears: Int,
        viewMode: ChartViewMode,
        keepPrimary: Boolean,
        overrides: Set<Int>
    ): List<ToothPlacement> {
        val primaryOnly = ToothDentitionRules.primaryOnly(ageYears)
        val showPermanent = ToothDentitionRules.showPermanent(ageYears)
        val showPrimary = ToothDentitionRules.showPrimary(ageYears, keepPrimary)

        val hh = if (primaryOnly) 170f else 322f

        val placements = mutableListOf<ToothPlacement>()

        fun processTooth(
            fdi: Int,
            art: ToothArt,
            isLowerJaw: Boolean,
            oy: Float,
            isPrimary: Boolean,
            primUnit: Int = 1
        ) {
            val q = ToothDentitionRules.quadrantIndex(fdi)
            val mirrored = (q == 2 || q == 3)
            val tx = if (mirrored) 430f else 0f
            val sx = if (mirrored) -1f else 1f

            val ty = if (isLowerJaw) 322f + oy else oy
            val sy = if (isLowerJaw) -1f else 1f

            val matrix = Matrix()
            matrix.translate(14f, 14f)
            matrix.translate(tx, ty)
            matrix.scale(sx, sy)

            if (isPrimary) {
                val sc = if (primaryOnly) SC[primUnit - 1] * 1.3f else SC[primUnit - 1]
                val permArt = teethArtMap[primUnit] ?: art
                val ps = if (primaryOnly) 1.0f else 0.76f
                val pyVal = if (primaryOnly) 0f else 84f

                val px = 215f + (permArt.slotCenter.x - 215f) * ps
                val py = pyVal + permArt.slotCenter.y * ps

                matrix.translate(px, py)
                matrix.scale(sc, sc)
                matrix.translate(-art.slotCenter.x, -art.slotCenter.y)
            }

            val outlineTransformed = Path().apply {
                addPath(art.outlinePath)
                transform(matrix)
            }
            val shadowTransformed = Path().apply {
                addPath(art.shadowPath)
                transform(matrix)
            }
            val detailsTransformed = art.detailPaths.map { p ->
                Path().apply {
                    addPath(p)
                    transform(matrix)
                }
            }

            val bounds = outlineTransformed.getBounds()
            val center = bounds.center
            val ghost = !ToothDentitionRules.isPresent(fdi, ageYears, overrides)

            placements.add(
                ToothPlacement(
                    fdi = fdi,
                    outlinePath = outlineTransformed,
                    shadowPath = shadowTransformed,
                    detailPaths = detailsTransformed,
                    bounds = bounds,
                    center = center,
                    ghost = ghost,
                    isPrimary = isPrimary
                )
            )
        }

        // Upper Jaw
        if (viewMode == ChartViewMode.UPPER || viewMode == ChartViewMode.BOTH) {
            val oy = 0f
            if (showPermanent) {
                ToothDentitionRules.UPPER_PERM.forEach { fdi ->
                    val u = fdi % 10
                    teethArtMap[u]?.let { art ->
                        processTooth(fdi, art, isLowerJaw = false, oy = oy, isPrimary = false)
                    }
                }
            }
            if (showPrimary) {
                ToothDentitionRules.UPPER_PRIM.forEach { fdi ->
                    val u = fdi % 10
                    val srcU = SRC[u - 1]
                    teethArtMap[srcU]?.let { art ->
                        processTooth(fdi, art, isLowerJaw = false, oy = oy, isPrimary = true, primUnit = u)
                    }
                }
            }
        }

        // Lower Jaw
        if (viewMode == ChartViewMode.LOWER || viewMode == ChartViewMode.BOTH) {
            val oy = if (viewMode == ChartViewMode.BOTH) hh + 10f else 0f
            if (showPermanent) {
                ToothDentitionRules.LOWER_PERM.forEach { fdi ->
                    val u = fdi % 10
                    teethArtMap[u]?.let { art ->
                        processTooth(fdi, art, isLowerJaw = true, oy = oy, isPrimary = false)
                    }
                }
            }
            if (showPrimary) {
                ToothDentitionRules.LOWER_PRIM.forEach { fdi ->
                    val u = fdi % 10
                    val srcU = SRC[u - 1]
                    teethArtMap[srcU]?.let { art ->
                        processTooth(fdi, art, isLowerJaw = true, oy = oy, isPrimary = true, primUnit = u)
                    }
                }
            }
        }

        return placements
    }
}
