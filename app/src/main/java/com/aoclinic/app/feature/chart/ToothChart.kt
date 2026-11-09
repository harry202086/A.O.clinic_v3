package com.aoclinic.app.feature.chart

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import com.aoclinic.app.core.ui.chart.OdontogramArt
import com.aoclinic.app.core.ui.chart.ToothArt
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoSegmentedControl
import com.aoclinic.app.core.ui.components.SegmentedOption
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.Surface
import com.aoclinic.app.domain.model.SurfaceState
import com.aoclinic.app.domain.model.ToothDentitionRules
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering
import com.aoclinic.app.domain.model.ToothSelectionState
import com.aoclinic.app.domain.model.ToothState
import com.aoclinic.app.domain.model.ToothVisual
import com.aoclinic.app.domain.model.TreatmentState
import kotlin.math.max
import kotlin.math.min

private data class RenderedToothInfo(
    val fdi: Int,
    val centerPx: Offset,
    val boundsPx: Rect,
    val isPrimary: Boolean,
    val isPresent: Boolean,
    val isAbsent: Boolean
)

@Composable
fun ToothChart(
    visuals: Map<Int, ToothVisual>,
    selection: ToothSelectionState,
    onSelectionChange: (ToothSelectionState) -> Unit,
    notation: ToothNotation,
    ageYears: Int,
    view: ChartViewMode = ChartViewMode.UPPER,
    onViewChange: (ChartViewMode) -> Unit = {},
    keepPrimary: Boolean = false,
    overrides: Set<Int> = emptySet(),
    onOverridesChange: (Set<Int>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val teethArtMap = remember(context) { OdontogramArt.getTeeth(context) }
    var isLegendOpen by remember { mutableStateOf(false) }

    val absentFdis = remember(visuals) {
        visuals.filter { (_, v) -> v.state == ToothState.MISSING || v.state == ToothState.EXTRACTED }.keys
    }

    val primaryOnly = ToothDentitionRules.primaryOnly(ageYears)
    val showPermanent = ToothDentitionRules.showPermanent(ageYears)
    val showPrimary = ToothDentitionRules.showPrimary(ageYears, keepPrimary)

    val hh = if (primaryOnly) 250f else 322f
    val totalH = when (view) {
        ChartViewMode.UPPER, ChartViewMode.LOWER -> hh
        ChartViewMode.BOTH -> 2 * hh + 10f
    }
    val canvasAspectRatio = 430f / totalH

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Toolbar Card
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Row 1: Selection Summary + Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val selList = selection.selected.sorted()
                    val selText = if (selList.isEmpty()) {
                        stringResource(R.string.selection_none)
                    } else {
                        val labels = selList.joinToString(", ") { ToothNumbering.display(it, notation) }
                        stringResource(R.string.selection_count_teeth, selList.size, labels)
                    }
                    Text(
                        text = selText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AoTheme.colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    if (selection.selected.isNotEmpty()) {
                        TextButton(onClick = { onSelectionChange(selection.clear()) }) {
                            Text(
                                text = stringResource(R.string.selection_clear),
                                color = AoTheme.colors.danger,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Row 2: View Mode Control
                AoSegmentedControl(
                    options = listOf(
                        SegmentedOption(ChartViewMode.UPPER, stringResource(R.string.chart_view_upper)),
                        SegmentedOption(ChartViewMode.LOWER, stringResource(R.string.chart_view_lower)),
                        SegmentedOption(ChartViewMode.BOTH, stringResource(R.string.chart_view_both))
                    ),
                    selectedOption = view,
                    onOptionSelected = onViewChange,
                    modifier = Modifier.fillMaxWidth()
                )

                // Row 3: Scrollable Quick Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Quadrant chips 1..4
                    for (q in 1..4) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                onSelectionChange(selection.selectQuadrant(q, isPrimary = false, absentFdis, ageYears, overrides))
                            },
                            label = { Text(stringResource(R.string.selection_quadrant, q), fontSize = 12.sp) }
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = {
                            onSelectionChange(selection.selectArch(isUpper = true, isPrimary = false, absentFdis, ageYears, overrides))
                        },
                        label = { Text(stringResource(R.string.selection_upper_arch), fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            onSelectionChange(selection.selectArch(isUpper = false, isPrimary = false, absentFdis, ageYears, overrides))
                        },
                        label = { Text(stringResource(R.string.selection_lower_arch), fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            onSelectionChange(selection.selectFullMouth(isPrimary = false, absentFdis, ageYears, overrides))
                        },
                        label = { Text(stringResource(R.string.selection_full_mouth), fontSize = 12.sp) }
                    )

                    if (showPermanent && showPrimary) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                onSelectionChange(selection.selectFullMouth(isPrimary = true, absentFdis, ageYears, overrides))
                            },
                            label = { Text(stringResource(R.string.selection_primary_present), fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                onSelectionChange(selection.selectFullMouth(isPrimary = false, absentFdis, ageYears, overrides))
                            },
                            label = { Text(stringResource(R.string.selection_permanent_present), fontSize = 12.sp) }
                        )
                    }

                    if (ageYears >= 13) {
                        FilterChip(
                            selected = keepPrimary,
                            onClick = { onViewChange(view) ; onSelectionChange(selection) },
                            label = {
                                Text(
                                    if (keepPrimary) stringResource(R.string.chart_hide_primary) else stringResource(R.string.chart_retained_primary),
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }
            }
        }

        // Canvas Area
        val textMeasurer = rememberTextMeasurer()
        var renderedTeeth by remember { mutableStateOf<List<RenderedToothInfo>>(emptyList()) }
        val inkColor = AoTheme.colors.ink
        val primaryColor = AoTheme.colors.primary
        val tealTint = AoTheme.colors.tealTint
        val dangerColor = AoTheme.colors.danger
        val warningColor = AoTheme.colors.warning
        val successColor = AoTheme.colors.success
        val surfaceColor = AoTheme.colors.surface

        val chartA11y = stringResource(R.string.tab_teeth) + " " + selection.selected.size

        var dragStartTooth by remember { mutableStateOf<Int?>(null) }
        var dragInitialSelection by remember { mutableStateOf<ToothSelectionState?>(null) }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(canvasAspectRatio)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AoTheme.colors.surface)
                    .semantics { contentDescription = chartA11y }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(canvasAspectRatio)
                        .pointerInput(renderedTeeth, selection, ageYears, overrides) {
                            detectTapGestures { tapOffset ->
                                val nestedMatch = renderedTeeth.firstOrNull { info ->
                                    info.isPrimary && info.boundsPx.contains(tapOffset)
                                }
                                val match = nestedMatch ?: renderedTeeth.minByOrNull { info ->
                                    (info.centerPx - tapOffset).getDistance()
                                }?.takeIf { info ->
                                    val radiusThreshold = 0.65f * max(info.boundsPx.width, info.boundsPx.height)
                                    (info.centerPx - tapOffset).getDistance() <= radiusThreshold
                                }

                                match?.let { info ->
                                    if (!info.isPresent) {
                                        val newOverrides = overrides + info.fdi
                                        onOverridesChange(newOverrides)
                                        val newSel = selection.copy(selected = selection.selected + info.fdi)
                                        onSelectionChange(newSel)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else {
                                        val newSel = selection.toggle(info.fdi, absentFdis, ageYears, overrides)
                                        onSelectionChange(newSel)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                        }
                        .pointerInput(renderedTeeth, selection, ageYears, overrides) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    val hit = renderedTeeth.firstOrNull { it.boundsPx.contains(startOffset) }
                                        ?: renderedTeeth.minByOrNull { (it.centerPx - startOffset).getDistance() }
                                            ?.takeIf { (it.centerPx - startOffset).getDistance() <= 0.65f * max(it.boundsPx.width, it.boundsPx.height) }
                                    if (hit != null && hit.isPresent) {
                                        dragStartTooth = hit.fdi
                                        dragInitialSelection = selection
                                    }
                                },
                                onDragEnd = {
                                    dragStartTooth = null
                                    dragInitialSelection = null
                                },
                                onDragCancel = {
                                    dragStartTooth = null
                                    dragInitialSelection = null
                                },
                                onDrag = { change, dragAmount ->
                                    val startFdi = dragStartTooth
                                    val initSel = dragInitialSelection
                                    if (startFdi != null && initSel != null) {
                                        val currHit = renderedTeeth.firstOrNull { it.boundsPx.contains(change.position) }
                                            ?: renderedTeeth.minByOrNull { (it.centerPx - change.position).getDistance() }
                                                ?.takeIf { (it.centerPx - change.position).getDistance() <= 0.65f * max(it.boundsPx.width, it.boundsPx.height) }
                                        if (currHit != null) {
                                            val newSel = initSel.selectRange(startFdi, currHit.fdi, absentFdis, ageYears, overrides)
                                            if (newSel.selected != selection.selected) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectionChange(newSel)
                                            }
                                        }
                                        change.consume()
                                    }
                                }
                            )
                        }
                ) {
                    val canvasW = size.width
                    val sPx = canvasW / 430f

                    val srcShapes = intArrayOf(1, 2, 3, 6, 7)
                    val primScales = floatArrayOf(0.62f, 0.60f, 0.64f, 0.50f, 0.52f)

                    val newRendered = mutableListOf<RenderedToothInfo>()

                    fun drawToothItem(
                        fdi: Int,
                        art: ToothArt,
                        isLowerJaw: Boolean,
                        oy: Float,
                        isPrimary: Boolean,
                        primUnit: Int = 1
                    ) {
                        val mirrored = ToothDentitionRules.isMirroredHorizontally(fdi)
                        val isPres = ToothDentitionRules.isPresent(fdi, ageYears, overrides)
                        val visual = visuals[fdi] ?: ToothVisual(fdi)
                        val isAbsent = visual.state == ToothState.MISSING || visual.state == ToothState.EXTRACTED
                        val isSelected = fdi in selection.selected

                        val alpha = if (!isPres || isAbsent) (if (isAbsent) 0.3f else 0.22f) else 1.0f

                        val tyBase = oy
                        val tx = if (mirrored) 430f else 0f
                        val ty = if (isLowerJaw) 322f + tyBase else tyBase
                        val sx = if (mirrored) -1f else 1f
                        val sy = if (isLowerJaw) -1f else 1f

                        val centerPx: Offset
                        val boundsPx: Rect

                        if (!isPrimary) {
                            val px = tx + sx * art.slotCenter.x
                            val py = ty + sy * art.slotCenter.y
                            centerPx = Offset(px * sPx, py * sPx)

                            val bL = min(tx + sx * art.bounds.left, tx + sx * art.bounds.right)
                            val bR = max(tx + sx * art.bounds.left, tx + sx * art.bounds.right)
                            val bT = min(ty + sy * art.bounds.top, ty + sy * art.bounds.bottom)
                            val bB = max(ty + sy * art.bounds.top, ty + sy * art.bounds.bottom)
                            boundsPx = Rect(bL * sPx, bT * sPx, bR * sPx, bB * sPx)

                            withTransform({
                                scale(sPx, sPx, Offset.Zero)
                                translate(tx, ty)
                                scale(sx, sy)
                            }) {
                                renderToothGraphicLayers(
                                    art = art,
                                    visual = visual,
                                    isSelected = isSelected,
                                    isPresent = isPres,
                                    alpha = alpha,
                                    primaryColor = primaryColor,
                                    tealTint = tealTint,
                                    inkColor = inkColor,
                                    dangerColor = dangerColor,
                                    warningColor = warningColor,
                                    successColor = successColor,
                                    surfaceColor = surfaceColor
                                )
                            }
                        } else {
                            val sc = if (primaryOnly) primScales[primUnit - 1] * 1.4f else primScales[primUnit - 1]
                            val permArt = teethArtMap[primUnit] ?: art
                            val slotP = if (primaryOnly) permArt.slotCenter else Offset(
                                215f + (permArt.slotCenter.x - 215f) * 0.74f,
                                82f + permArt.slotCenter.y * 0.74f
                            )

                            val px = tx + sx * slotP.x
                            val py = ty + sy * slotP.y
                            centerPx = Offset(px * sPx, py * sPx)

                            val halfW = art.bounds.width * sc * 0.5f * sPx
                            val halfH = art.bounds.height * sc * 0.5f * sPx
                            boundsPx = Rect(centerPx.x - halfW, centerPx.y - halfH, centerPx.x + halfW, centerPx.y + halfH)

                            withTransform({
                                scale(sPx, sPx, Offset.Zero)
                                translate(tx, ty)
                                scale(sx, sy)
                                translate(slotP.x, slotP.y)
                                scale(sc, sc)
                                translate(-art.slotCenter.x, -art.slotCenter.y)
                            }) {
                                renderToothGraphicLayers(
                                    art = art,
                                    visual = visual,
                                    isSelected = isSelected,
                                    isPresent = isPres,
                                    alpha = alpha,
                                    primaryColor = primaryColor,
                                    tealTint = tealTint,
                                    inkColor = inkColor,
                                    dangerColor = dangerColor,
                                    warningColor = warningColor,
                                    successColor = successColor,
                                    surfaceColor = surfaceColor
                                )
                            }
                        }

                        // Render Label text & Selection badge un-flipped at centerPx
                        val labelText = ToothNumbering.display(fdi, notation)
                        val fontSizeSp = if (!isPrimary || primaryOnly) 14.sp else 10.sp
                        val textResult = textMeasurer.measure(
                            text = labelText,
                            style = TextStyle(
                                fontSize = fontSizeSp,
                                fontWeight = FontWeight.Bold,
                                color = inkColor.copy(alpha = if (isPres) 1f else 0.4f)
                            )
                        )
                        val textOffset = Offset(
                            centerPx.x - textResult.size.width / 2f,
                            centerPx.y - textResult.size.height / 2f
                        )
                        drawText(textResult, topLeft = textOffset)

                        if (isSelected) {
                            val badgeCenter = Offset(boundsPx.right, boundsPx.top)
                            drawCircle(primaryColor, radius = 9.dp.toPx(), center = badgeCenter)
                            drawCircle(Color.White, radius = 9.dp.toPx(), center = badgeCenter, style = Stroke(width = 1.5.dp.toPx()))
                        }

                        newRendered.add(
                            RenderedToothInfo(
                                fdi = fdi,
                                centerPx = centerPx,
                                boundsPx = boundsPx,
                                isPrimary = isPrimary,
                                isPresent = isPres,
                                isAbsent = isAbsent
                            )
                        )
                    }

                    // Render Upper Jaw
                    if (view == ChartViewMode.UPPER || view == ChartViewMode.BOTH) {
                        val oy = 0f
                        if (showPermanent) {
                            ToothDentitionRules.UPPER_PERM.forEach { fdi ->
                                val u = fdi % 10
                                teethArtMap[u]?.let { art ->
                                    drawToothItem(fdi, art, isLowerJaw = false, oy = oy, isPrimary = false)
                                }
                            }
                        }
                        if (showPrimary) {
                            ToothDentitionRules.UPPER_PRIM.forEach { fdi ->
                                val u = fdi % 10
                                val srcU = srcShapes[u - 1]
                                teethArtMap[srcU]?.let { art ->
                                    drawToothItem(fdi, art, isLowerJaw = false, oy = oy, isPrimary = true, primUnit = u)
                                }
                            }
                        }
                    }

                    // Render Lower Jaw
                    if (view == ChartViewMode.LOWER || view == ChartViewMode.BOTH) {
                        val oy = if (view == ChartViewMode.BOTH) hh + 10f else 0f
                        if (showPermanent) {
                            ToothDentitionRules.LOWER_PERM.forEach { fdi ->
                                val u = fdi % 10
                                teethArtMap[u]?.let { art ->
                                    drawToothItem(fdi, art, isLowerJaw = true, oy = oy, isPrimary = false)
                                }
                            }
                        }
                        if (showPrimary) {
                            ToothDentitionRules.LOWER_PRIM.forEach { fdi ->
                                val u = fdi % 10
                                val srcU = srcShapes[u - 1]
                                teethArtMap[srcU]?.let { art ->
                                    drawToothItem(fdi, art, isLowerJaw = true, oy = oy, isPrimary = true, primUnit = u)
                                }
                            }
                        }
                    }

                    renderedTeeth = newRendered
                }
            }
        }

        // Faded teeth hint & Collapsible Legend
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = AoTheme.colors.muted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.chart_ghost_hint),
                    fontSize = 11.sp,
                    color = AoTheme.colors.muted
                )
            }
            TextButton(onClick = { isLegendOpen = !isLegendOpen }) {
                Text(
                    text = stringResource(R.string.chart_legend),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.primary
                )
            }
        }

        AnimatedVisibility(visible = isLegendOpen) {
            ChartLegendCard()
        }
    }
}

