package com.aoclinic.app.feature.chart

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.i18n.LocaleManager
import com.aoclinic.app.core.ui.chart.OdontogramArt
import com.aoclinic.app.core.ui.chart.ToothGeometry
import com.aoclinic.app.core.ui.chart.ToothPlacement
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ToothDentitionRules
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering
import com.aoclinic.app.domain.model.ToothSelectionState
import com.aoclinic.app.domain.model.ToothSourceKind
import com.aoclinic.app.domain.model.ToothState
import com.aoclinic.app.domain.model.ToothStatus
import com.aoclinic.app.domain.model.ToothVisual
import com.aoclinic.app.domain.model.ToothColorKey
import com.aoclinic.app.domain.model.Treatment
import com.aoclinic.app.domain.model.TreatmentState
import com.aoclinic.app.domain.model.Finding
import kotlin.math.max

@Composable
fun ToothChart(
    visuals: Map<Int, ToothVisual>,
    selection: ToothSelectionState,
    onSelectionChange: (ToothSelectionState) -> Unit,
    notation: ToothNotation,
    ageYears: Int,
    rawFindings: List<Finding> = emptyList(),
    treatments: List<Treatment> = emptyList(),
    view: ChartViewMode = ChartViewMode.BOTH,
    onViewChange: (ChartViewMode) -> Unit = {},
    keepPrimary: Boolean = false,
    onKeepPrimaryChange: (Boolean) -> Unit = {},
    overrides: Set<Int> = emptySet(),
    onOverridesChange: (Set<Int>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val teethArtMap = remember(context) { OdontogramArt.getTeeth(context) }
    var isLegendOpen by remember { mutableStateOf(false) }
    val isArabicChart = LocaleManager.isArabic()

    val toothStatuses = remember(rawFindings, treatments, ageYears) {
        ToothStatus.build(rawFindings, treatments, ageYears)
    }

    val absentFdis = remember(visuals) {
        visuals.filter { (_, v) -> v.state == ToothState.MISSING || v.state == ToothState.EXTRACTED }.keys
    }

    val primaryOnly = ToothDentitionRules.primaryOnly(ageYears)
    val showPermanent = ToothDentitionRules.showPermanent(ageYears)
    val showPrimary = ToothDentitionRules.showPrimary(ageYears, keepPrimary)

    val selectableTeeth = remember(ageYears, overrides, visuals, showPermanent, showPrimary) {
        com.aoclinic.app.domain.model.SelectableTeeth.compute(ageYears, overrides, visuals, showPermanent, showPrimary)
    }

    val hh = if (primaryOnly) 170f else 322f
    val jawHeight = 2 * hh + 10f
    val totalH = jawHeight + 28f
    val canvasAspectRatio = 550f / totalH

    val placements = remember(teethArtMap, ageYears, keepPrimary, overrides) {
        ToothGeometry.computePlacements(teethArtMap, ageYears, ChartViewMode.BOTH, keepPrimary, overrides)
    }

    val unhealthyPlacements = remember(placements, toothStatuses) {
        placements.filter { p ->
            val status = toothStatuses[p.fdi]
            status != null && status.sourceKind != ToothSourceKind.HEALTHY
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val inkColor = AoTheme.colors.ink
    val primaryColor = AoTheme.colors.primary
    val tealTint = AoTheme.colors.tealTint
    val dangerColor = AoTheme.colors.danger
    val warningColor = AoTheme.colors.warning
    val successColor = AoTheme.colors.success
    val surfaceColor = AoTheme.colors.surface

    var dragStartTooth by remember { mutableStateOf<Int?>(null) }
    var dragInitialSelection by remember { mutableStateOf<ToothSelectionState?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(canvasAspectRatio)
                    .clip(RoundedCornerShape(16.dp))
                    .background(surfaceColor)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(canvasAspectRatio)
                        .pointerInput(placements, selection, ageYears, overrides) {
                            detectTapGestures { tapOffset ->
                                val canvasWidthPx = size.width.toFloat()
                                val sPx = canvasWidthPx / 550f
                                val tapArt = Offset(tapOffset.x / sPx, tapOffset.y / sPx)

                                val nestedMatch = placements.firstOrNull { p ->
                                    p.isPrimary && p.bounds.contains(tapArt)
                                }
                                val match = nestedMatch ?: placements.filter { p ->
                                    val maxDim = max(p.bounds.width, p.bounds.height)
                                    (p.center - tapArt).getDistance() <= 0.55f * maxDim
                                }.minByOrNull { p ->
                                    val dist = (p.center - tapArt).getDistance()
                                    if (p.ghost) dist + 1000f else dist
                                }

                                match?.let { p ->
                                    if (p.ghost) {
                                        onOverridesChange(overrides + p.fdi)
                                        val newSel = selection.copy(selected = selection.selected + p.fdi)
                                        onSelectionChange(newSel)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else {
                                        val newSel = selection.toggle(p.fdi, absentFdis, ageYears, overrides)
                                        onSelectionChange(newSel)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                        }
                ) {
                    val canvasWidthPx = size.width
                    val sPx = canvasWidthPx / 550f

                    withTransform({
                        scale(sPx, sPx, pivot = Offset.Zero)
                    }) {
                        placements.forEach { placement ->
                            val status = toothStatuses[placement.fdi] ?: ToothStatus(
                                state = ToothState.HEALTHY,
                                colorKey = ToothColorKey.HEALTHY,
                                label = com.aoclinic.app.domain.model.Bilingual("Healthy", "سليم"),
                                sourceKind = ToothSourceKind.HEALTHY
                            )
                            val visual = visuals[placement.fdi] ?: ToothVisual(placement.fdi)
                            val isSelected = placement.fdi in selection.selected
                            val alpha = if (placement.ghost || status.sourceKind == ToothSourceKind.MISSING) 0.35f else 1.0f

                            val fillColor = when (status.colorKey) {
                                ToothColorKey.MUTED_GREY -> Color(0xFF94A3B8)
                                ToothColorKey.DANGER_RED -> Color(0xFFDC2626)
                                ToothColorKey.TEAL -> Color(0xFF0D9488)
                                ToothColorKey.ORANGE -> Color(0xFFF97316)
                                ToothColorKey.GREEN -> Color(0xFF16A34A)
                                ToothColorKey.GREY -> Color(0xFF64748B)
                                ToothColorKey.TEAL_40 -> Color(0xFF0D9488).copy(alpha = 0.4f)
                                ToothColorKey.ORANGE_40 -> Color(0xFFF97316).copy(alpha = 0.4f)
                                ToothColorKey.GREEN_40 -> Color(0xFF16A34A).copy(alpha = 0.4f)
                                ToothColorKey.GREY_40 -> Color(0xFF64748B).copy(alpha = 0.4f)
                                ToothColorKey.HEALTHY -> surfaceColor
                            }

                            // Fill silhouette path
                            drawPath(path = placement.shadowPath, color = fillColor.copy(alpha = alpha))

                            // Tooth state shapes
                            when (visual.state) {
                                ToothState.CROWN -> drawPath(path = placement.outlinePath, color = primaryColor.copy(alpha = 0.6f * alpha), style = Stroke(width = 5f))
                                ToothState.IMPLANT -> {
                                    val c = Offset(placement.center.x, placement.center.y + 16f)
                                    drawCircle(primaryColor.copy(alpha = alpha), radius = 4f, center = c, style = Stroke(width = 1.5f))
                                }
                                ToothState.BRIDGE_UNIT -> {
                                    val c = placement.center
                                    drawLine(primaryColor.copy(alpha = alpha), Offset(c.x - 12f, c.y), Offset(c.x + 12f, c.y), strokeWidth = 4f)
                                }
                                ToothState.IMPACTED -> {
                                    val c = placement.center
                                    drawLine(warningColor.copy(alpha = alpha), Offset(c.x, c.y - 8f), Offset(c.x, c.y + 8f), strokeWidth = 2f)
                                }
                                ToothState.FRACTURED -> {
                                    val b = placement.bounds
                                    val path = Path().apply {
                                        moveTo(b.left + 2f, b.top + 5f)
                                        lineTo(b.left + b.width * 0.5f, b.top + b.height * 0.5f)
                                        lineTo(b.right - 2f, b.bottom - 2f)
                                    }
                                    drawPath(path, dangerColor.copy(alpha = alpha), style = Stroke(width = 2f))
                                }
                                else -> {}
                            }

                            // Selection ring / outline
                            val strokeWidth = if (isSelected) 4f else 1.5f
                            val strokeColor = if (isSelected) primaryColor else inkColor.copy(alpha = alpha)
                            drawPath(
                                path = placement.outlinePath,
                                color = strokeColor,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }

                        // Selection badges
                        placements.forEach { placement ->
                            if (placement.fdi in selection.selected) {
                                val isNested = placement.isPrimary && !primaryOnly
                                val badgeRadius = if (isNested) 5.5f else 7f
                                val badgeCenter = Offset(placement.bounds.right - 8f, placement.bounds.top + 8f)
                                drawCircle(primaryColor, radius = badgeRadius, center = badgeCenter)
                            }
                        }
                    }

                    // Render FDI labels inside teeth in ink
                    placements.forEach { placement ->
                        val labelText = ToothNumbering.display(placement.fdi, notation)
                        val fontSizeSp = if (!placement.isPrimary || primaryOnly) 14.sp else 11.sp
                        val centerPx = Offset(placement.center.x * sPx, placement.center.y * sPx)

                        val textResult = textMeasurer.measure(
                            text = labelText,
                            style = TextStyle(
                                fontSize = fontSizeSp,
                                fontWeight = FontWeight.Bold,
                                color = inkColor.copy(alpha = if (!placement.ghost) 1f else 0.4f)
                            )
                        )
                        val textOffset = Offset(
                            centerPx.x - textResult.size.width / 2f,
                            centerPx.y - textResult.size.height / 2f
                        )
                        drawText(textResult, topLeft = textOffset)
                    }

                    // Render Callout Column beside chart with 1dp leader lines
                    val cappedCallouts = unhealthyPlacements.take(10)
                    val remainingCount = unhealthyPlacements.size - 9

                    cappedCallouts.forEachIndexed { idx, placement ->
                        val status = toothStatuses[placement.fdi]
                        val isLastOverflowRow = idx == 9 && unhealthyPlacements.size > 10

                        val toothNoStr = ToothNumbering.display(placement.fdi, notation)
                        val calloutText = if (isLastOverflowRow) {
                            "+$remainingCount more"
                        } else {
                            "#$toothNoStr ${status?.label?.forLocale(isArabicChart) ?: ""}"
                        }

                        val toothRightEdgePx = Offset(placement.bounds.right * sPx, placement.center.y * sPx)
                        val calloutX = 460f * sPx
                        val calloutY = (30f + idx * 28f) * sPx

                        // Leader line 1dp
                        drawLine(
                            color = inkColor.copy(alpha = 0.5f),
                            start = toothRightEdgePx,
                            end = Offset(calloutX, calloutY + 6f * sPx),
                            strokeWidth = 1f * sPx
                        )

                        val textResult = textMeasurer.measure(
                            text = calloutText,
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkColor
                            )
                        )
                        drawText(textResult, topLeft = Offset(calloutX + 4f * sPx, calloutY))
                    }
                }
            }
        }
    }
}
