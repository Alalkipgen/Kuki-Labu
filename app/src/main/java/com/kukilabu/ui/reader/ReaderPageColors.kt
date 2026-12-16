package com.kukilabu.ui.reader

import androidx.compose.ui.graphics.Color

/** The lyrics page backgrounds: index 0 follows the theme, then Sky, Lavender, Cream, Mint and Night. */
internal val ReaderBackgrounds: List<Color?> = listOf(
    null,
    Color(0xFFE0F2FE),
    Color(0xFFEDE9FE),
    Color(0xFFFEF3C7),
    Color(0xFFDCFCE7),
    Color(0xFF0F172A),
)

/** The dark background (Night), on which the lyrics turn white. */
internal const val NIGHT_BACKGROUND = 5

/**
 * The lyric colours on a chosen page background, the same on every theme:
 * dark ink on the four pale tints, light ink on Night. ContrastTest checks
 * each pair against WCAG AA (D-57).
 */
internal object ReaderPageColors {
    val TintText = Color(0xFF0F172A)
    val TintAccent = Color(0xFF0B50DA)
    val TintMeta = Color(0xFF5D6788)
    val NightText = Color(0xFFF8FAFC)
    val NightAccent = Color(0xFF7EA6FF)
    val NightMeta = Color(0xFFCBD5E1)
}

/** Subtle chorus band that stays on the selected page tint, rather than a theme's unrelated surface. */
internal fun readerTintChorusFill(accent: Color, night: Boolean): Color =
    accent.copy(alpha = if (night) 0.08f else 0.06f)
