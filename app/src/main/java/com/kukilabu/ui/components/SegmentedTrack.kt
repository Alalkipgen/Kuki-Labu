package com.kukilabu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.domain.BarLabels
import com.kukilabu.domain.BookBarStyle
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.StyleMetrics
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.shapes

/**
 * Segmented pill track that adapts to every UI style and never cuts a
 * label short: segments share the width equally when they fit, grow to
 * their natural width when they don't, and the whole track scrolls
 * sideways as a last resort (four segments on a small phone at a large
 * font scale).
 *
 * [large] is the book bar's size, one size everywhere a book is chosen or
 * filtered (the Library's tabs, the Go to hymn number sheet, Search and
 * Saved): segments at least 48 dp tall (a 52 dp track) with 14 sp
 * SemiBold labels that grow with the phone's font size, the segments
 * growing taller with them, and at least 6 dp each side of a label.
 * When the full names do not fit, [shortLabelOf] gives shorter ones:
 * the selected segment keeps its full name and the rest go short, else
 * all go short, and only then does the track scroll; a screen reader
 * still hears the full name. [compact] (the 1–9 | A–Z toggle) is 34 dp
 * with its label capped at [ChipMaxFontScale] (see docs/DECISIONS.md).
 * [fillWidth] = false sizes the track to its segments instead of the
 * full width (the 1–9 | A–Z toggle).
 *
 * [bookBar] marks the book bar itself (it implies [large]): segments
 * 48 dp or 40 dp tall, as the Customizer's book bar height says. Every
 * big track — the book bar and the [large] ones (Customize's tabs, the
 * Aa sheet) — follows the Customizer's Bar / Pills choice: one track, or
 * a pill per segment, one look app-wide.
 *
 * [sheet] is a choice inside a sheet (the Aa sheet's Line spacing and
 * Start delay, Settings' App text size, Line spacing and Start delay,
 * the chord sheet's Major / Minor): the sheets' own controls (D-162) —
 * 40 dp segments (the touch stays 48 dp), 14.5 sp labels with
 * even-width digits, SemiBold when chosen; as Pills 6 dp apart, each
 * in the theme's text colour at 6 % (9 % on dark) and the chosen one
 * in the accent with a soft glow, as Bar one such track; Neo-Brutal
 * keeps its white, its ink rim and its hard shadow, the chosen one
 * in its yellow. It follows Bar /
 * Pills like [large].
 *
 * [position] (a pager's page plus its offset fraction) slides the
 * selected fill with the finger between segments; it is read while
 * drawing, so a swipe redraws the track without recomposing it.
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
    contentDescriptionOf: (@Composable (T) -> String)? = null,
    shortLabelOf: (@Composable (T) -> String)? = null,
    bookBar: Boolean = false,
    position: (() -> Float)? = null,
    sheet: Boolean = false,
) {
    val style = LocalAppStyle.current
    val variants = LocalUiVariants.current
    val tall = large || bookBar || sheet
    // Pills: no track behind the segments, each one its own pill with a gap.
    val pills = tall && variants.bookBarStyle == BookBarStyle.PILLS
    // A fill that slides under the labels; pills keep their own fill.
    val sliding = position != null && !pills
    val trackShape = style.shapes.track()
    val itemShape = style.shapes.segment()
    // A sheet's chosen option: Neo-Brutal's yellow rather than its ink (D-162).
    val activeFill = if (sheet) style.sheetChosenFill else style.pillActiveBg
    val activeText = if (sheet) style.sheetChosenText else style.pillActiveText
    val verticalPad = when {
        tall -> 7.dp
        compact -> 3.5.dp
        else -> 5.dp
    }
    val labelFontSize = when {
        sheet -> 14.5.sp
        tall -> 14.sp
        compact -> cappedFontSize(12.5.sp)
        else -> 12.5.sp
    }
    // The 1–9 | A–Z toggle has a fixed height: its label is capped, so a
    // tight line height always fits. The book bar is at least 48 dp and
    // grows with its labels.
    val fixedHeight: Dp? = if (compact) 34.dp else null
    val minHeight: Dp = when {
        // A Bar's segments sit inside its 2 dp frame: 40 dp in all.
        sheet -> if (pills) SheetControlHeight else SheetControlHeight - 4.dp
        bookBar -> variants.bookBarHeight.heightDp.dp
        tall -> 48.dp
        else -> 0.dp
    }
    // The track's own frame (2 dp padding a side) and the space between
    // segments; pills have no frame and stand further apart.
    val trackChrome: Dp = if (pills) 0.dp else 4.dp
    val segmentGap: Dp = when {
        sheet && pills -> SheetPillGap
        pills -> StyleMetrics.bookPillGap
        else -> 2.dp
    }
    val scroll = rememberScrollState()
    // Left edge of each segment in px, written by the layout, read to keep
    // the selected segment in view when the track scrolls.
    val offsets = remember(options.size) { IntArray(options.size) }
    val widthsPx = remember(options.size) { IntArray(options.size) }
    val selectedIndex = options.indexOf(selected)
    val haptics = rememberAppHaptics()

    val fullLabels = options.map { labelOf(it) }
    val shortLabels = shortLabelOf?.let { short -> options.map { short(it) } }
    val measurer = rememberTextMeasurer()
    val labelStyle = LocalTextStyle.current.merge(
        TextStyle(fontSize = labelFontSize, fontWeight = if (sheet) FontWeight.SemiBold else FontWeight.Medium),
    )
    val density = LocalDensity.current

    BoxWithConstraints(modifier = if (fillWidth) modifier.fillMaxWidth() else modifier) {
        val viewport = constraints.maxWidth
        // Short names only when the full ones do not fit at the tightest
        // padding the layout below allows.
        val drawn = if (shortLabels == null || viewport == Constraints.Infinity) fullLabels else {
            val n = options.size
            val available = with(density) { viewport - trackChrome.roundToPx() - segmentGap.roundToPx() * (n - 1) }
            val tight = with(density) { 12.dp.roundToPx() }
            BarLabels.choose(fullLabels, shortLabels, selectedIndex) { labels ->
                labels.indices.sumOf { i ->
                    measurer.measure(labels[i], labelStyle, maxLines = 1, softWrap = false).size.width + tight
                } <= available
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
            if (style.brutalShadow != null && !pills) {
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
                    .selectableGroup()
                    .then(
                        when {
                            pills -> Modifier
                            sheet -> Modifier.sheetControlSurface(style, trackShape, chosen = false).padding(trackChrome / 2)
                            else -> Modifier.trackSurface(style, trackShape).padding(trackChrome / 2)
                        },
                    )
                    .then(
                        if (sliding) Modifier.slidingFill(position, offsets, widthsPx, itemShape, activeFill)
                        else Modifier,
                    ),
                content = {
                    options.forEachIndexed { optionIndex, option ->
                        val isSelected = option == selected
                        val description = contentDescriptionOf?.invoke(option)
                        val full = fullLabels[optionIndex]
                        val label = drawn[optionIndex]
                        val dotColor = if (isSelected) style.accentDot else null
                        // The label's size, read only while drawing the accent dot.
                        val labelBox = remember { mutableStateOf(IntSize.Zero) }
                        Box(
                            modifier = Modifier
                                .then(
                                    when {
                                        sheet && pills -> Modifier.sheetControlSurface(style, trackShape, isSelected)
                                        pills -> Modifier.bookPill(style, trackShape)
                                        else -> Modifier
                                    },
                                )
                                .clip(if (pills) trackShape else itemShape)
                                .background(
                                    if (isSelected && !sliding && !(sheet && pills)) activeFill else Color.Transparent,
                                )
                                .then(if (dotColor != null) Modifier.segmentDot(dotColor, labelBox) else Modifier)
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
                                // A short name still reads as the full one.
                                modifier = if (label == full) Modifier
                                else Modifier.clearAndSetSemantics { text = AnnotatedString(full) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = label,
                                    fontSize = labelFontSize,
                                    lineHeight = if (fixedHeight != null || tall) labelFontSize * 1.2f else TextUnit.Unspecified,
                                    // Medium whether selected or not (Material's segmented
                                    // buttons): the pill shows the choice, nothing shifts.
                                    // A sheet's choice is SemiBold when chosen, its digits
                                    // even-width (D-162).
                                    fontWeight = if (sheet && isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = when {
                                        isSelected -> activeText
                                        sheet -> MaterialTheme.colorScheme.onSurface
                                        else -> style.pillInactiveText
                                    },
                                    style = if (sheet) LocalTextStyle.current.copy(fontFeatureSettings = "tnum") else LocalTextStyle.current,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.Center,
                                    modifier = if (dotColor == null) Modifier else Modifier.onSizeChanged { labelBox.value = it },
                                )
                            }
                        }
                    }
                },
            ) { measurables, _ ->
                val n = measurables.size
                if (n == 0) return@Layout layout(0, 0) {}
                val gap = segmentGap.roundToPx()
                val chrome = trackChrome.roundToPx()
                val available = if (viewport == Constraints.Infinity) Int.MAX_VALUE
                else (viewport - chrome - gap * (n - 1)).coerceAtLeast(0)
                // Side padding is added here, not by the segment, so it can
                // shrink from 10 dp to 4 dp before the track has to scroll.
                // The book tabs ([large]) keep at least 6 dp a side.
                val content = IntArray(n) { measurables[it].maxIntrinsicWidth(Constraints.Infinity) }
                val roomy = (if (tall) 24.dp else 20.dp).roundToPx()
                val tight = (if (tall) 12.dp else 8.dp).roundToPx()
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
                        if (i < offsets.size) {
                            offsets[i] = x
                            widthsPx[i] = p.width
                        }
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

/** The gap between a sheet's choice pills. */
private val SheetPillGap = 6.dp

