package com.kukilabu.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.domain.FastScrollMarks
import com.kukilabu.domain.RailMark
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

const val FAST_SCROLL_TEST_TAG = "fast_scroll"

/** How long the rail stays after the list stops moving. */
private const val HIDE_DELAY_MS = 1_300L

private val StripWidth = 48.dp // touch width (≥ 48 dp)
private val TrackWidth = 26.dp
private val TrackEnd = 9.dp // track's gap to the strip's right edge
private val ThumbWidth = 12.dp
private val ThumbHeight = 44.dp
private val LabelGap = 15.dp // closer labels are dropped
private val BubbleEnd = StripWidth - 2.dp

/**
 * Fast-scroll rail for a long lazy list (D-41). It appears while the
 * list moves, fades [HIDE_DELAY_MS] after it stops, and dragging the
 * strip jumps the list (`scrollToItem`) so 1 → 517 is a single drag.
 *
 * The list may hold [firstRowIndex] header items before its rows;
 * [marks] and [bubbleTextOf] speak in row indices (0 until [rowCount]).
 * Short lists (under [FastScrollMarks.MIN_ROWS] rows) get no rail.
 *
 * Place it over the list, filling the list's area; it only takes
 * touches on its strip at the end edge, and only while shown. TalkBack
 * users scroll the list itself, so the rail is hidden from accessibility.
 */
@Composable
fun FastScrollRail(
    listState: LazyListState,
    firstRowIndex: Int,
    rowCount: Int,
    marks: List<RailMark>,
    bubbleTextOf: (row: Int) -> String,
    modifier: Modifier = Modifier,
) {
    if (rowCount < FastScrollMarks.MIN_ROWS) return
    var dragging by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    val scrolling = listState.isScrollInProgress
    LaunchedEffect(scrolling, dragging) {
        if (scrolling || dragging) {
            visible = true
        } else {
            delay(HIDE_DELAY_MS)
            visible = false
        }
    }

    val metrics = remember(listState) { RailMetrics(listState) }
    val bubbleRow by remember(listState, firstRowIndex, rowCount) {
        derivedStateOf {
            val info = listState.layoutInfo.visibleItemsInfo
            val first = info.firstOrNull { it.index == listState.firstVisibleItemIndex }
            // A first item mostly scrolled away no longer counts as "top".
            val top = if (first != null && listState.firstVisibleItemScrollOffset > first.size / 2) {
                listState.firstVisibleItemIndex + 1
            } else {
                listState.firstVisibleItemIndex
            }
            (top - firstRowIndex).coerceIn(0, rowCount - 1)
        }
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(250)),
    ) {
        RailContent(
            fraction = { metrics.fraction },
            markFraction = { row -> metrics.fractionOfItem(firstRowIndex + row) },
            marks = marks,
            bubbleText = bubbleTextOf(bubbleRow),
            onDrag = { f -> metrics.jumpTo(f) },
            onDragging = { dragging = it },
        )
    }
}

/** Maps the list's scroll position to a 0..1 rail fraction and back. */
private class RailMetrics(private val state: LazyListState) {

    /** Average height of the items on screen, in px. */
    private val averageItem by derivedStateOf {
        val items = state.layoutInfo.visibleItemsInfo
        if (items.isEmpty()) 1f else items.sumOf { it.size }.toFloat() / items.size
    }

    /**
     * Index the first visible item has when the list is at its end,
     * estimated from the items on screen. Whole items only, so labels
     * don't jitter while scrolling.
     */
    private val maxStart by derivedStateOf {
        val info = state.layoutInfo
        val page = info.viewportEndOffset - info.viewportStartOffset -
            info.beforeContentPadding - info.afterContentPadding
        (info.totalItemsCount - (page / averageItem).roundToInt()).coerceAtLeast(1)
    }

    val fraction: Float by derivedStateOf {
        when {
            !state.canScrollBackward -> 0f
            !state.canScrollForward -> 1f
            else -> {
                val first = state.layoutInfo.visibleItemsInfo
                    .firstOrNull { it.index == state.firstVisibleItemIndex }
                val partial = if (first == null) 0f
                else state.firstVisibleItemScrollOffset.toFloat() / first.size.coerceAtLeast(1)
                ((state.firstVisibleItemIndex + partial) / maxStart).coerceIn(0f, 1f)
            }
        }
    }

    fun fractionOfItem(index: Int): Float = (index.toFloat() / maxStart).coerceIn(0f, 1f)

    suspend fun jumpTo(f: Float) {
        val total = state.layoutInfo.totalItemsCount
        if (total == 0) return
        if (f >= 0.999f) {
            state.scrollToItem(total - 1) // the list clamps to its true end
        } else {
            val exact = f * maxStart
            val index = exact.toInt().coerceIn(0, total - 1)
            state.scrollToItem(index, ((exact - index) * averageItem).roundToInt())
        }
    }
}

/**
 * The rail's look, stateless so screenshot tests can draw it: the
 * track with its [marks], the thumb at [fraction] and the bubble.
 */
