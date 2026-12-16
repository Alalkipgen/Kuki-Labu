package com.kukilabu.ui.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.ReaderLayoutVariant
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.applyVariantOverrides
import com.kukilabu.ui.theme.contrastRatio
import com.kukilabu.ui.theme.styleSpecFor
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The verse badges and split cards of the lyrics layouts other than the
 * default, on every page they can sit on (D-93). The page, text and accent
 * per layout mirror ReaderScreen's lyric colours.
 */
class ReaderLayoutColorsTest {
    private data class Page(val page: Color, val text: Color, val accent: Color, val onDark: Boolean, val tinted: Boolean)

    private fun pageFor(layout: ReaderLayoutVariant, bgIndex: Int, s: AppStyleSpec): Page {
        val bg = ReaderBackgrounds[bgIndex]
        return when {
            bgIndex == NIGHT_BACKGROUND -> Page(bg!!, ReaderPageColors.NightText, ReaderPageColors.NightAccent, onDark = true, tinted = true)
            bg != null -> Page(bg, ReaderPageColors.TintText, ReaderPageColors.TintAccent, onDark = false, tinted = true)
            layout == ReaderLayoutVariant.SPOTIFY_FULL -> Page(SpotifyPageStops[1], Color(0xFFF8FAFC), Color(0xFF93C5FD), onDark = true, tinted = false)
            layout == ReaderLayoutVariant.STAGE_PRO -> Page(StagePage, Color(0xFFF8FAFC), Color(0xFFFDE047), onDark = true, tinted = false)
            layout == ReaderLayoutVariant.MANUSCRIPT -> Page(ManuscriptPaper, Color(0xFF2B2118), Color(0xFF9A3412), onDark = false, tinted = false)
            else -> Page(s.canvasBg, s.colors.onSurface, s.colors.primary, onDark = s.isDark, tinted = false)
        }
    }

    private val badgeLayouts = ReaderLayoutVariant.entries - setOf(
        ReaderLayoutVariant.CARDED,
        ReaderLayoutVariant.MINIMAL_ZEN,
        ReaderLayoutVariant.EDITORIAL_DROP,
    )
    private val splitLayouts = setOf(ReaderLayoutVariant.SPLIT_CARDS, ReaderLayoutVariant.APPLE_GLOW)

    @Test fun verseBadgesReadOnEveryPageLayoutAndTheme() {
        val failures = mutableListOf<String>()
        var combinations = 0
        var lowest = Float.MAX_VALUE
        for (preset in UiStyle.entries) for (accent in listOf<AccentColorVariant?>(null) + AccentColorVariant.entries)
            for (card in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) {
                val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(accentColor = accent, cardStyle = card))
                for (layout in badgeLayouts) for (bgIndex in ReaderBackgrounds.indices) {
                    val p = pageFor(layout, bgIndex, s)
                    val cardFill = if (p.tinted) readerTintCardFill(p.page, p.text) else s.cardBg
                    val backdrop = if (layout in splitLayouts) cardFill.compositeOver(p.page) else p.page
                    val (fill, ink) = readerVerseBadgeColors(backdrop, p.accent, p.text, p.onDark)
                    combinations++
                    val ratio = contrastRatio(ink, fill)
                    lowest = minOf(lowest, ratio)
                    if (ratio < 4.5f) failures += "$preset/$accent/$card/$layout/bg$bgIndex=%.2f".format(java.util.Locale.US, ratio)
                }
            }
        println("READER_BADGES combinations=$combinations failures=${failures.size} lowest=%.2f".format(java.util.Locale.US, lowest))
        assertTrue("verse badge number under 4.5:1: ${failures.take(20)}", failures.isEmpty())
    }

    @Test fun splitCardsStandOutFromEveryPageTint() {
        ReaderBackgrounds.forEachIndexed { index, bg ->
            if (bg == null) return@forEachIndexed
            val text = if (index == NIGHT_BACKGROUND) ReaderPageColors.NightText else ReaderPageColors.TintText
            val card = readerTintCardFill(bg, text)
            assertNotEquals("card on page $index", bg, card)
            assertTrue("card edge on page $index", contrastRatio(card, bg) >= 1.05f)
            assertTrue("lyrics on the card of page $index", contrastRatio(text, card) >= 7f)
        }
    }
}