/**
 * The selected fill at a fractional [position]: between two segments it
 * takes the left edge and width part way from one to the next. [offsets]
 * and [widths] are the segments' as laid out (start-relative).
 */
private fun Modifier.slidingFill(
    position: () -> Float,
    offsets: IntArray,
    widths: IntArray,
    shape: Shape,
    color: Color,
): Modifier = drawBehind {
    if (offsets.isEmpty() || widths.all { it == 0 }) return@drawBehind
    val p = position().coerceIn(0f, offsets.lastIndex.toFloat())
    val i = p.toInt().coerceAtMost(offsets.lastIndex)
    val next = (i + 1).coerceAtMost(offsets.lastIndex)
    val f = p - i
    val start = offsets[i] + (offsets[next] - offsets[i]) * f
    val width = widths[i] + (widths[next] - widths[i]) * f
    val left = if (layoutDirection == LayoutDirection.Rtl) size.width - start - width else start
    translate(left, 0f) {
        drawOutline(shape.createOutline(Size(width, size.height), layoutDirection, this), color)
    }
}

/** The track's surface behind its segments, in the theme's pill colours. */
@Composable
private fun Modifier.trackSurface(style: AppStyleSpec, shape: Shape): Modifier = applyGlassOrStyleSurface(
    style = style,
    shape = shape,
    fillColor = style.pillInactiveBg,
    borderWidth = style.cardBorderWidth,
    borderColor = style.pillInactiveBorder,
    cornerRadiusForClay = 24.dp,
)

