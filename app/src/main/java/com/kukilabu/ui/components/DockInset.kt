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
