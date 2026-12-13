package com.kukilabu.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import kotlin.math.roundToInt

/**
 * Segmented pill track that adapts to every UI style and never cuts a
 * label short: segments share the width equally when they fit, grow to
 * their natural width when they don't, and the whole track scrolls
 * sideways as a last resort (four segments on a small phone at a large
 * font scale).
 *
 * [subLabelOf] adds a small second line (the Library's hymn counts);
 * [showSubLabels] = false folds that line away (animated) for the
 * compact tabs of a scrolled list (D-41).
 * [large] is the roomy size used for the Library's book tabs.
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
    subLabelOf: ((T) -> String?)? = null,
    showSubLabels: Boolean = true,
    contentDescriptionOf: (@Composable (T) -> String)? = null,
) {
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
        large -> 7.dp
        compact -> 3.5.dp
        else -> 5.dp
    }
    val labelSize = if (large) 15.5.sp else 12.5.sp
    val subLabelShown = animateFloatAsState(
        targetValue = if (showSubLabels) 1f else 0f,
        animationSpec = tween(180),
        label = "subLabels",
    )
    val scroll = rememberScrollState()
    // Left edge of each segment in px, written by the layout, read to keep
    // the selected segment in view when the track scrolls.
    val offsets = remember(options.size) { IntArray(options.size) }
    val selectedIndex = options.indexOf(selected)

    BoxWithConstraints(modifier = if (fillWidth) modifier.fillMaxWidth() else modifier) {
        val viewport = constraints.maxWidth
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
                    options.forEach { option ->
                        val isSelected = option == selected
                        val description = contentDescriptionOf?.invoke(option)
                        Box(
                            modifier = Modifier
                                .clip(itemShape)
                                .background(if (isSelected) style.pillActiveBg else Color.Transparent)
                                .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(option) })
                                .then(
                                    if (description != null) Modifier.semantics { contentDescription = description }
                                    else Modifier,
                                )
                                .padding(vertical = verticalPad),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = labelOf(option),
                                        fontSize = labelSize,
                                        fontWeight = if (isSelected || large) FontWeight.Bold else FontWeight.Medium,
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
                                val sub = subLabelOf?.invoke(option)
                                if (sub != null && (showSubLabels || subLabelShown.value > 0f)) {
                                    Text(
                                        modifier = Modifier.foldAway { subLabelShown.value },
                                        text = sub,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = (if (isSelected) style.pillActiveText else style.pillInactiveText)
                                            .copy(alpha = if (isSelected) 0.88f else 0.7f),
                                        maxLines = 1,
                                        softWrap = false,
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
                val content = IntArray(n) { measurables[it].maxIntrinsicWidth(Constraints.Infinity) }
                val roomy = 20.dp.roundToPx()
                val tight = 8.dp.roundToPx()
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

/** Shrinks to [fraction] of its height (fading with it), clipping the rest. */
private fun Modifier.foldAway(fraction: () -> Float): Modifier =
    clipToBounds()
        .layout { measurable, constraints ->
            val p = measurable.measure(constraints)
            layout(p.width, (p.height * fraction()).roundToInt()) { p.place(0, 0) }
        }
        .graphicsLayer { alpha = fraction() }

/** Measures [all] wider/taller on each side than it reports, drawing into that margin. */
private fun Modifier.bleed(all: Dp): Modifier = layout { measurable, constraints ->
    val e = all.roundToPx()
    val placeable = measurable.measure(constraints.offset(2 * e, 2 * e))
    layout((placeable.width - 2 * e).coerceAtLeast(0), (placeable.height - 2 * e).coerceAtLeast(0)) {
        placeable.place(-e, -e)
    }
}
