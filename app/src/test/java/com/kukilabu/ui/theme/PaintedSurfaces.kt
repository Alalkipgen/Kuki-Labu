package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * A surface as it is painted, not as its tokens read. Glass with the blur
 * on shows the frosted tint and the sheen (the blur ignores the fill), so
 * text on it is measured against every one of those colours; any other
 * surface shows its fill over what it sits on.
 */
internal fun paintedSurface(
    style: AppStyleSpec,
    fill: Color,
    under: Color = style.canvasBg,
    glass: Boolean = style.surfaceKind == SurfaceKind.GLASS,
): List<Color> = if (glass) style.frostedGlassColors() else listOf(fill.compositeOver(under))
