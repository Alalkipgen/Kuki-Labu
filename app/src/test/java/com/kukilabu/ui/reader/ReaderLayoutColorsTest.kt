package com.kukilabu.ui.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.LyricsPlayerDockStyle
import com.kukilabu.domain.ReaderLayoutVariant
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.applyVariantOverrides
import com.kukilabu.ui.theme.contrastRatio
import com.kukilabu.ui.theme.styleSpecFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The verse badges, split cards, accent-on-tint numbers and the default
 * layout's verse numbers and chorus inks of the lyrics page on every page
 * they can sit on (see docs/DECISIONS.md). The page, text and accent per
 * layout mirror ReaderScreen's lyric colours.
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

    /** Every theme with every accent and card style override, and the theme's own. */
    private fun everyTheme(): List<Pair<String, AppStyleSpec>> =
        UiStyle.entries.flatMap { preset ->
            (listOf<AccentColorVariant?>(null) + AccentColorVariant.entries).flatMap { accent ->
                (listOf<CardStyleOverride?>(null) + CardStyleOverride.entries).map { card ->
                    "$preset/$accent/$card" to styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(accentColor = accent, cardStyle = card))
                }
            }
        }

    private fun report(name: String, failures: List<String>, combinations: Int, lowest: Float) {
        println("$name combinations=$combinations failures=${failures.size} lowest=%.2f".format(java.util.Locale.US, lowest))
        assertTrue("$name under 4.5:1: ${failures.take(20)}", failures.isEmpty())
    }

    /** The default layout's chorus card on [p]: the theme's card, or the page card on a tint or Night. */
    private fun chorusCardBackdrop(p: Page, s: AppStyleSpec): Color {
        val fill = when {
            p.page == s.canvasBg -> s.cardBg
            p.onDark -> Color.White.copy(alpha = 0.08f)
            else -> Color.White.copy(alpha = 0.55f)
        }
        return fill.compositeOver(p.page)
    }

    @Test fun defaultLayoutVerseNumbersAndChorusLabelsReadOnThePageAndTheCard() {
        val failures = mutableListOf<String>()
        var combinations = 0
        var lowest = Float.MAX_VALUE
        var dropLowest = Float.MAX_VALUE
        for ((name, s) in everyTheme()) for (bgIndex in ReaderBackgrounds.indices) {
            val p = pageFor(ReaderLayoutVariant.CARDED, bgIndex, s)
            val card = chorusCardBackdrop(p, s)
            for ((where, backdrop) in listOf("page" to p.page, "card" to card)) {
                val ink = accentOnPage(p.accent, listOf(backdrop), p.text)
                combinations++
                val ratio = contrastRatio(ink, backdrop)
                lowest = minOf(lowest, ratio)
                if (ratio < 4.5f) failures += "$name/bg$bgIndex/$where=%.2f".format(java.util.Locale.US, ratio)
            }
            // The Drop numeral is large text (3:1) in the accent.
            combinations++
            val numeral = contrastRatio(p.accent, p.page)
            dropLowest = minOf(dropLowest, numeral)
            if (numeral < 3f) failures += "$name/bg$bgIndex/drop=%.2f".format(java.util.Locale.US, numeral)
            // The Card chorus keeps the lyric text colour.
            combinations++
            val onCard = contrastRatio(p.text, card)
            lowest = minOf(lowest, onCard)
            if (onCard < 4.5f) failures += "$name/bg$bgIndex/cardText=%.2f".format(java.util.Locale.US, onCard)
        }
        println("CARDED_DROP_NUMERAL lowest=%.2f".format(java.util.Locale.US, dropLowest))
        report("CARDED_VERSE_CHORUS", failures, combinations, lowest)
    }

    @Test fun indentChorusInkReadsLikeTheLyricsOnEveryPage() {
        val failures = mutableListOf<String>()
        var combinations = 0
        var tinted = 0
        var lowest = Float.MAX_VALUE
        for ((name, s) in everyTheme()) for (bgIndex in ReaderBackgrounds.indices) {
            val p = pageFor(ReaderLayoutVariant.CARDED, bgIndex, s)
            val ink = chorusIndentInk(p.text, p.accent, p.page)
            combinations++
            if (ink != p.text) tinted++
            val floor = minOf(7f, contrastRatio(p.text, p.page))
            val ratio = contrastRatio(ink, p.page)
            lowest = minOf(lowest, ratio)
            if (ratio < floor) failures += "$name/bg$bgIndex=%.2f<%.2f".format(java.util.Locale.US, ratio, floor)
        }
        println("CHORUS_INDENT combinations=$combinations tinted=$tinted failures=${failures.size} lowest=%.2f".format(java.util.Locale.US, lowest))
        assertTrue("indent chorus under its floor: ${failures.take(20)}", failures.isEmpty())
        // The tint shows on the pages where it can.
        assertTrue("indent chorus never tinted", tinted > combinations / 2)
    }

    @Test fun swissMonoNumberReadsOnThePageTopAndTheCollapsedPill() {
        val failures = mutableListOf<String>()
        var combinations = 0
        var lowest = Float.MAX_VALUE
        for ((name, s) in everyTheme()) for (layout in ReaderLayoutVariant.entries) for (bgIndex in ReaderBackgrounds.indices) {
            val p = pageFor(layout, bgIndex, s)
            val top = readerTopBarPage(layout, ReaderBackgrounds[bgIndex], p.page, s.colors.primary, s.isDark)
            for (collapsed in listOf(false, true)) {
                val backdrops = readerTopBarNumberBackdrops(s, p.text, top, collapsed)
                val ink = accentOnOwnTint(p.accent, SWISS_MONO_TINT, backdrops, p.text).second
                for (b in backdrops) {
                    combinations++
                    val ratio = contrastRatio(ink, p.accent.copy(alpha = SWISS_MONO_TINT).compositeOver(b))
                    lowest = minOf(lowest, ratio)
                    if (ratio < 4.5f) failures += "$name/$layout/bg$bgIndex/collapsed=$collapsed=%.2f".format(java.util.Locale.US, ratio)
                }
            }
        }
        report("SWISS_MONO", failures, combinations, lowest)
    }

    @Test fun glassOrbLabelReadsOnEveryDockStyle() {
        val failures = mutableListOf<String>()
        var combinations = 0
        var lowest = Float.MAX_VALUE
        for ((name, s) in everyTheme()) for (dock in LyricsPlayerDockStyle.entries) {
            val backdrops = readerDockBackdrops(s, dock)
            val ink = accentOnOwnTint(s.colors.primary, ORB_TINT_TOP, backdrops, s.colors.onSurface).second
            // Both ends of the orb's fading tint.
            for (b in backdrops) for (alpha in listOf(ORB_TINT_TOP, 0.10f)) {
                combinations++
                val ratio = contrastRatio(ink, s.colors.primary.copy(alpha = alpha).compositeOver(b))
                lowest = minOf(lowest, ratio)
                if (ratio < 4.5f) failures += "$name/$dock/a$alpha=%.2f".format(java.util.Locale.US, ratio)
            }
        }
        report("GLASS_ORB", failures, combinations, lowest)
    }

    @Test fun accentStaysWhereItAlreadyReads() {
        val lg = styleSpecFor(UiStyle.LIQUID_GLASS)
        assertEquals("Liquid Glass verse number keeps its accent", lg.colors.primary, accentOnPage(lg.colors.primary, listOf(lg.canvasBg), lg.colors.onSurface))
        val night = ReaderBackgrounds[NIGHT_BACKGROUND]!!
        assertEquals(ReaderPageColors.NightAccent, accentOnPage(ReaderPageColors.NightAccent, listOf(night), ReaderPageColors.NightText))
        // An accent that falls short takes the lyric text.
        assertEquals(Color.Black, accentOnPage(Color(0xFFFFEB3B), listOf(Color.White), Color.Black))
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