/**
 * One book as a pill of its own: the track's surface and shape around a
 * single segment, with the theme's hard shadow under each pill.
 */
@Composable
private fun Modifier.bookPill(style: AppStyleSpec, shape: Shape): Modifier {
    val shadow = style.brutalShadow
    return then(
        if (shadow == null) Modifier
        else Modifier.drawBehind {
            translate(3.dp.toPx(), 3.dp.toPx()) {
                drawOutline(shape.createOutline(size, layoutDirection, this), shadow)
            }
        },
    ).trackSurface(style, shape)
}

/** Measures [all] wider/taller on each side than it reports, drawing into that margin. */
private fun Modifier.bleed(all: Dp): Modifier = layout { measurable, constraints ->
    val e = all.roundToPx()
    val placeable = measurable.measure(constraints.offset(2 * e, 2 * e))
    layout((placeable.width - 2 * e).coerceAtLeast(0), (placeable.height - 2 * e).coerceAtLeast(0)) {
        placeable.place(-e, -e)
    }
}

/**
 * A selected segment's accent dot, drawn over the segment so it takes no
 * room: at the label's top end when the end padding has room for it,
 * else centred below the label. [label] is the centred label's size.
 */
private fun Modifier.segmentDot(color: Color, label: State<IntSize>): Modifier = drawWithContent {
    drawContent()
    val (w, h) = label.value
    val d = StyleMetrics.segmentDot.toPx()
    val gap = StyleMetrics.segmentDotGap.toPx()
    val left = (size.width - w) / 2f
    val top = (size.height - h) / 2f
    val endRoom = size.width - (left + w)
    val centre = if (endRoom >= gap + d) {
        Offset(left + w + gap + d / 2f, top + d / 2f)
    } else {
        Offset(size.width / 2f, (top + h + gap + d / 2f).coerceAtMost(size.height - d / 2f))
    }
    drawCircle(color, radius = d / 2f, center = centre)
}
