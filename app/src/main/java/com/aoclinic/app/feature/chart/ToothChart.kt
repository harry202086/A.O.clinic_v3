package com.aoclinic.app.feature.chart

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.components.AoSegmentedControl
import com.aoclinic.app.core.ui.components.SegmentedOption
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.PalmerLabel
import com.aoclinic.app.domain.model.SelectionMode
import com.aoclinic.app.domain.model.Surface
import com.aoclinic.app.domain.model.SurfaceState
import com.aoclinic.app.domain.model.ToothDentition
import com.aoclinic.app.domain.model.ToothInfo
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering
import com.aoclinic.app.domain.model.ToothSelectionState
import com.aoclinic.app.domain.model.ToothState
import com.aoclinic.app.domain.model.ToothVisual
import com.aoclinic.app.domain.model.TreatmentState
import kotlin.math.cos
import kotlin.math.sin

enum class ChartViewMode {
    QUADRANTS,
    ARCH
}

@Composable
fun ToothChart(
    visuals: Map<Int, ToothVisual>,
    selectionState: ToothSelectionState,
    onSelectionChange: (ToothSelectionState) -> Unit,
    notation: ToothNotation = ToothNotation.PALMER,
    dentitionMode: ToothDentition = ToothDentition.PERMANENT,
    viewMode: ChartViewMode = ChartViewMode.QUADRANTS,
    onViewModeChange: (ChartViewMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isLegendOpen by remember { mutableStateOf(false) }
    var isRangeModeActive by remember { mutableStateOf(false) }
    var rangeFirstFdi by remember { mutableStateOf<Int?>(null) }

    val absentFdis = remember(visuals) {
        visuals.filter { (_, v) -> v.state == ToothState.MISSING || v.state == ToothState.EXTRACTED }.keys
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sticky Selection & Mode Toolbar
        SelectionToolbar(
            selectionState = selectionState,
            onSelectionChange = onSelectionChange,
            notation = notation,
            dentitionMode = dentitionMode,
            viewMode = viewMode,
            onViewModeChange = onViewModeChange,
            isRangeModeActive = isRangeModeActive,
            onToggleRangeMode = {
                isRangeModeActive = !isRangeModeActive
                rangeFirstFdi = null
            },
            isLegendOpen = isLegendOpen,
            onToggleLegend = { isLegendOpen = !isLegendOpen },
            absentFdis = absentFdis
        )

        // Collapsible Legend
        AnimatedVisibility(visible = isLegendOpen) {
            ChartLegendCard()
        }

        // Mixed Dentition Warning Banner
        if (selectionState.mixedDentition) {
            AoPill(
                text = stringResource(R.string.selection_mixed_warning),
                tone = AoPillTone.Warning
            )
        }

        // Force LayoutDirection LTR for Chart Content so patient's right is ALWAYS on viewer's LEFT
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            when (viewMode) {
                ChartViewMode.QUADRANTS -> {
                    QuadrantsView(
                        visuals = visuals,
                        selectionState = selectionState,
                        onSelectionChange = onSelectionChange,
                        notation = notation,
                        dentitionMode = dentitionMode,
                        isRangeModeActive = isRangeModeActive,
                        rangeFirstFdi = rangeFirstFdi,
                        onRangeFirstFdiChange = { rangeFirstFdi = it },
                        absentFdis = absentFdis
                    )
                }
                ChartViewMode.ARCH -> {
                    ArchView(
                        visuals = visuals,
                        selectionState = selectionState,
                        onSelectionChange = onSelectionChange,
                        notation = notation,
                        dentitionMode = dentitionMode,
                        absentFdis = absentFdis
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionToolbar(
    selectionState: ToothSelectionState,
    onSelectionChange: (ToothSelectionState) -> Unit,
    notation: ToothNotation,
    dentitionMode: ToothDentition,
    viewMode: ChartViewMode,
    onViewModeChange: (ChartViewMode) -> Unit,
    isRangeModeActive: Boolean,
    onToggleRangeMode: () -> Unit,
    isLegendOpen: Boolean,
    onToggleLegend: () -> Unit,
    absentFdis: Set<Int>
) {
    val count = selectionState.selected.size
    val selectedTextList = selectionState.selected.sorted().joinToString(", ") { fdi ->
        ToothNumbering.display(fdi, notation)
    }

    AoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Count & Selected Teeth Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (count > 0) {
                        stringResource(R.string.selection_count_teeth, count, selectedTextList)
                    } else {
                        stringResource(R.string.selection_none)
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleLegend, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = stringResource(R.string.chart_legend),
                            tint = if (isLegendOpen) AoTheme.colors.primary else AoTheme.colors.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // View Mode & Selection Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AoSegmentedControl(
                    options = listOf(
                        SegmentedOption(ChartViewMode.QUADRANTS, stringResource(R.string.chart_mode_quadrants)),
                        SegmentedOption(ChartViewMode.ARCH, stringResource(R.string.chart_mode_arch))
                    ),
                    selectedOption = viewMode,
                    onOptionSelected = onViewModeChange,
                    modifier = Modifier.width(220.dp)
                )

                // Single / Multi Toggle
                val isMulti = selectionState.mode == SelectionMode.MULTI
                Box(
                    modifier = Modifier
                        .clip(AoTheme.shapes.chip)
                        .background(if (isMulti) AoTheme.colors.primary else AoTheme.colors.surface)
                        .clickable {
                            val newMode = if (isMulti) SelectionMode.SINGLE else SelectionMode.MULTI
                            onSelectionChange(selectionState.copy(mode = newMode))
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isMulti) stringResource(R.string.selection_multi) else stringResource(R.string.selection_single),
                        fontSize = 12.sp,
                        color = if (isMulti) AoTheme.colors.onPrimary else AoTheme.colors.ink,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Selection Quick Chips Row (Horizontal Scroll)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Range chip
                ChipButton(
                    label = stringResource(R.string.selection_range),
                    isSelected = isRangeModeActive,
                    onClick = onToggleRangeMode
                )

                // Quadrant Chips
                (1..4).forEach { q ->
                    ChipButton(
                        label = stringResource(R.string.selection_quadrant, q),
                        isSelected = false,
                        onClick = {
                            onSelectionChange(selectionState.selectQuadrant(q, dentitionMode, absentFdis))
                        }
                    )
                }

                // Arch Chips
                ChipButton(
                    label = stringResource(R.string.selection_upper_arch),
                    isSelected = false,
                    onClick = {
                        onSelectionChange(selectionState.selectArch(isUpper = true, dentition = dentitionMode, absentFdis = absentFdis))
                    }
                )

                ChipButton(
                    label = stringResource(R.string.selection_lower_arch),
                    isSelected = false,
                    onClick = {
                        onSelectionChange(selectionState.selectArch(isUpper = false, dentition = dentitionMode, absentFdis = absentFdis))
                    }
                )

                // Full Mouth Chip
                ChipButton(
                    label = stringResource(R.string.selection_full_mouth),
                    isSelected = false,
                    onClick = {
                        onSelectionChange(selectionState.selectFullMouth(dentition = dentitionMode, absentFdis = absentFdis))
                    }
                )

                // Clear Button
                if (count > 0) {
                    ChipButton(
                        label = stringResource(R.string.selection_clear),
                        isSelected = false,
                        onClick = { onSelectionChange(selectionState.clear()) },
                        isDanger = true
                    )
                }
            }
        }
    }
}

@Composable
private fun ChipButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    isDanger: Boolean = false
) {
    val bg = when {
        isDanger -> AoTheme.colors.dangerContainer
        isSelected -> AoTheme.colors.primary
        else -> AoTheme.colors.surface
    }
    val contentColor = when {
        isDanger -> AoTheme.colors.danger
        isSelected -> AoTheme.colors.onPrimary
        else -> AoTheme.colors.ink
    }

    Box(
        modifier = Modifier
            .clip(AoTheme.shapes.chip)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected || isDanger) FontWeight.Bold else FontWeight.Medium,
            color = contentColor
        )
    }
}

@Composable
private fun QuadrantsView(
    visuals: Map<Int, ToothVisual>,
    selectionState: ToothSelectionState,
    onSelectionChange: (ToothSelectionState) -> Unit,
    notation: ToothNotation,
    dentitionMode: ToothDentition,
    isRangeModeActive: Boolean,
    rangeFirstFdi: Int?,
    onRangeFirstFdiChange: (Int?) -> Unit,
    absentFdis: Set<Int>
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Left: Upper Right (Q1)
            QuadrantCard(
                quadrant = 1,
                title = "Q1 • ${stringResource(R.string.selection_upper_arch)} R",
                teethInChartOrder = listOf(18, 17, 16, 15, 14, 13, 12, 11),
                primaryTeethInChartOrder = listOf(55, 54, 53, 52, 51),
                dentitionMode = dentitionMode,
                visuals = visuals,
                selectionState = selectionState,
                onSelectionChange = onSelectionChange,
                notation = notation,
                isRangeModeActive = isRangeModeActive,
                rangeFirstFdi = rangeFirstFdi,
                onRangeFirstFdiChange = onRangeFirstFdiChange,
                absentFdis = absentFdis,
                modifier = Modifier.weight(1f)
            )

            // Top Right: Upper Left (Q2)
            QuadrantCard(
                quadrant = 2,
                title = "Q2 • ${stringResource(R.string.selection_upper_arch)} L",
                teethInChartOrder = listOf(21, 22, 23, 24, 25, 26, 27, 28),
                primaryTeethInChartOrder = listOf(61, 62, 63, 64, 65),
                dentitionMode = dentitionMode,
                visuals = visuals,
                selectionState = selectionState,
                onSelectionChange = onSelectionChange,
                notation = notation,
                isRangeModeActive = isRangeModeActive,
                rangeFirstFdi = rangeFirstFdi,
                onRangeFirstFdiChange = onRangeFirstFdiChange,
                absentFdis = absentFdis,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Bottom Left: Lower Right (Q4)
            QuadrantCard(
                quadrant = 4,
                title = "Q4 • ${stringResource(R.string.selection_lower_arch)} R",
                teethInChartOrder = listOf(48, 47, 46, 45, 44, 43, 42, 41),
                primaryTeethInChartOrder = listOf(85, 84, 83, 82, 81),
                dentitionMode = dentitionMode,
                visuals = visuals,
                selectionState = selectionState,
                onSelectionChange = onSelectionChange,
                notation = notation,
                isRangeModeActive = isRangeModeActive,
                rangeFirstFdi = rangeFirstFdi,
                onRangeFirstFdiChange = onRangeFirstFdiChange,
                absentFdis = absentFdis,
                modifier = Modifier.weight(1f)
            )

            // Bottom Right: Lower Left (Q3)
            QuadrantCard(
                quadrant = 3,
                title = "Q3 • ${stringResource(R.string.selection_lower_arch)} L",
                teethInChartOrder = listOf(31, 32, 33, 34, 35, 36, 37, 38),
                primaryTeethInChartOrder = listOf(71, 72, 73, 74, 75),
                dentitionMode = dentitionMode,
                visuals = visuals,
                selectionState = selectionState,
                onSelectionChange = onSelectionChange,
                notation = notation,
                isRangeModeActive = isRangeModeActive,
                rangeFirstFdi = rangeFirstFdi,
                onRangeFirstFdiChange = onRangeFirstFdiChange,
                absentFdis = absentFdis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuadrantCard(
    quadrant: Int,
    title: String,
    teethInChartOrder: List<Int>,
    primaryTeethInChartOrder: List<Int>,
    dentitionMode: ToothDentition,
    visuals: Map<Int, ToothVisual>,
    selectionState: ToothSelectionState,
    onSelectionChange: (ToothSelectionState) -> Unit,
    notation: ToothNotation,
    isRangeModeActive: Boolean,
    rangeFirstFdi: Int?,
    onRangeFirstFdiChange: (Int?) -> Unit,
    absentFdis: Set<Int>,
    modifier: Modifier = Modifier
) {
    AoCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header with Palmer Corner Bracket Graphic if in Palmer mode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.primary
                )

                if (notation == ToothNotation.PALMER) {
                    PalmerBracketGraphic(quadrant = quadrant)
                }
            }

            // Permanent Row
            if (dentitionMode == ToothDentition.PERMANENT) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    teethInChartOrder.forEach { fdi ->
                        ToothItem(
                            fdi = fdi,
                            visual = visuals[fdi] ?: ToothVisual(fdi),
                            isSelected = fdi in selectionState.selected,
                            notation = notation,
                            isRangeModeActive = isRangeModeActive,
                            rangeFirstFdi = rangeFirstFdi,
                            onToothClick = {
                                handleToothTap(
                                    fdi = fdi,
                                    selectionState = selectionState,
                                    onSelectionChange = onSelectionChange,
                                    isRangeModeActive = isRangeModeActive,
                                    rangeFirstFdi = rangeFirstFdi,
                                    onRangeFirstFdiChange = onRangeFirstFdiChange,
                                    absentFdis = absentFdis
                                )
                            }
                        )
                    }
                }
            } else {
                // Primary Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    primaryTeethInChartOrder.forEach { fdi ->
                        ToothItem(
                            fdi = fdi,
                            visual = visuals[fdi] ?: ToothVisual(fdi),
                            isSelected = fdi in selectionState.selected,
                            notation = notation,
                            isRangeModeActive = isRangeModeActive,
                            rangeFirstFdi = rangeFirstFdi,
                            onToothClick = {
                                handleToothTap(
                                    fdi = fdi,
                                    selectionState = selectionState,
                                    onSelectionChange = onSelectionChange,
                                    isRangeModeActive = isRangeModeActive,
                                    rangeFirstFdi = rangeFirstFdi,
                                    onRangeFirstFdiChange = onRangeFirstFdiChange,
                                    absentFdis = absentFdis
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun handleToothTap(
    fdi: Int,
    selectionState: ToothSelectionState,
    onSelectionChange: (ToothSelectionState) -> Unit,
    isRangeModeActive: Boolean,
    rangeFirstFdi: Int?,
    onRangeFirstFdiChange: (Int?) -> Unit,
    absentFdis: Set<Int>
) {
    if (isRangeModeActive) {
        if (rangeFirstFdi == null) {
            onRangeFirstFdiChange(fdi)
            onSelectionChange(selectionState.toggle(fdi, absentFdis))
        } else {
            onSelectionChange(selectionState.selectRange(rangeFirstFdi, fdi, absentFdis))
            onRangeFirstFdiChange(null)
        }
    } else {
        onSelectionChange(selectionState.toggle(fdi, absentFdis))
    }
}

@Composable
private fun PalmerBracketGraphic(quadrant: Int) {
    val color = AoTheme.colors.primary
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 3f

        val path = Path()
        when (quadrant) {
            1 -> { // Q1 Upper Right: _| (bottom & right)
                path.moveTo(0f, h)
                path.lineTo(w, h)
                path.lineTo(w, 0f)
            }
            2 -> { // Q2 Upper Left: |_ (bottom & left)
                path.moveTo(0f, 0f)
                path.lineTo(0f, h)
                path.lineTo(w, h)
            }
            3 -> { // Q3 Lower Left: |¯ (top & left)
                path.moveTo(w, 0f)
                path.lineTo(0f, 0f)
                path.lineTo(0f, h)
            }
            4 -> { // Q4 Lower Right: ¯| (top & right)
                path.moveTo(0f, 0f)
                path.lineTo(w, 0f)
                path.lineTo(w, h)
            }
        }
        drawPath(path = path, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}

@Composable
private fun ToothItem(
    fdi: Int,
    visual: ToothVisual,
    isSelected: Boolean,
    notation: ToothNotation,
    isRangeModeActive: Boolean,
    rangeFirstFdi: Int?,
    onToothClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isFirstInRange = isRangeModeActive && rangeFirstFdi == fdi
    val displayNum = ToothNumbering.display(fdi, notation)

    val healthyStateStr = stringResource(R.string.tooth_state_healthy)
    val selectedStr = if (isSelected) stringResource(R.string.tooth_selected) else stringResource(R.string.tooth_not_selected)
    val a11yText = stringResource(R.string.tooth_a11y, displayNum, healthyStateStr, selectedStr)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .size(width = 48.dp, height = 76.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFirstInRange) AoTheme.colors.tealTint else Color.Transparent)
            .clickable {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                onToothClick()
            }
            .padding(2.dp)
            .semantics { contentDescription = a11yText }
    ) {
        // Tooth Canvas Shape Rendering
        Box(
            modifier = Modifier
                .size(44.dp)
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            ToothCanvasGraphic(
                fdi = fdi,
                visual = visual,
                isSelected = isSelected
            )

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(AoTheme.colors.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = AoTheme.colors.onPrimary,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }

        // Tooth Number Label
        Text(
            text = displayNum,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) AoTheme.colors.primary else AoTheme.colors.ink
        )
    }
}

@Composable
private fun ToothCanvasGraphic(
    fdi: Int,
    visual: ToothVisual,
    isSelected: Boolean
) {
    val primaryColor = AoTheme.colors.primary
    val dangerColor = AoTheme.colors.danger
    val inkColor = AoTheme.colors.ink
    val mutedColor = AoTheme.colors.muted
    val successColor = AoTheme.colors.success
    val warningColor = AoTheme.colors.warning

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val isAbsent = visual.state == ToothState.MISSING || visual.state == ToothState.EXTRACTED

        // Draw Base Crown Silhouette Path
        val toothPath = buildToothOutlinePath(fdi, w, h)

        if (isAbsent) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
            drawPath(
                path = toothPath,
                color = mutedColor,
                style = Stroke(width = 2f, pathEffect = dashEffect)
            )
            if (visual.state == ToothState.EXTRACTED) {
                // Cross X
                drawLine(mutedColor, Offset(0f, 0f), Offset(w, h), strokeWidth = 2f)
                drawLine(mutedColor, Offset(w, 0f), Offset(0f, h), strokeWidth = 2f)
            }
            return@Canvas
        }

        // State Fill & Stroke
        when (visual.state) {
            ToothState.HEALTHY -> {
                drawPath(path = toothPath, color = inkColor, style = Stroke(width = 2f))
            }
            ToothState.CARIES -> {
                drawPath(path = toothPath, color = dangerColor, style = Stroke(width = 2f))
                // Hatched diagonal lines
                var x = 0f
                while (x < w + h) {
                    drawLine(dangerColor, Offset(x, 0f), Offset(x - h, h), strokeWidth = 1.5f)
                    x += 6f
                }
            }
            ToothState.FILLED -> {
                drawPath(path = toothPath, color = primaryColor)
            }
            ToothState.ROOT_CANAL -> {
                drawPath(path = toothPath, color = inkColor, style = Stroke(width = 2f))
                drawLine(dangerColor, Offset(w / 2f, h * 0.2f), Offset(w / 2f, h * 0.8f), strokeWidth = 3f)
                drawCircle(dangerColor, radius = 3f, center = Offset(w / 2f, h * 0.5f))
            }
            ToothState.CROWN -> {
                drawPath(path = toothPath, color = primaryColor, style = Stroke(width = 3f))
                val innerPath = buildToothOutlinePath(fdi, w * 0.8f, h * 0.8f)
                drawPath(path = innerPath, color = primaryColor, style = Stroke(width = 1.5f))
            }
            ToothState.IMPLANT -> {
                drawPath(path = toothPath, color = inkColor, style = Stroke(width = 2f))
                // Screw lines
                var y = h * 0.4f
                while (y <= h * 0.8f) {
                    drawLine(primaryColor, Offset(w * 0.3f, y), Offset(w * 0.7f, y), strokeWidth = 2f)
                    y += 4f
                }
            }
            ToothState.BRIDGE_UNIT -> {
                drawPath(path = toothPath, color = primaryColor, style = Stroke(width = 2f))
                drawLine(primaryColor, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 4f)
            }
            ToothState.IMPACTED -> {
                drawPath(path = toothPath, color = warningColor, style = Stroke(width = 2f))
                // Arrow
                drawLine(warningColor, Offset(w / 2f, h * 0.2f), Offset(w / 2f, h * 0.8f), strokeWidth = 2f)
                drawLine(warningColor, Offset(w / 2f, h * 0.8f), Offset(w * 0.3f, h * 0.6f), strokeWidth = 2f)
                drawLine(warningColor, Offset(w / 2f, h * 0.8f), Offset(w * 0.7f, h * 0.6f), strokeWidth = 2f)
            }
            ToothState.FRACTURED -> {
                drawPath(path = toothPath, color = dangerColor, style = Stroke(width = 2f))
                val zigzag = Path().apply {
                    moveTo(w * 0.2f, h * 0.3f)
                    lineTo(w * 0.5f, h * 0.5f)
                    lineTo(w * 0.3f, h * 0.7f)
                    lineTo(w * 0.8f, h * 0.9f)
                }
                drawPath(path = zigzag, color = dangerColor, style = Stroke(width = 2f))
            }
            else -> {
                drawPath(path = toothPath, color = inkColor, style = Stroke(width = 2f))
            }
        }

        // 5-Zone Surface Diagram Drawing
        draw5ZoneSurfaces(visual.surfaces, w, h, primaryColor, dangerColor)

        // Treatment Badge Overlay
        if (visual.treatment != null) {
            val badgeColor = when (visual.treatment) {
                TreatmentState.PLANNED -> warningColor
                TreatmentState.IN_PROGRESS -> primaryColor
                TreatmentState.COMPLETED -> successColor
            }
            val strokeStyle = if (visual.treatment == TreatmentState.PLANNED) {
                Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 2f), 0f))
            } else Stroke(width = 2f)

            drawCircle(color = badgeColor, radius = w / 2f + 2f, center = Offset(w / 2f, h / 2f), style = strokeStyle)
        }

        // Selection Border
        if (isSelected) {
            drawPath(path = toothPath, color = primaryColor, style = Stroke(width = 4f))
        }

        // Note Indicator Dot
        if (visual.hasNote) {
            drawCircle(color = warningColor, radius = 3f, center = Offset(w - 4f, 4f))
        }
    }
}

