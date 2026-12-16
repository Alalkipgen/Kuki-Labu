package com.kukilabu.data.prefs

import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.UiVariantOverrides
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Picking a theme preset: the one in use keeps its customizations, another keeps the reading choices. */
class PresetPickTest {
    private val custom = UiVariantOverrides(
        accentColor = AccentColorVariant.CORAL,
        lyricsHeaderStyle = LyricsHeaderStyle.CLASSIC,
    )

    @Test fun pickingTheThemeInUseChangesNothing() {
        for (style in UiStyle.entries) assertNull(overridesAfterPresetPick(style, style, custom))
    }

    @Test fun pickingAnotherThemeKeepsOnlyTheReadingChoices() {
        val kept = overridesAfterPresetPick(UiStyle.LIQUID_GLASS, UiStyle.SOFT_CLAY, custom)
        assertEquals(custom.readerChoicesOnly(), kept)
        assertEquals(LyricsHeaderStyle.CLASSIC, kept!!.lyricsHeaderStyle)
        assertNull(kept.accentColor)
    }

    @Test fun noSavedThemeIsLiquidGlass() {
        assertEquals(UiStyle.LIQUID_GLASS, parseUiStyle(null))
        assertEquals(UiStyle.LIQUID_GLASS, parseUiStyle("NOT_A_THEME"))
        assertEquals(UiStyle.NORDIC_ZEN, parseUiStyle("NORDIC_ZEN"))
        // So re-picking Liquid Glass before any theme was saved keeps the customizations too.
        assertNull(overridesAfterPresetPick(parseUiStyle(null), UiStyle.LIQUID_GLASS, custom))
    }
}
