package com.kukilabu.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kukilabu.domain.DockStyleOverride
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.DockKind
import com.kukilabu.ui.theme.StyleMetrics
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.glassPillDock
import com.kukilabu.ui.theme.shapes
import com.kukilabu.ui.theme.styleCardShape

// Miniatures for the Theme thumbnails and the Customizer's tiles: a theme
// drawn the way the app draws it — its own backdrop, surface, colours and
// shapes — only smaller. Corners shrink with the miniature's height, so a
// shape keeps its look instead of turning into a pill.

/** How tall the app's list row and dock are; a miniature's corners scale against them. */
internal val MiniRowFullHeight = 56.dp
private val MiniDockFullHeight = 65.dp

/** A brutal hard shadow, scaled down from the app's 3.5 dp. */
private val MiniShadowOffset = 2.dp

/** [radius] on a miniature [height] tall of something [fullHeight] tall in the app. */
internal fun miniRadius(radius: Dp, height: Dp, fullHeight: Dp = MiniRowFullHeight): Dp =
    radius * (height / fullHeight)

/** A card [height] tall in [spec]'s own surface: its hard shadow, fill, border and shape. */
@Composable
internal fun MiniCard(
    spec: AppStyleSpec,
    height: Dp,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val radius = miniRadius(spec.cardRadius, height)
    val shape = styleCardShape(spec, radius)
    Box(modifier.height(height)) {
        spec.brutalShadow?.let { shadow ->
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = MiniShadowOffset, y = MiniShadowOffset)
                    .clip(shape)
                    .background(shadow),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .applyGlassOrStyleSurface(
                    style = spec,
                    shape = shape,
                    hazeState = null,
                    cornerRadiusForClay = radius,
                ),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * The tab dock as the app draws it for [spec] (the theme with the
 * Customizer's choices applied) and [dockStyle]: the flat bar with its
 * hairline, or the floating dock in its material, shape and shadow.
 */
@Composable
internal fun MiniDock(spec: AppStyleSpec, dockStyle: DockStyleOverride?, modifier: Modifier = Modifier) {
    val showLabels = dockStyle != DockStyleOverride.ICON_ONLY
    if (spec.dockKind == DockKind.FLAT_EDITORIAL) {
        Column(modifier.fillMaxWidth().background(spec.navBg)) {
            HorizontalDivider(thickness = StyleMetrics.flatDockHairline, color = spec.navBorder)
            MiniDockDots(spec, showLabels)
        }
        return
    }
    val surface = when (dockStyle) {
        DockStyleOverride.GLASS_PILL -> spec.glassPillDock()
        DockStyleOverride.STANDARD_PILL -> spec.copy(surfaceKind = SurfaceKind.STANDARD)
        else -> spec
    }
    val height = 26.dp
    val radius = miniRadius(spec.shapes.dockRadius(), height, MiniDockFullHeight)
    val shape = if (spec.dockKind == DockKind.CYBER_CHAMFER) CutCornerShape(radius) else RoundedCornerShape(radius)
    val shadow = if (dockStyle == null || dockStyle == DockStyleOverride.ICON_ONLY) spec.brutalShadow else null
    Box(modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp)) {
        if (shadow != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = MiniShadowOffset, y = MiniShadowOffset)
                    .clip(shape)
                    .background(shadow),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .applyGlassOrStyleSurface(
                    style = surface,
                    shape = shape,
                    hazeState = null,
                    fillColor = spec.navBg,
                    borderColor = spec.navBorder,
                    cornerRadiusForClay = radius,
                ),
        ) { MiniDockDots(spec, showLabels) }
    }
}

/** Four tabs, the first chosen, in [spec]'s tab colours. */
@Composable
private fun MiniDockDots(spec: AppStyleSpec, showLabels: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = if (showLabels) 4.dp else 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(4) { idx ->
            val tint = if (idx == 0) spec.navActiveTint else spec.navInactiveTint
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(if (showLabels) 7.dp else 9.dp)
                        .clip(CircleShape)
                        .background(tint),
                )
                if (showLabels) {
                    Spacer(Modifier.height(2.5.dp))
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(tint.copy(alpha = tint.alpha * 0.85f)),
                    )
                }
            }
        }
    }
}