@Composable
internal fun RailContent(
    fraction: () -> Float,
    markFraction: (row: Int) -> Float,
    marks: List<RailMark>,
    bubbleText: String,
    onDrag: suspend (Float) -> Unit,
    onDragging: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thumbPx = with(density) { ThumbHeight.toPx() }
    val shapes = remember(style.surfaceKind) { railShapes(style.surfaceKind) }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val heightPx = constraints.maxHeight.toFloat()
        val travel = (heightPx - thumbPx).coerceAtLeast(1f)
        val thumbTop = { fraction() * travel }

        // Touch strip: the whole height of the rail, 48 dp wide.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .fillMaxHeight()
                .width(StripWidth)
                .testTag(FAST_SCROLL_TEST_TAG)
                .semantics { hideFromAccessibility() }
                .pointerInput(travel) {
                    fun fractionAt(y: Float) = ((y - thumbPx / 2) / travel).coerceIn(0f, 1f)
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        onDragging(true)
                        try {
                            scope.launch { onDrag(fractionAt(down.position.y)) }
                            drag(down.id) { change ->
                                change.consume()
                                scope.launch { onDrag(fractionAt(change.position.y)) }
                            }
                        } finally {
                            onDragging(false)
                        }
                    }
                },
        ) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = TrackEnd)
                    .width(TrackWidth)
                    .fillMaxHeight()
                    .trackSurface(style, shapes.track),
            )
            RailLabels(
                marks = marks,
                markFraction = markFraction,
                thumbPx = thumbPx,
                travel = travel,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = TrackEnd)
                    .width(TrackWidth)
                    .fillMaxHeight(),
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = TrackEnd + (TrackWidth - ThumbWidth) / 2)
                    .offset { IntOffset(0, thumbTop().roundToInt()) }
                    .size(ThumbWidth, ThumbHeight)
                    .then(
                        if (style.brutalShadow == null) Modifier.shadow(4.dp, shapes.thumb) else Modifier,
                    )
                    .background(style.pillActiveBg, shapes.thumb)
                    .then(
                        if (style.surfaceKind == SurfaceKind.BRUTAL) Modifier.border(2.dp, style.cardBorder, shapes.thumb)
                        else Modifier,
                    ),
            )
        }

        // Bubble: the number (or letter) at the top of the list, level with the thumb.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = BubbleEnd)
                .semantics { hideFromAccessibility() }
                .layout { measurable, c ->
                    val p = measurable.measure(c.copy(minHeight = 0))
                    layout(p.width, p.height) {
                        p.place(0, (thumbTop() + thumbPx / 2 - p.height / 2f).roundToInt())
                    }
                }
                .then(
                    if (style.brutalShadow == null) Modifier.shadow(12.dp, shapes.bubble) else Modifier,
                )
                .background(style.cardBg.compositeOver(style.canvasBg), shapes.bubble)
                .border(
                    if (style.surfaceKind == SurfaceKind.BRUTAL) 2.dp else style.cardBorderWidth,
                    style.cardBorder,
                    shapes.bubble,
                )
                .widthIn(min = 76.dp)
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = bubbleText,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** Places each label at its row's thumb-centre height, dropping ones that would overlap. */
@Composable
private fun RailLabels(
    marks: List<RailMark>,
    markFraction: (row: Int) -> Float,
    thumbPx: Float,
    travel: Float,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val density = LocalDensity.current
    // Sized in dp: the labels are a decoration on a fixed-width track.
    val labelSize = with(density) { 10.dp.toSp() }
    val gapPx = with(density) { LabelGap.toPx() }
    Layout(
        modifier = modifier,
        content = {
            marks.forEach { mark ->
                Text(
                    text = mark.text,
                    fontSize = labelSize,
                    lineHeight = labelSize,
                    fontWeight = FontWeight.Bold,
                    color = style.pillInactiveText.copy(alpha = 0.85f),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        },
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(Constraints()) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            var lastY = Float.NEGATIVE_INFINITY
            placeables.forEachIndexed { i, p ->
                val y = markFraction(marks[i].row) * travel + thumbPx / 2
                if (y - lastY >= gapPx) {
                    p.place((constraints.maxWidth - p.width) / 2, (y - p.height / 2f).roundToInt())
                    lastY = y
                }
            }
        }
    }
}

private class RailShapes(val track: Shape, val thumb: Shape, val bubble: Shape)

private fun railShapes(kind: SurfaceKind): RailShapes = when (kind) {
    SurfaceKind.SWISS_GRID -> RailShapes(RoundedCornerShape(3.dp), RoundedCornerShape(2.dp), RoundedCornerShape(4.dp))
    SurfaceKind.BRUTAL -> RailShapes(RoundedCornerShape(6.dp), RoundedCornerShape(3.dp), RoundedCornerShape(10.dp))
    SurfaceKind.CYBER_CUT -> RailShapes(CutCornerShape(6.dp), CutCornerShape(3.dp), CutCornerShape(12.dp))
    else -> RailShapes(RoundedCornerShape(14.dp), RoundedCornerShape(6.dp), RoundedCornerShape(26.dp))
}

private fun Modifier.trackSurface(style: AppStyleSpec, shape: Shape): Modifier =
    this
        .background(style.cardBg, shape)
        .border(
            if (style.surfaceKind == SurfaceKind.BRUTAL) 2.dp else style.cardBorderWidth.coerceAtLeast(1.dp),
            style.cardBorder,
            shape,
        )