private fun DrawScope.draw5ZoneSurfaces(
    surfaces: Map<Surface, SurfaceState>,
    w: Float,
    h: Float,
    primaryColor: Color,
    dangerColor: Color
) {
    val centerRect = Rect(w * 0.35f, h * 0.35f, w * 0.65f, h * 0.65f)

    // Occlusal / Incisal Center Box
    val occState = surfaces[Surface.OCCLUSAL_INCISAL] ?: SurfaceState.NONE
    if (occState != SurfaceState.NONE) {
        val color = if (occState == SurfaceState.CARIES) dangerColor else primaryColor
        drawRect(color, Offset(centerRect.left, centerRect.top), Size(centerRect.width, centerRect.height))
    }
}

private fun buildToothOutlinePath(fdi: Int, w: Float, h: Float): Path {
    val toothIndex = fdi % 10
    val path = Path()

    when (toothIndex) {
        1, 2 -> { // Incisor
            path.addRoundRect(
                RoundRect(
                    Rect(2f, 2f, w - 2f, h - 2f),
                    CornerRadius(6f, 6f), CornerRadius(6f, 6f), CornerRadius(6f, 6f), CornerRadius(6f, 6f)
                )
            )
        }
        3 -> { // Canine
            path.moveTo(w / 2f, 2f)
            path.lineTo(w - 2f, h * 0.4f)
            path.lineTo(w - 2f, h - 2f)
            path.lineTo(2f, h - 2f)
            path.lineTo(2f, h * 0.4f)
            path.close()
        }
        4, 5 -> { // Premolar
            path.addRoundRect(
                RoundRect(
                    Rect(2f, 2f, w - 2f, h - 2f),
                    CornerRadius(10f, 10f), CornerRadius(10f, 10f), CornerRadius(10f, 10f), CornerRadius(10f, 10f)
                )
            )
        }
        else -> { // Molar (6, 7, 8)
            path.addRoundRect(
                RoundRect(
                    Rect(2f, 2f, w - 2f, h - 2f),
                    CornerRadius(14f, 14f), CornerRadius(14f, 14f), CornerRadius(14f, 14f), CornerRadius(14f, 14f)
                )
            )
        }
    }
    return path
}