private fun DrawScope.renderToothGraphicLayers(
    art: ToothArt,
    visual: ToothVisual,
    isSelected: Boolean,
    isPresent: Boolean,
    alpha: Float,
    primaryColor: Color,
    tealTint: Color,
    inkColor: Color,
    dangerColor: Color,
    warningColor: Color,
    successColor: Color,
    surfaceColor: Color
) {
    val fillTint = if (visual.state == ToothState.FILLED) primaryColor.copy(alpha = 0.85f * alpha)
    else tealTint.copy(alpha = 0.5f * alpha)

    // Layer 1: Shadow Path
    drawPath(path = art.shadowPath, color = fillTint)

    // Layer 2: State Decorations
    when (visual.state) {
        ToothState.CARIES -> {
            clipPath(art.shadowPath) {
                var x = -50f
                while (x < art.bounds.width + 100f) {
                    drawLine(
                        color = dangerColor.copy(alpha = alpha),
                        start = Offset(x, art.bounds.top - 10f),
                        end = Offset(x - 30f, art.bounds.bottom + 10f),
                        strokeWidth = 2.4f
                    )
                    x += 6f
                }
            }
        }
        ToothState.ROOT_CANAL -> {
            drawCircle(
                color = dangerColor.copy(alpha = alpha),
                radius = 3.5f,
                center = Offset(art.slotCenter.x, art.slotCenter.y + 16f)
            )
        }
        ToothState.CROWN -> {
            drawPath(
                path = art.outlinePath,
                color = primaryColor.copy(alpha = 0.6f * alpha),
                style = Stroke(width = 5f)
            )
        }
        ToothState.EXTRACTED -> {
            val b = art.bounds
            drawLine(inkColor.copy(alpha = alpha), Offset(b.left, b.top), Offset(b.right, b.bottom), strokeWidth = 2f)
            drawLine(inkColor.copy(alpha = alpha), Offset(b.right, b.top), Offset(b.left, b.bottom), strokeWidth = 2f)
        }
        ToothState.IMPLANT -> {
            val c = Offset(art.slotCenter.x, art.slotCenter.y + 16f)
            drawCircle(primaryColor.copy(alpha = alpha), radius = 4f, center = c, style = Stroke(width = 1.5f))
            drawLine(primaryColor.copy(alpha = alpha), Offset(c.x - 3f, c.y), Offset(c.x + 3f, c.y), strokeWidth = 1.5f)
            drawLine(primaryColor.copy(alpha = alpha), Offset(c.x, c.y - 3f), Offset(c.x, c.y + 3f), strokeWidth = 1.5f)
        }
        ToothState.BRIDGE_UNIT -> {
            val c = art.slotCenter
            drawLine(primaryColor.copy(alpha = alpha), Offset(c.x - 12f, c.y), Offset(c.x + 12f, c.y), strokeWidth = 4f)
        }
        ToothState.IMPACTED -> {
            val c = art.slotCenter
            drawLine(warningColor.copy(alpha = alpha), Offset(c.x, c.y - 8f), Offset(c.x, c.y + 8f), strokeWidth = 2f)
            drawLine(warningColor.copy(alpha = alpha), Offset(c.x, c.y + 8f), Offset(c.x - 4f, c.y + 4f), strokeWidth = 2f)
            drawLine(warningColor.copy(alpha = alpha), Offset(c.x, c.y + 8f), Offset(c.x + 4f, c.y + 4f), strokeWidth = 2f)
        }
        ToothState.FRACTURED -> {
            val b = art.bounds
            val path = Path().apply {
                moveTo(b.left + 2f, b.top + 5f)
                lineTo(b.left + b.width * 0.5f, b.top + b.height * 0.5f)
                lineTo(b.left + b.width * 0.3f, b.top + b.height * 0.7f)
                lineTo(b.right - 2f, b.bottom - 2f)
            }
            drawPath(path, dangerColor.copy(alpha = alpha), style = Stroke(width = 2f))
        }
        ToothState.OTHER -> {
            drawCircle(primaryColor.copy(alpha = alpha), radius = 2.5f, center = art.slotCenter)
        }
        else -> {}
    }

    // Treatment Rings
    if (visual.treatment != null) {
        val badgeColor = when (visual.treatment) {
            TreatmentState.PLANNED -> warningColor
            TreatmentState.IN_PROGRESS -> primaryColor
            TreatmentState.COMPLETED -> successColor
        }
        val strokeStyle = if (visual.treatment == TreatmentState.PLANNED) {
            Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 2f), 0f))
        } else Stroke(width = 2f)

        drawCircle(color = badgeColor.copy(alpha = alpha), radius = art.bounds.width * 0.55f, center = art.slotCenter, style = strokeStyle)
    }

    if (visual.hasNote) {
        drawCircle(color = warningColor.copy(alpha = alpha), radius = 3f, center = Offset(art.bounds.right - 2f, art.bounds.top + 2f))
    }

    // Layer 3: Outline Path
    val strokeWidth = if (isSelected) 4f else 2f
    val strokeColor = if (isSelected) primaryColor else inkColor.copy(alpha = alpha)
    val pathEffect = if (!isPresent || visual.state == ToothState.MISSING || visual.state == ToothState.EXTRACTED) {
        PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
    } else null

    drawPath(
        path = art.outlinePath,
        color = strokeColor,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pathEffect)
    )

    // Layer 4: Detail Lines
    art.detailPaths.forEach { lPath ->
        drawPath(
            path = lPath,
            color = inkColor.copy(alpha = 0.8f * alpha),
            style = Stroke(width = 1.1f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun ChartLegendCard() {
    AoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.chart_legend),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendItem(label = stringResource(R.string.tooth_state_healthy), color = AoTheme.colors.ink)
                LegendItem(label = stringResource(R.string.tooth_state_caries), color = AoTheme.colors.danger)
                LegendItem(label = stringResource(R.string.tooth_state_filled), color = AoTheme.colors.primary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendItem(label = stringResource(R.string.tooth_state_missing), color = AoTheme.colors.muted)
                LegendItem(label = stringResource(R.string.treatment_planned), color = AoTheme.colors.warning)
                LegendItem(label = stringResource(R.string.treatment_completed), color = AoTheme.colors.success)
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, fontSize = 11.sp, color = AoTheme.colors.ink)
    }
}
