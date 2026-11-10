package com.aoclinic.app.feature.chart

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.RoundRect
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.chart.OdontogramArt
import com.aoclinic.app.core.ui.chart.ToothGeometry
import com.aoclinic.app.core.ui.chart.ToothPlacement
import com.aoclinic.app.core.ui.chart.ToothSelectionFormatter
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoSegmentedControl
import com.aoclinic.app.core.ui.components.SegmentedOption
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ToothDentitionRules
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering
import com.aoclinic.app.domain.model.ToothSelectionState
import com.aoclinic.app.domain.model.ToothState
import com.aoclinic.app.domain.model.ToothVisual
import com.aoclinic.app.domain.model.TreatmentState
import kotlin.math.max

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
    onKeepPrimaryChange: (Boolean) -> Unit = {},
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

    val selectableTeeth = remember(ageYears, overrides, visuals, showPermanent, showPrimary) {
        com.aoclinic.app.domain.model.SelectableTeeth.compute(ageYears, overrides, visuals, showPermanent, showPrimary)
    }

    val presentNonAbsentTeeth = selectableTeeth.all

    val hh = if (primaryOnly) 170f else 322f
    val jawHeight = when (view) {
        ChartViewMode.UPPER, ChartViewMode.LOWER -> hh
        ChartViewMode.BOTH -> 2 * hh + 10f
    }
    val totalH = jawHeight + 28f
    val canvasAspectRatio = 458f / totalH

    val placements = remember(teethArtMap, ageYears, view, keepPrimary, overrides) {
        ToothGeometry.computePlacements(teethArtMap, ageYears, view, keepPrimary, overrides)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // (1) One slim row: selection summary text & Clear button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val selCount = selection.selected.size
            val selText = if (selCount == 0) {
                stringResource(R.string.selection_none)
            } else {
                val countPart = pluralStringResource(R.plurals.selection_count, selCount, selCount)
                val formattedPart = ToothSelectionFormatter.formatSelection(selection.selected, presentNonAbsentTeeth, notation, context)
                if (formattedPart == stringResource(R.string.selection_scope_full)) {
                    "$countPart - $formattedPart"
                } else {
                    "$countPart - $formattedPart"
                }
            }
            Text(
                text = selText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = AoTheme.colors.ink,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selection.selected.isNotEmpty()) {
                TextButton(
                    onClick = { onSelectionChange(selection.clear()) },
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Text(
                        text = stringResource(R.string.selection_clear),
                        color = AoTheme.colors.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // (2) View Segmented Control (40dp height)
        AoSegmentedControl(
            options = listOf(
                SegmentedOption(ChartViewMode.UPPER, stringResource(R.string.chart_view_upper)),
                SegmentedOption(ChartViewMode.LOWER, stringResource(R.string.chart_view_lower)),
                SegmentedOption(ChartViewMode.BOTH, stringResource(R.string.chart_view_both))
            ),
            selectedOption = view,
            onOptionSelected = onViewChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        )

        // (3) THE CHART CANVAS (Starts 8dp under control)
        val textMeasurer = rememberTextMeasurer()
        val inkColor = AoTheme.colors.ink
        val primaryColor = AoTheme.colors.primary
        val tealTint = AoTheme.colors.tealTint
        val dangerColor = AoTheme.colors.danger
        val warningColor = AoTheme.colors.warning
        val successColor = AoTheme.colors.success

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
                        .pointerInput(placements, selection, ageYears, overrides) {
                            detectTapGestures { tapOffset ->
                                val canvasWidthPx = size.width.toFloat()
                                val sPx = canvasWidthPx / 458f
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
                        .pointerInput(placements, selection, ageYears, overrides) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    val canvasWidthPx = size.width.toFloat()
                                    val sPx = canvasWidthPx / 458f
                                    val startArt = Offset(startOffset.x / sPx, startOffset.y / sPx)

                                    val hit = placements.firstOrNull { p ->
                                        val maxDim = max(p.bounds.width, p.bounds.height)
                                        (p.center - startArt).getDistance() <= 0.55f * maxDim
                                    }
                                    if (hit != null && !hit.ghost) {
                                        dragStartTooth = hit.fdi
                                        dragInitialSelection = selection
                                    } else {
                                        dragStartTooth = null
                                        dragInitialSelection = null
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
                                onDrag = { change, _ ->
                                    val startFdi = dragStartTooth
                                    val initSel = dragInitialSelection
                                    if (startFdi != null && initSel != null) {
                                        val canvasWidthPx = size.width.toFloat()
                                        val sPx = canvasWidthPx / 458f
                                        val currArt = Offset(change.position.x / sPx, change.position.y / sPx)

                                        val currHit = placements.firstOrNull { p ->
                                            val maxDim = max(p.bounds.width, p.bounds.height)
                                            (p.center - currArt).getDistance() <= 0.55f * maxDim
                                        }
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
                    val canvasWidthPx = size.width
                    val sPx = canvasWidthPx / 458f

                    // Single global transform so stroke widths remain in artwork units
                    withTransform({
                        scale(sPx, sPx, pivot = Offset.Zero)
                    }) {
                        placements.forEach { placement ->
                            val visual = visuals[placement.fdi] ?: ToothVisual(placement.fdi)
                            val isSelected = placement.fdi in selection.selected
                            val alpha = if (placement.ghost || visual.state == ToothState.MISSING || visual.state == ToothState.EXTRACTED) {
                                if (visual.state == ToothState.MISSING || visual.state == ToothState.EXTRACTED) 0.3f else 0.22f
                            } else 1.0f

                            renderPlacementLayers(
                                placement = placement,
                                visual = visual,
                                isSelected = isSelected,
                                alpha = alpha,
                                primaryColor = primaryColor,
                                tealTint = tealTint,
                                inkColor = inkColor,
                                dangerColor = dangerColor,
                                warningColor = warningColor,
                                successColor = successColor
                            )
                        }

                        // Layer 5: Selection Badges drawn AFTER all tooth shapes so never covered by neighbor
                        placements.forEach { placement ->
                            if (placement.fdi in selection.selected) {
                                val isNested = placement.isPrimary && !primaryOnly
                                val badgeRadius = if (isNested) 5.5f else 7f
                                val badgeCenter = Offset(placement.bounds.right - 8f, placement.bounds.top + 8f)

                                drawCircle(primaryColor, radius = badgeRadius, center = badgeCenter)

                                // White check mark inside badge
                                val checkPath = Path().apply {
                                    val r = badgeRadius
                                    moveTo(badgeCenter.x - r * 0.45f, badgeCenter.y)
                                    lineTo(badgeCenter.x - r * 0.1f, badgeCenter.y + r * 0.4f)
                                    lineTo(badgeCenter.x + r * 0.5f, badgeCenter.y - r * 0.4f)
                                }
                                val checkStroke = if (isNested) 1.4f else 1.8f
                                drawPath(
                                    path = checkPath,
                                    color = Color.White,
                                    style = Stroke(width = checkStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }

                    // Render labels
                    placements.forEach { placement ->
                        val labelText = ToothNumbering.display(placement.fdi, notation)
                        val fontSizeSp = if (!placement.isPrimary || primaryOnly) 15.sp else 11.sp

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

                    // Render count badge numbers if itemCount >= 2
                    placements.forEach { placement ->
                        val visual = visuals[placement.fdi] ?: ToothVisual(placement.fdi)
                        if (visual.treatment != null && visual.itemCount >= 2) {
                            val badgeCenterPx = Offset((placement.bounds.right - 6f) * sPx, (placement.bounds.bottom - 6f) * sPx)
                            val textResult = textMeasurer.measure(
                                text = visual.itemCount.toString(),
                                style = TextStyle(
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                            val textOffset = Offset(
                                badgeCenterPx.x - textResult.size.width / 2f,
                                badgeCenterPx.y - textResult.size.height / 2f
                            )
                            drawText(textResult, topLeft = textOffset)
                        }
                    }
                }
            }
        }

        // (4) Horizontally scrollable row of quick chips directly UNDER chart (36dp height, 13sp text, 8dp spacing)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (q in 1..4) {
                FilterChip(
                    selected = false,
                    onClick = {
                        onSelectionChange(selection.selectQuadrant(q, isPrimary = false, absentFdis, ageYears, overrides, selectableTeeth))
                    },
                    label = { Text(stringResource(R.string.selection_quadrant, q), fontSize = 13.sp) }
                )
            }
            FilterChip(
                selected = false,
                onClick = {
                    onSelectionChange(selection.selectArch(isUpper = true, isPrimary = false, absentFdis, ageYears, overrides, selectableTeeth))
                },
                label = { Text(stringResource(R.string.selection_upper_arch), fontSize = 13.sp) }
            )
            FilterChip(
                selected = false,
                onClick = {
                    onSelectionChange(selection.selectArch(isUpper = false, isPrimary = false, absentFdis, ageYears, overrides, selectableTeeth))
                },
                label = { Text(stringResource(R.string.selection_lower_arch), fontSize = 13.sp) }
            )
            FilterChip(
                selected = false,
                onClick = {
                    onSelectionChange(selection.selectFullMouth(isPrimary = false, absentFdis, ageYears, overrides, selectableTeeth))
                },
                label = { Text(stringResource(R.string.selection_full_mouth), fontSize = 13.sp) }
            )

            if (showPermanent && showPrimary) {
                FilterChip(
                    selected = false,
                    onClick = {
                        onSelectionChange(selection.selectFullMouth(isPrimary = true, absentFdis, ageYears, overrides, selectableTeeth))
                    },
                    label = { Text(stringResource(R.string.selection_primary_present), fontSize = 13.sp) }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        onSelectionChange(selection.selectFullMouth(isPrimary = false, absentFdis, ageYears, overrides, selectableTeeth))
                    },
                    label = { Text(stringResource(R.string.selection_permanent_present), fontSize = 13.sp) }
                )
            }

            if (ageYears >= 13) {
                FilterChip(
                    selected = keepPrimary,
                    onClick = { onKeepPrimaryChange(!keepPrimary) },
                    label = {
                        Text(
                            if (keepPrimary) stringResource(R.string.chart_hide_primary) else stringResource(R.string.chart_retained_primary),
                            fontSize = 13.sp
                        )
                    }
                )
            }
        }

        // (5) Hint line & Legend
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

private fun DrawScope.renderPlacementLayers(
    placement: ToothPlacement,
    visual: ToothVisual,
    isSelected: Boolean,
    alpha: Float,
    primaryColor: Color,
    tealTint: Color,
    inkColor: Color,
    dangerColor: Color,
    warningColor: Color,
    successColor: Color
) {
    val fillTint = if (visual.state == ToothState.FILLED) primaryColor.copy(alpha = 0.85f * alpha)
    else tealTint.copy(alpha = 0.5f * alpha)

    // Layer 1: Shadow Path
    drawPath(path = placement.shadowPath, color = fillTint)

    // Layer 2: State Decorations
    when (visual.state) {
        ToothState.CARIES -> {
            clipPath(placement.shadowPath) {
                var x = -50f
                while (x < placement.bounds.width + 100f) {
                    drawLine(
                        color = dangerColor.copy(alpha = alpha),
                        start = Offset(x, placement.bounds.top - 10f),
                        end = Offset(x - 30f, placement.bounds.bottom + 10f),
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
                center = Offset(placement.center.x, placement.center.y + 16f)
            )
        }
        ToothState.CROWN -> {
            drawPath(
                path = placement.outlinePath,
                color = primaryColor.copy(alpha = 0.6f * alpha),
                style = Stroke(width = 5f)
            )
        }
        ToothState.EXTRACTED -> {
            val b = placement.bounds
            drawLine(inkColor.copy(alpha = alpha), Offset(b.left, b.top), Offset(b.right, b.bottom), strokeWidth = 2f)
            drawLine(inkColor.copy(alpha = alpha), Offset(b.right, b.top), Offset(b.left, b.bottom), strokeWidth = 2f)
        }
        ToothState.IMPLANT -> {
            val c = Offset(placement.center.x, placement.center.y + 16f)
            drawCircle(primaryColor.copy(alpha = alpha), radius = 4f, center = c, style = Stroke(width = 1.5f))
            drawLine(primaryColor.copy(alpha = alpha), Offset(c.x - 3f, c.y), Offset(c.x + 3f, c.y), strokeWidth = 1.5f)
            drawLine(primaryColor.copy(alpha = alpha), Offset(c.x, c.y - 3f), Offset(c.x, c.y + 3f), strokeWidth = 1.5f)
        }
        ToothState.BRIDGE_UNIT -> {
            val c = placement.center
            drawLine(primaryColor.copy(alpha = alpha), Offset(c.x - 12f, c.y), Offset(c.x + 12f, c.y), strokeWidth = 4f)
        }
        ToothState.IMPACTED -> {
            val c = placement.center
            drawLine(warningColor.copy(alpha = alpha), Offset(c.x, c.y - 8f), Offset(c.x, c.y + 8f), strokeWidth = 2f)
            drawLine(warningColor.copy(alpha = alpha), Offset(c.x, c.y + 8f), Offset(c.x - 4f, c.y + 4f), strokeWidth = 2f)
            drawLine(warningColor.copy(alpha = alpha), Offset(c.x, c.y + 8f), Offset(c.x + 4f, c.y + 4f), strokeWidth = 2f)
        }
        ToothState.FRACTURED -> {
            val b = placement.bounds
            val path = Path().apply {
                moveTo(b.left + 2f, b.top + 5f)
                lineTo(b.left + b.width * 0.5f, b.top + b.height * 0.5f)
                lineTo(b.left + b.width * 0.3f, b.top + b.height * 0.7f)
                lineTo(b.right - 2f, b.bottom - 2f)
            }
            drawPath(path, dangerColor.copy(alpha = alpha), style = Stroke(width = 2f))
        }
        ToothState.OTHER -> {
            drawCircle(primaryColor.copy(alpha = alpha), radius = 2.5f, center = placement.center)
        }
        else -> {}
    }

    // Treatment Rings (Rounded rectangle inflated by 3 units with corner radius 14 units)
    if (visual.treatment != null) {
        val ringColor = when (visual.treatment) {
            TreatmentState.PLANNED, TreatmentState.ACCEPTED -> warningColor
            TreatmentState.IN_PROGRESS -> primaryColor
            TreatmentState.COMPLETED -> successColor
        }
        val strokeStyle = if (visual.treatment == TreatmentState.PLANNED) {
            Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 2f), 0f))
        } else Stroke(width = 2f)

        val inflatedRect = placement.bounds.inflate(3f)
        drawRoundRect(
            color = ringColor.copy(alpha = alpha),
            topLeft = Offset(inflatedRect.left, inflatedRect.top),
            size = Size(inflatedRect.width, inflatedRect.height),
            cornerRadius = CornerRadius(14f, 14f),
            style = strokeStyle
        )

        // Draw clock mark inside IN_PROGRESS ring or check mark inside COMPLETED ring
        if (visual.treatment == TreatmentState.IN_PROGRESS) {
            val clockCenter = Offset(inflatedRect.right - 2f, inflatedRect.top + 2f)
            drawCircle(ringColor.copy(alpha = alpha), radius = 3.5f, center = clockCenter)
            drawLine(Color.White, clockCenter, Offset(clockCenter.x, clockCenter.y - 2f), strokeWidth = 1f)
            drawLine(Color.White, clockCenter, Offset(clockCenter.x + 1.5f, clockCenter.y), strokeWidth = 1f)
        } else if (visual.treatment == TreatmentState.COMPLETED) {
            val checkCenter = Offset(inflatedRect.right - 2f, inflatedRect.top + 2f)
            drawCircle(ringColor.copy(alpha = alpha), radius = 3.5f, center = checkCenter)
            val check = Path().apply {
                moveTo(checkCenter.x - 2f, checkCenter.y)
                lineTo(checkCenter.x - 0.5f, checkCenter.y + 1.5f)
                lineTo(checkCenter.x + 2f, checkCenter.y - 1.5f)
            }
            drawPath(check, Color.White, style = Stroke(width = 1f, cap = StrokeCap.Round))
        }

        // Draw count badge background if 2 or more plan items
        if (visual.itemCount >= 2) {
            val badgeRadius = 5.5f
            val badgeCenter = Offset(placement.bounds.right - 6f, placement.bounds.bottom - 6f)
            drawCircle(ringColor.copy(alpha = alpha), radius = badgeRadius, center = badgeCenter)
        }
    }

    if (visual.hasNote) {
        drawCircle(color = warningColor.copy(alpha = alpha), radius = 3f, center = Offset(placement.bounds.right - 2f, placement.bounds.top + 2f))
    }

    // Layer 3: Outline Path
    val strokeWidth = if (isSelected) 4f else 2f
    val strokeColor = if (isSelected) primaryColor else inkColor.copy(alpha = alpha)
    val pathEffect = if (placement.ghost || visual.state == ToothState.MISSING || visual.state == ToothState.EXTRACTED) {
        PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
    } else null

    drawPath(
        path = placement.outlinePath,
        color = strokeColor,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pathEffect)
    )

    // Layer 4: Detail Lines
    placement.detailPaths.forEach { lPath ->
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
                LegendItem(
                    label = stringResource(R.string.legend_plan_proposed),
                    color = AoTheme.colors.warning,
                    isDashed = true
                )
                LegendItem(
                    label = stringResource(R.string.legend_plan_accepted),
                    color = AoTheme.colors.warning,
                    isRing = true
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendItem(
                    label = stringResource(R.string.treatment_in_progress),
                    color = AoTheme.colors.primary,
                    isRing = true
                )
                LegendItem(
                    label = stringResource(R.string.treatment_completed),
                    color = AoTheme.colors.success,
                    isRing = true
                )
                LegendItem(
                    label = stringResource(R.string.legend_plan_count),
                    color = AoTheme.colors.warning,
                    isBadge = true
                )
            }
        }
    }
}

@Composable
private fun LegendItem(
    label: String,
    color: Color,
    isRing: Boolean = false,
    isDashed: Boolean = false,
    isBadge: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isBadge) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(color),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "2", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        } else if (isRing || isDashed) {
            Canvas(modifier = Modifier.size(12.dp)) {
                val pathEffect = if (isDashed) PathEffect.dashPathEffect(floatArrayOf(3f, 2f), 0f) else null
                drawRoundRect(
                    color = color,
                    size = size,
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(width = 1.5f, pathEffect = pathEffect)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(text = label, fontSize = 11.sp, color = AoTheme.colors.ink)
    }
}
