package com.kukilabu.ui.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.kukilabu.ui.theme.contrastRatio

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

/** The Manuscript layout's paper and the Stage and Spotify layouts' darkest page. */
internal val ManuscriptPaper = Color(0xFFFAF3E3)
internal val StagePage = Color(0xFF070B12)
internal val SpotifyPageStops = listOf(Color(0xFF1E3A8A), Color(0xFF172554), Color(0xFF0F172A))

/**
 * A split card on a page tint: the page moved a little toward the lyric
 * text, so the card shows on its own page colour (it used to be the same
 * colour and disappear).
 */
internal fun readerTintCardFill(page: Color, text: Color): Color = text.copy(alpha = 0.06f).compositeOver(page)

/**
 * A verse number's badge in the layouts other than the default: the
 * accent's tint over what is behind it ([backdrop], the page or a split
 * card), and the accent on it while that reads 4.5:1, else the lyric text
 * colour. Returns the fill and the number's colour.
 */
internal fun readerVerseBadgeColors(backdrop: Color, accent: Color, text: Color, onDark: Boolean): Pair<Color, Color> {
    val fill = accent.copy(alpha = if (onDark) 0.20f else 0.12f).compositeOver(backdrop)
    return fill to if (contrastRatio(accent, fill) >= 4.5f) accent else text
}
