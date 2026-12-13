package com.kukilabu.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Height of the floating tab dock over the bottom of a tab screen (D-52).
 * The tab screens draw under the dock: their lists end with this much
 * extra room, so the last row still scrolls clear of it, and fade out
 * as they pass beneath it ([fadeBottom]). 0 on screens without the dock.
 */
val LocalDockInset = staticCompositionLocalOf { 0.dp }

/**
 * Fades the content out over its bottom [from]: fully drawn above that,
 * 18% at three quarters of the way down, gone at the bottom edge.
 */
fun Modifier.fadeBottom(from: Dp): Modifier =
    if (from <= 0.dp) {
        this
    } else {
        graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val h = from.toPx().coerceAtMost(size.height)
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Black,
                        0.75f to Color.Black.copy(alpha = 0.18f),
                        1f to Color.Transparent,
                        startY = size.height - h,
                        endY = size.height,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
    }

/**
 * Fades the content out over [width] at the start and/or end edge: the
 * sides a horizontally scrolling row can still scroll towards, so a cut
 * chip reads as "more this way" rather than a broken label.
 */
fun Modifier.fadeEdges(start: Boolean, end: Boolean, width: Dp = 44.dp): Modifier =
    if (!start && !end) {
        this
    } else {
        fadeEdgesLayer(start, end, width)
    }

private fun Modifier.fadeEdgesLayer(start: Boolean, end: Boolean, width: Dp): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val w = width.toPx().coerceAtMost(size.width / 2)
            val rtl = layoutDirection == LayoutDirection.Rtl
            val fadeLeft = if (rtl) end else start
            val fadeRight = if (rtl) start else end
            if (fadeRight) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Black,
                        1f to Color.Transparent,
                        startX = size.width - w,
                        endX = size.width,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
            if (fadeLeft) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black,
                        startX = 0f,
                        endX = w,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
