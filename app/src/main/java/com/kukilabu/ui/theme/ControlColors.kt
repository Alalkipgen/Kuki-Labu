package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/** How far the platform dims the page behind a dialog window. */
internal const val DialogScrimDim = 0.6f

/**
 * The resting edge of a field and of a switch that is off (its thumb and
 * rim): the style's control outline when it has one (Liquid Glass's
 * slate), else the palette outline where it reads on a dialog, else the
 * secondary text colour (AMOLED Mint's sage) — many palettes' outline is
 * a faint card border that an empty field or an off switch would vanish in.
 */
fun AppStyleSpec.restingOutline(): Color {
    controlOutline?.let { return it }
    val dialog = dialogFill()
    val outline = colors.outline
    return if (contrastRatio(outline.compositeOver(dialog), dialog) >= BOUNDARY_CONTRAST) {
        outline
    } else {
        colors.onSurfaceVariant
    }
}

/**
 * A dialog's fill, always opaque. A glass style keeps its frosted sheet tint,
 * laid over the dimmed page as the window shows it; any other style lays its
 * raised container colour over the page.
 */
fun AppStyleSpec.dialogFill(): Color {
    val page = canvasBg.copy(alpha = 1f)
    return if (surfaceKind == SurfaceKind.GLASS) {
        decor.dialogBg.compositeOver(Color.Black.copy(alpha = DialogScrimDim).compositeOver(page))
    } else {
        colors.surfaceContainerHigh.compositeOver(page)
    }
}

/** Text and icons on a red filled button: white on a light style, the palette's on-error tone on a dark one. */
fun AppStyleSpec.onDangerFill(): Color = if (isDark) colors.onError else Color.White

/** A filled button that cannot be pressed yet: a quiet tinted pill… */
fun AppStyleSpec.disabledFill(): Color = colors.onSurface.copy(alpha = 0.12f)

/** …and its label, readable but plainly asleep. */
fun AppStyleSpec.disabledContent(): Color = colors.onSurface.copy(alpha = 0.38f)