@Composable
private fun ArchView(
    visuals: Map<Int, ToothVisual>,
    selectionState: ToothSelectionState,
    onSelectionChange: (ToothSelectionState) -> Unit,
    notation: ToothNotation,
    dentitionMode: ToothDentition,
    absentFdis: Set<Int>
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val primaryColor = AoTheme.colors.primary
    val inkColor = AoTheme.colors.ink
    val mutedColor = AoTheme.colors.muted

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(AoTheme.colors.surface)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 3f)
                    offset += pan
                }
            }
            .graphicsLayer(
                scaleX = scale,
                scaleY = scale,
                translationX = offset.x,
                translationY = offset.y
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Upper Arch U-Curve
            val upperRadiusX = w * 0.38f
            val upperRadiusY = h * 0.35f
            val upperCenter = Offset(w / 2f, h * 0.42f)

            val upperTeeth = ToothNumbering.PERMANENT_UPPER_ARCH_ORDER
            upperTeeth.forEachIndexed { idx, fdi ->
                val angle = Math.PI - (idx.toDouble() / (upperTeeth.size - 1)) * Math.PI
                val tx = upperCenter.x + (upperRadiusX * cos(angle)).toFloat()
                val ty = upperCenter.y - (upperRadiusY * sin(angle)).toFloat()

                val isSelected = fdi in selectionState.selected
                val isAbsent = fdi in absentFdis
                val color = when {
                    isSelected -> primaryColor
                    isAbsent -> mutedColor
                    else -> inkColor
                }

                drawCircle(color, radius = 12f, center = Offset(tx, ty))
            }

            // Lower Arch U-Curve
            val lowerRadiusX = w * 0.36f
            val lowerRadiusY = h * 0.32f
            val lowerCenter = Offset(w / 2f, h * 0.58f)

            val lowerTeeth = ToothNumbering.PERMANENT_LOWER_ARCH_ORDER
            lowerTeeth.forEachIndexed { idx, fdi ->
                val angle = (idx.toDouble() / (lowerTeeth.size - 1)) * Math.PI
                val tx = lowerCenter.x + (lowerRadiusX * cos(angle)).toFloat()
                val ty = lowerCenter.y + (lowerRadiusY * sin(angle)).toFloat()

                val isSelected = fdi in selectionState.selected
                val isAbsent = fdi in absentFdis
                val color = when {
                    isSelected -> primaryColor
                    isAbsent -> mutedColor
                    else -> inkColor
                }

                drawCircle(color, radius = 12f, center = Offset(tx, ty))
            }
        }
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
                fontSize = 14.sp,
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
                LegendItem(label = stringResource(R.string.tooth_state_missing), color = AoTheme.colors.muted)
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, fontSize = 11.sp, color = AoTheme.colors.ink)
    }
}
