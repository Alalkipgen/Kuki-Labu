package com.kukilabu.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * This style in Legacy Dynamic colour: the wallpaper's [colors] (light or
 * [dark]) replace its palette, and its sheets, dialogs and rims take the
 * standard set for that mode. When the wallpaper palette is dark on a
 * light style, or light on a dark one, the style's backdrop would put
 * light text on a light ground (or dark text on a dark one), so the
 * backdrop follows the palette instead: the Liquid mesh in the palette's
 * own colours, its glows faded until text on glass reads; a backdrop
 * painted in the style's fixed colours gives way to the palette's plain
 * canvas. Glass then takes the palette's colours too, as on themes whose
 * glass follows their palette (see [DecorColors.fromPalette]): tinted
 * with the card colour instead of the style's white or navy.
 */
internal fun AppStyleSpec.withDynamicColors(colors: ColorScheme, dark: Boolean): AppStyleSpec {
    val dynamic = copy(
        isDark = dark,
        decor = DecorColors.standard(dark),
        colors = colors,
        canvasBg = colors.background,
        cardBg = colors.surfaceContainerLowest,
        cardBorder = colors.outlineVariant,
        // The style's control outline and off track suit its own palette, not the wallpaper's.
        controlOutline = null,
        switchOffTrack = null,
    )
    if (dark == isDark) return dynamic
    val card = dynamic.cardBg
    val repainted = dynamic.copy(
        decor = DecorColors.fromPalette(dark, colors.background, colors.primary),
        backdropKind = if (backdropKind in BACKDROPS_FROM_PALETTE) backdropKind else BackdropKind.SOLID,
        glassTint = if (glassTint == Color.Transparent) glassTint else card.copy(alpha = card.alpha.coerceIn(GLASS_TINT_MIN, GLASS_TINT_MAX)),
    )
    return if (repainted.backdropKind == BackdropKind.LIQUID_MESH) repainted.withReadableMesh() else repainted
}

/** Backdrops drawn from the spec's canvas and decorations, not fixed colours. */
private val BACKDROPS_FROM_PALETTE = setOf(BackdropKind.LIQUID_MESH, BackdropKind.LINEAR_AURA, BackdropKind.SOLID)
