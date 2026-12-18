package com.kukilabu.ui.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.kukilabu.domain.ReaderLayoutVariant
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
 * Accent text on the accent's own tint: the tint ([alpha]) over each
 * colour it can sit on ([backdrops]), and the accent on it while that
 * reads 4.5:1 on every one, else [fallbackInk]. Returns the fill over the
 * first backdrop and the text colour.
 */
internal fun accentOnOwnTint(accent: Color, alpha: Float, backdrops: List<Color>, fallbackInk: Color): Pair<Color, Color> {
    val fills = backdrops.map { accent.copy(alpha = alpha).compositeOver(it) }
    val ink = if (fills.all { contrastRatio(accent, it) >= 4.5f }) accent else fallbackInk
    return fills.first() to ink
}

/** [accentOnOwnTint] on one [backdrop]. */
internal fun accentOnOwnTint(accent: Color, alpha: Float, backdrop: Color, fallbackInk: Color): Pair<Color, Color> =
    accentOnOwnTint(accent, alpha, listOf(backdrop), fallbackInk)

/**
 * Accent text straight on what it sits on (the default layout's verse
 * numbers and CHORUS labels, on the page or the chorus card): the accent
 * while it reads 4.5:1 on every one of [backdrops], else [text].
 */
internal fun accentOnPage(accent: Color, backdrops: List<Color>, text: Color): Color =
    accentOnOwnTint(accent, 0f, backdrops, text).second

/** The Indent chorus's lines: the lyric text mixed this far toward the accent. */
internal const val CHORUS_INK_MIX = 0.5f

/**
 * The Indent chorus's lines on [page]: [text] mixed [CHORUS_INK_MIX] toward
 * [accent], or less while the mix falls under 7:1 (or under the plain
 * text's own contrast, where that is lower).
 */
internal fun chorusIndentInk(text: Color, accent: Color, page: Color): Color {
    val floor = minOf(7f, contrastRatio(text, page))
    var mix = CHORUS_INK_MIX
    while (mix > 0f) {
        val ink = lerp(text, accent, mix)
        if (contrastRatio(ink, page) >= floor) return ink
        mix -= 0.05f
    }
    return text
}

/**
 * A verse number's badge in the layouts other than the default: the
 * accent's tint over what is behind it ([backdrop], the page or a split
 * card), and the accent on it while that reads 4.5:1, else the lyric text
 * colour. Returns the fill and the number's colour.
 */
internal fun readerVerseBadgeColors(backdrop: Color, accent: Color, text: Color, onDark: Boolean): Pair<Color, Color> =
    accentOnOwnTint(accent, if (onDark) 0.20f else 0.12f, backdrop, text)

/** How strongly the Apple Glow page's accent glow starts at its top. */
internal fun appleGlowTopAlpha(isDark: Boolean): Float = if (isDark) 0.22f else 0.14f

/**
 * The top of the lyrics page, where the top bar floats: the chosen tint,
 * else where the layout's gradient starts (Spotify's lightest blue, Apple
 * Glow's accent glow over [page]), else [page].
 */
internal fun readerTopBarPage(layout: ReaderLayoutVariant, tint: Color?, page: Color, accent: Color, isDark: Boolean): Color = when {
    tint != null -> tint
    layout == ReaderLayoutVariant.SPOTIFY_FULL -> SpotifyPageStops.first()
    layout == ReaderLayoutVariant.APPLE_GLOW -> accent.copy(alpha = appleGlowTopAlpha(isDark)).compositeOver(page)
    else -> page
}
