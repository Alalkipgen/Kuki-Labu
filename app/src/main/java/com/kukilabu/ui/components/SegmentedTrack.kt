package com.kukilabu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface

/**
 * Segmented pill track that adapts to every UI style and never cuts a
 * label short: segments share the width equally when they fit, grow to
 * their natural width when they don't, and the whole track scrolls
 * sideways as a last resort (four segments on a small phone at a large
 * font scale).
 *
 * [large] is the size of the Library's book tabs: 40 dp segments (a
 * 44 dp track) with 14 sp SemiBold labels that grow with the font size
 * only up to [ChipMaxFontScale], and at least 6 dp each side of a label
 * before the track scrolls; [compact] (the 1–9 | A–Z toggle) is 34 dp
 * with its label capped the same way (see docs/DECISIONS.md). [small]
 * is the quieter size of
 * the book tabs inside the Go to hymn number sheet.
 * [fillWidth] = false sizes the track to its segments instead of the
 * full width (the 1–9 | A–Z toggle).
 */
@Composable
fun <T> StyledSegmentedTrack(
    options: List<T>,
    selected: T,
    labelOf: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    large: Boolean = false,
    fillWidth: Boolean = true,
    small: Boolean = false,
    contentDescriptionOf: (@Composable (T) -> String)? = null,
) {
    // SAMPLE: the book tabs (Library = large, keypad = small) as pills,
    // as one joined-bar size, with another height or growing text.
    val bookTabs = large || small
    if (bookTabs && DesignSample.selector == DesignSample.Selector.PILLS_EVERYWHERE) {
        val pillLabels = options.map { labelOf(it) }
        FitChipRow(
            options = options,
            selected = selected,
            labelOf = { pillLabels[options.indexOf(it)] },
            onSelect = onSelect,
            modifier = modifier,
            rowInset = 0.dp,
        )
        return
    }
    val oneBar = DesignSample.selector == DesignSample.Selector.BAR_EVERYWHERE ||
        DesignSample.selector == DesignSample.Selector.BY_ROLE
    val isLarge = large || (small && oneBar)
    val isSmall = small && !isLarge
    val grow = bookTabs && DesignSample.growText
    val capKeypad = DesignSample.largeText == DesignSample.LargeText.CAPPED
    val segmentHeight = DesignSample.chipHeightDp?.dp
    val style = LocalAppStyle.current
    val trackShape: Shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(8.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(10.dp)
        else -> RoundedCornerShape(50)
    }
    val itemShape: Shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(2.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> RoundedCornerShape(50)
    }
    val verticalPad = when {
        isLarge -> 7.dp
        isSmall -> 6.dp
        compact -> 3.5.dp
        else -> 5.dp
    }
    val labelSize = when {
        isLarge -> if (grow) 14.sp else cappedFontSize(14.sp)
        isSmall -> if (capKeypad) cappedFontSize(14.sp) else 14.sp
        compact -> cappedFontSize(12.5.sp)
        else -> 12.5.sp
    }
    // The book tabs and the 1–9 | A–Z toggle have a fixed height: their
    // labels are capped, so a tight line height always fits.
    val fixedHeight: Dp? = when {
        isLarge && !grow -> segmentHeight ?: 40.dp
        isSmall && segmentHeight != null && !grow -> segmentHeight
        compact -> 34.dp
        else -> null
    }
    val minHeight: Dp = when {
        !grow -> 0.dp
        segmentHeight != null -> segmentHeight
        isLarge -> 40.dp
        else -> 0.dp
    }
    val boldLabels = isLarge || isSmall
    val scroll = rememberScrollState()
    // Left edge of each segment in px, written by the layout, read to keep
    // the selected segment in view when the track scrolls.
    val offsets = remember(options.size) { IntArray(options.size) }
    val selectedIndex = options.indexOf(selected)
    val haptics = rememberAppHaptics()

    val fullLabels = options.map { labelOf(it) }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier = if (fillWidth) modifier.fillMaxWidth() else modifier) {
        val viewport = constraints.maxWidth
        // SAMPLE: under GROW_SHORT, short names when the full ones do not fit.
        val drawn = if (!bookTabs || viewport == Constraints.Infinity) fullLabels else {
            val measureStyle = LocalTextStyle.current.merge(TextStyle(fontSize = labelSize, fontWeight = FontWeight.Bold))
            val available = with(density) { viewport - 4.dp.roundToPx() - 2.dp.roundToPx() * (options.size - 1) }
            val minPad = with(density) { 12.dp.roundToPx() }
            DesignSample.labelsToDraw(fullLabels, selectedIndex) { labels ->
                labels.sumOf { measurer.measure(it, measureStyle).size.width } + minPad * labels.size <= available
            }
        }
        // The scroll container clips, so it bleeds past the track by
        // TrackBleed on every side to leave room for brutal/clay shadows.
        Box(
            Modifier
                .bleed(TrackBleed)
                .horizontalScroll(scroll)
                .padding(TrackBleed),
        ) {
            if (style.brutalShadow != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 3.dp, y = 3.dp)
                        .clip(trackShape)
                        .background(style.brutalShadow),
                )
            }
            Layout(
                modifier = Modifier
                    .applyGlassOrStyleSurface(
                        style = style,
                        shape = trackShape,
                        fillColor = style.pillInactiveBg,
                        borderWidth = style.cardBorderWidth,
                        borderColor = style.pillInactiveBorder,
                        cornerRadiusForClay = 24.dp,
                    )
                    .padding(2.dp),
                content = {
                    options.forEachIndexed { optionIndex, option ->
                        val isSelected = option == selected
                        val description = contentDescriptionOf?.invoke(option)
                            ?: fullLabels[optionIndex].takeIf { it != drawn[optionIndex] }
                        Box(
                            modifier = Modifier
                                .clip(itemShape)
                                .background(if (isSelected) style.pillActiveBg else Color.Transparent)
                                .selectable(
                                    selected = isSelected,
                                    role = Role.Tab,
                                    onClick = {
                                        if (!isSelected) haptics.segment()
                                        onSelect(option)
                                    },
                                )
                                .then(
                                    if (description != null) Modifier.semantics { contentDescription = description }
                                    else Modifier,
                                )
                                .then(
                                    if (fixedHeight != null) Modifier.height(fixedHeight)
                                    else Modifier.heightIn(min = minHeight).padding(vertical = verticalPad),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = drawn[optionIndex],
                                    fontSize = labelSize,
                                    lineHeight = if (fixedHeight != null) labelSize * 1.2f else TextUnit.Unspecified,
                                    fontWeight = when {
                                        isLarge -> FontWeight.SemiBold
                                        isSelected || boldLabels -> FontWeight.Bold
                                        else -> FontWeight.Medium
                                    },
                                    color = if (isSelected) style.pillActiveText else style.pillInactiveText,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.Center,
                                )
                                if (isSelected && style.accentDot != null) {
                                    Spacer(Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(style.accentDot),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { measurables, _ ->
                val n = measurables.size
                if (n == 0) return@Layout layout(0, 0) {}
                val gap = 2.dp.roundToPx()
                val chrome = 4.dp.roundToPx()
                val available = if (viewport == Constraints.Infinity) Int.MAX_VALUE
                else (viewport - chrome - gap * (n - 1)).coerceAtLeast(0)
                // Side padding is added here, not by the segment, so it can
                // shrink from 10 dp to 4 dp before the track has to scroll.
                // The book tabs ([isLarge]) keep at least 6 dp a side.
                val content = IntArray(n) { measurables[it].maxIntrinsicWidth(Constraints.Infinity) }
                val roomy = (if (isLarge) 24.dp else 20.dp).roundToPx()
                val tight = (if (isLarge || isSmall) 12.dp else 8.dp).roundToPx()
                val pad = if (content.sum() + roomy * n <= available) roomy else tight
                val natural = IntArray(n) { content[it] + pad }
                val widest = natural.max()
                val sum = natural.sum()
                val widths = IntArray(n)
                when {
                    !fillWidth || available == Int.MAX_VALUE -> {
                        // Wrap: equal segments as wide as the widest label.
                        for (i in 0 until n) widths[i] = widest
                    }
                    widest * n <= available -> {
                        val base = available / n
                        val extra = available - base * n
                        for (i in 0 until n) widths[i] = base + if (i < extra) 1 else 0
                    }
                    sum <= available -> {
                        val share = (available - sum) / n
                        for (i in 0 until n) widths[i] = natural[i] + share
                    }
                    else -> for (i in 0 until n) widths[i] = natural[i]
                }
                val height = (0 until n).maxOf { measurables[it].maxIntrinsicHeight(widths[it]) }
                val placeables = measurables.mapIndexed { i, m -> m.measure(Constraints.fixed(widths[i], height)) }
                val total = widths.sum() + gap * (n - 1)
                layout(total, height) {
                    var x = 0
                    placeables.forEachIndexed { i, p ->
                        if (i < offsets.size) offsets[i] = x
                        p.placeRelative(x, 0)
                        x += p.width + gap
                    }
                }
            }
        }
    }

    // Keep the selected segment visible when the track has to scroll.
    LaunchedEffect(selectedIndex, scroll.maxValue) {
        if (scroll.maxValue > 0 && selectedIndex in offsets.indices) {
            scroll.animateScrollTo((offsets[selectedIndex] - 24).coerceIn(0, scroll.maxValue))
        }
    }
}

private val TrackBleed = 8.dp

/** Measures [all] wider/taller on each side than it reports, drawing into that margin. */
private fun Modifier.bleed(all: Dp): Modifier = layout { measurable, constraints ->
    val e = all.roundToPx()
    val placeable = measurable.measure(constraints.offset(2 * e, 2 * e))
    layout((placeable.width - 2 * e).coerceAtLeast(0), (placeable.height - 2 * e).coerceAtLeast(0)) {
        placeable.place(-e, -e)
    }
}
