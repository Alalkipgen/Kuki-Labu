package com.kukilabu.data.prefs

import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.BookBarHeight
import com.kukilabu.domain.BookBarStyle
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.CornerRadiusVariant
import com.kukilabu.domain.DockStyleOverride
import com.kukilabu.domain.HymnListLayout
import com.kukilabu.domain.ListDensityVariant
import com.kukilabu.domain.LyricsChorusStyle
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.LyricsVerseStyle
import com.kukilabu.domain.UiVariantOverrides
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Picking a theme preset: the one in use keeps its customizations, another keeps the reading choices, density, list layout and book bar. */
class PresetPickTest {
    private val custom = UiVariantOverrides(
        accentColor = AccentColorVariant.CORAL,
        lyricsHeaderStyle = LyricsHeaderStyle.CLASSIC,
        lyricsVerseStyle = LyricsVerseStyle.LABEL,
        lyricsChorusStyle = LyricsChorusStyle.BRACKET,
        listDensity = ListDensityVariant.COMPACT,
        cardStyle = CardStyleOverride.BRUTAL,
        cornerRadius = CornerRadiusVariant.SHARP,
        dockStyle = DockStyleOverride.ICON_ONLY,
        hymnListLayout = HymnListLayout.SEPARATE_CARDS,
        bookBarStyle = BookBarStyle.PILLS,
        bookBarHeight = BookBarHeight.COMPACT,
    )

    @Test fun pickingTheThemeInUseChangesNothing() {
        for (style in UiStyle.entries) assertNull(overridesAfterPresetPick(style, style, custom))
    }

    @Test fun pickingAnotherThemeKeepsTheReadingChoicesAndDensity() {
        val kept = overridesAfterPresetPick(UiStyle.LIQUID_GLASS, UiStyle.SOFT_CLAY, custom)!!
        assertEquals(LyricsHeaderStyle.CLASSIC, kept.lyricsHeaderStyle)
        assertEquals(LyricsVerseStyle.LABEL, kept.lyricsVerseStyle)
        assertEquals(LyricsChorusStyle.BRACKET, kept.lyricsChorusStyle)
        assertEquals(ListDensityVariant.COMPACT, kept.listDensity)
        assertEquals(HymnListLayout.SEPARATE_CARDS, kept.hymnListLayout)
        assertEquals(BookBarStyle.PILLS, kept.bookBarStyle)
        assertEquals(BookBarHeight.COMPACT, kept.bookBarHeight)
        assertEquals(
            custom.readerChoicesOnly().copy(
                listDensity = ListDensityVariant.COMPACT,
                hymnListLayout = HymnListLayout.SEPARATE_CARDS,
                bookBarStyle = BookBarStyle.PILLS,
                bookBarHeight = BookBarHeight.COMPACT,
            ),
            kept,
        )
    }

    @Test fun pickingAnotherThemeResetsTheSignatureLooks() {
        val kept = overridesAfterPresetPick(UiStyle.LIQUID_GLASS, UiStyle.SOFT_CLAY, custom)!!
        assertNull(kept.accentColor)
        assertNull(kept.cardStyle)
        assertNull(kept.cornerRadius)
        assertNull(kept.dockStyle)
        assertNull(kept.cardBorderWeight)
        assertNull(kept.badgeStyle)
    }

    @Test fun onlyReadingChoicesAndDensityLeaveNothingToReset() {
        val readingOnly = custom.keptAcrossPresets()
        assertEquals(readingOnly, overridesAfterPresetPick(UiStyle.LIQUID_GLASS, UiStyle.SOFT_CLAY, readingOnly))
    }

    @Test fun noSavedThemeIsLiquidGlass() {
        assertEquals(UiStyle.LIQUID_GLASS, parseUiStyle(null))
        assertEquals(UiStyle.LIQUID_GLASS, parseUiStyle("NOT_A_THEME"))
        assertEquals(UiStyle.NORDIC_ZEN, parseUiStyle("NORDIC_ZEN"))
        // So re-picking Liquid Glass before any theme was saved keeps the customizations too.
        assertNull(overridesAfterPresetPick(parseUiStyle(null), UiStyle.LIQUID_GLASS, custom))
    }
}
