package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.ui.reader.NIGHT_BACKGROUND
import com.kukilabu.ui.reader.ReaderBackgrounds
import com.kukilabu.ui.reader.ReaderPageColors
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * WCAG 2.x contrast for every theme preset (D-57), the numbers behind the
 * DESIGN.md colour table. Translucent tokens are laid over what they sit
 * on (card on canvas, dock on canvas, active tab on dock) before measuring.
 *
 * - Lyrics (onSurface) on the page and on cards: 7:1 (AAA body text).
 * - Secondary text, accent text, pill, tab and badge labels: 4.5:1 (AA).
 */
class ContrastTest {

    @Test
    fun lyricsReachAaaOnEveryTheme() {
        forEachStyle { name, s ->
            val card = s.cardBg over s.canvasBg
            check(name, "onSurface on canvas", s.colors.onSurface, s.canvasBg, 7.0)
            check(name, "onSurface on card", s.colors.onSurface, card, 7.0)
        }
    }

    @Test
    fun secondaryAndAccentTextReachAa() {
        forEachStyle { name, s ->
            val card = s.cardBg over s.canvasBg
            check(name, "onSurfaceVariant on canvas", s.colors.onSurfaceVariant, s.canvasBg, AA)
            check(name, "onSurfaceVariant on card", s.colors.onSurfaceVariant, card, AA)
            check(name, "primary on canvas", s.colors.primary, s.canvasBg, AA)
            check(name, "primary on card", s.colors.primary, card, AA)
            check(name, "onPrimary on primary", s.colors.onPrimary, s.colors.primary, AA)
        }
    }

    @Test
    fun pillsTabsAndBadgesReachAa() {
        forEachStyle { name, s ->
            val card = s.cardBg over s.canvasBg
            check(name, "active pill", s.pillActiveText, s.pillActiveBg over s.canvasBg, AA)
            check(name, "inactive pill", s.pillInactiveText, s.pillInactiveBg over s.canvasBg, AA)
            // The dock as painted: a glass dock shows the frosted tint and sheen, not navBg.
            paintedSurface(s, s.navBg).forEachIndexed { i, dock ->
                check(name, "inactive tab on dock $i", s.navInactiveTint, dock, AA)
                if (s.surfaceKind == SurfaceKind.BENTO) {
                    // Bento's active tab is white on a navActiveTint → heroEnd gradient.
                    check(name, "active tab start", Color.White, s.navActiveTint, AA)
                    check(name, "active tab end", Color.White, s.heroEnd, AA)
                } else {
                    check(name, "active tab on dock $i", s.navActiveTint, s.navActiveBg over dock, AA)
                }
            }
            check(name, "badge", s.badgeText, s.badgeBg over card, AA)
        }
    }

    @Test
    fun lyricsOnThePageTintsReachAa() {
        ReaderBackgrounds.forEachIndexed { index, bg ->
            if (bg == null) return@forEachIndexed
            val night = index == NIGHT_BACKGROUND
            val text = if (night) ReaderPageColors.NightText else ReaderPageColors.TintText
            val accent = if (night) ReaderPageColors.NightAccent else ReaderPageColors.TintAccent
            val meta = if (night) ReaderPageColors.NightMeta else ReaderPageColors.TintMeta
            check("background $index", "lyrics", text, bg, 7.0)
            check("background $index", "accent", accent, bg, AA)
            check("background $index", "meta", meta, bg, AA)
        }
    }

    private fun forEachStyle(block: (String, AppStyleSpec) -> Unit) {
        UiStyle.entries.forEach { block(it.name, styleSpecFor(it)) }
    }

    private fun check(where: String, what: String, fg: Color, bg: Color, minimum: Double) {
        val ratio = contrast(fg over bg, bg)
        assertTrue(
            "$where: $what is %.2f:1, needs %.1f:1".format(ratio, minimum),
            ratio >= minimum,
        )
    }

    private companion object {
        const val AA = 4.5

        /** [this] painted over an opaque [bg] (alpha compositing in sRGB). */
        infix fun Color.over(bg: Color): Color {
            val a = alpha
            return Color(
                red = red * a + bg.red * (1 - a),
                green = green * a + bg.green * (1 - a),
                blue = blue * a + bg.blue * (1 - a),
                alpha = 1f,
            )
        }

        fun channel(c: Float): Double =
            if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

        fun luminance(c: Color): Double =
            0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

        fun contrast(a: Color, b: Color): Double {
            val la = luminance(a)
            val lb = luminance(b)
            return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
        }
    }
}
