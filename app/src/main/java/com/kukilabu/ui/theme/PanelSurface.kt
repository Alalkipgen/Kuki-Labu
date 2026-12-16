package com.kukilabu.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Where a row sits in a grouped list panel. A long list (517 hymns) is
 * drawn as one panel, but a LazyColumn composes rows one by one, so each
 * row draws its own slice of the panel: the first rounds the top corners,
 * the last the bottom ones, and the rows between are square.
 */
enum class PanelPosition {
    ONLY,
    FIRST,
    MIDDLE,
    LAST,
    ;

    val roundsTop: Boolean get() = this == ONLY || this == FIRST
    val roundsBottom: Boolean get() = this == ONLY || this == LAST

    companion object {
        fun of(index: Int, count: Int): PanelPosition = when {
            count <= 1 -> ONLY
            index <= 0 -> FIRST
            index >= count - 1 -> LAST
            else -> MIDDLE
        }
    }
}

/** Editorial (cardless) styles keep flat rows with hairlines; every other style groups lists in a panel. */
fun AppStyleSpec.usesListPanel(): Boolean = surfaceKind != SurfaceKind.EDITORIAL_FLAT

/** Hairline between rows inside a panel, strong enough to read on the style's card colour. */
fun AppStyleSpec.panelDividerColor(): Color = when (surfaceKind) {
    SurfaceKind.BRUTAL, SurfaceKind.SWISS_GRID, SurfaceKind.CYBER_CUT, SurfaceKind.EDITORIAL_FLAT -> cardBorder
    else -> colors.onSurface.copy(alpha = if (isDark) 0.14f else 0.10f)
}

fun AppStyleSpec.panelDividerWidth(): Dp = if (surfaceKind == SurfaceKind.BRUTAL) 1.5.dp else 0.75.dp

/** The clip shape of one panel slice (chamfered for Cyber, rounded otherwise). */
fun panelSegmentShape(style: AppStyleSpec, position: PanelPosition, radius: Dp = style.cardRadius): Shape {
    val top = if (position.roundsTop) radius else 0.dp
    val bottom = if (position.roundsBottom) radius else 0.dp
    return if (style.surfaceKind == SurfaceKind.CYBER_CUT) {
        CutCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
    } else {
        RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
    }
}

/** Neumorphic Clay top-left highlight and bottom-right shadow, adapted for light vs dark canvases. */
internal fun clayHighlightColor(isDark: Boolean): Color =
    if (isDark) Color(0x22FFFFFF) else Color(0xD9FFFFFF)

internal fun clayShadowColor(isDark: Boolean): Color =
    if (isDark) Color(0x80000000) else Color(0x3664748B)

/**
 * Draws this row's slice of a grouped panel in the active style: the
 * card fill, the border on the panel's outer edges only (no seams
 * between rows), and the style's outer shadow (Neo-Brutal hard offset,
 * Clay highlight + shadow). Plain draw calls, no blur: a glass panel is
 * a translucent fill, because a real-time blur per row is too heavy for
 * a 500-row list on an old phone.
 */
fun Modifier.panelSegment(
    style: AppStyleSpec,
    position: PanelPosition,
    radius: Dp = style.cardRadius,
): Modifier = drawWithCache {
    val segmentOutline = panelSegmentShape(style, position, radius).createOutline(size, layoutDirection, this)
    val segmentPath = Path().apply { addOutline(segmentOutline) }
    val borderPx = style.cardBorderWidth.toPx()
    val shadows: List<Pair<Offset, Color>> = when {
        style.brutalShadow != null -> listOf(Offset(3.5.dp.toPx(), 3.5.dp.toPx()) to style.brutalShadow)
        style.surfaceKind == SurfaceKind.CLAY -> listOf(
            Offset(-3.dp.toPx(), -3.dp.toPx()) to clayHighlightColor(style.isDark),
            Offset(3.dp.toPx(), 3.dp.toPx()) to clayShadowColor(style.isDark),
        )
        else -> emptyList()
    }
    val shadowReach = shadows.maxOfOrNull { maxOf(kotlin.math.abs(it.first.x), kotlin.math.abs(it.first.y)) } ?: 0f
    // The whole panel's outline, stretched past every open edge of this
    // slice so that only the panel's real outer edges fall inside it.
    val reach = radius.toPx() + borderPx + shadowReach + 2f
    val top = if (position.roundsTop) 0f else -reach
    val bottom = if (position.roundsBottom) size.height else size.height + reach
    val wholeShape = panelSegmentShape(style, PanelPosition.ONLY, radius)
    val wholeOutline = wholeShape.createOutline(Size(size.width, bottom - top), layoutDirection, this)
    val borderOutline = wholeShape.createOutline(
        Size((size.width - borderPx).coerceAtLeast(0f), (bottom - top - borderPx).coerceAtLeast(0f)),
        layoutDirection,
        this,
    )
    val sliceTop = if (position.roundsTop) -shadowReach - 1f else 0f
    val sliceBottom = if (position.roundsBottom) size.height + shadowReach + 1f else size.height
    val fill = style.cardBg
    val borderColor = style.cardBorder

    onDrawBehind {
        if (shadows.isNotEmpty()) {
            clipPath(segmentPath, ClipOp.Difference) {
                clipRect(left = -reach, top = sliceTop, right = size.width + reach, bottom = sliceBottom) {
                    shadows.forEach { (offset, color) ->
                        translate(offset.x, top + offset.y) { drawOutline(wholeOutline, color) }
                    }
                }
            }
        }
        drawOutline(segmentOutline, fill)
        if (borderPx > 0f && borderColor.alpha > 0f) {
            clipRect(0f, 0f, size.width, size.height) {
                translate(borderPx / 2f, top + borderPx / 2f) {
                    drawOutline(borderOutline, borderColor, style = Stroke(borderPx))
                }
            }
        }
    }
}
