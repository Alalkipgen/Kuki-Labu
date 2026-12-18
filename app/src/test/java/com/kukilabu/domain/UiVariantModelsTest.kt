package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiVariantModelsTest {
    @org.junit.Test
    fun presetResetPreservesReadingAndHomePreferences() {
        val original = UiVariantOverrides(
            accentColor = AccentColorVariant.BLUE,
            lyricsHeaderStyle = LyricsHeaderStyle.CLASSIC,
            showHymnOfDay = true,
            showContinueCard = false,
        )
        val reset = original.readerChoicesOnly()
        org.junit.Assert.assertEquals(LyricsHeaderStyle.CLASSIC, reset.lyricsHeaderStyle)
        org.junit.Assert.assertTrue(reset.showHymnOfDay)
        org.junit.Assert.assertFalse(reset.showContinueCard)
        org.junit.Assert.assertNull(reset.accentColor)
        org.junit.Assert.assertFalse(reset.hasThemeCustomizations())
        org.junit.Assert.assertTrue(original.hasThemeCustomizations())
    }

    @Test
    fun retiredLyricsFieldsAreNotAThemeChange() {
        // Saved by older versions, no longer read: they change nothing on screen.
        val legacy = UiVariantOverrides(
            lyricsTitleStyle = LyricsTitleStyle.GRADIENT_BANNER,
            lyricsSolfaStyle = LyricsSolfaStyle.DARK_MICRO_CHIP,
        )
        assertFalse(legacy.hasThemeCustomizations())
        assertTrue(legacy.copy(cornerRadius = CornerRadiusVariant.SHARP).hasThemeCustomizations())
    }

    @Test
    fun overridesRoundTripAndDefaults() {
        val defaults = UiVariantOverrides()
        assertFalse(defaults.hasCustomizations())

        val custom = UiVariantOverrides(
            cardStyle = CardStyleOverride.BRUTAL,
            cornerRadius = CornerRadiusVariant.SHARP,
            glassBlurDp = 16,
            accentColor = AccentColorVariant.VIOLET,
            iconPack = IconPackVariant.SHARP,
            badgeStyle = BadgeStyleOverride.MONOSPACE_TAG,
            listDensity = ListDensityVariant.COMPACT,
            dockStyle = DockStyleOverride.ICON_ONLY,
            readerLayout = ReaderLayoutVariant.CENTERED,
            showHymnOfDay = true,
            showContinueCard = false,
        )
        assertTrue(custom.hasCustomizations())

        val encoded = VariantCodec.serializeOverrides(custom)
        assertEquals(custom, VariantCodec.parseOverrides(encoded))
    }

    @Test
    fun oneUnknownOptionValueResetsOnlyThatOption() {
        val custom = UiVariantOverrides(
            cardStyle = CardStyleOverride.BRUTAL,
            accentColor = AccentColorVariant.VIOLET,
            listDensity = ListDensityVariant.COMPACT,
            readerLayout = ReaderLayoutVariant.CENTERED,
            showHymnOfDay = true,
        )
        val encoded = VariantCodec.serializeOverrides(custom)
        // A newer version's values: a nullable option and one with a default.
        val newer = encoded
            .replace("\"cardStyle\":\"BRUTAL\"", "\"cardStyle\":\"FROM_THE_FUTURE\"")
            .replace("\"readerLayout\":\"CENTERED\"", "\"readerLayout\":\"FROM_THE_FUTURE\"")
        assertTrue(newer.contains("FROM_THE_FUTURE"))
        val parsed = VariantCodec.parseOverrides(newer)
        assertEquals(custom.copy(cardStyle = null, readerLayout = ReaderLayoutVariant.CARDED), parsed)
        // A null where an option is required takes its default too.
        val nulled = VariantCodec.parseOverrides(encoded.replace("\"listDensity\":\"COMPACT\"", "\"listDensity\":null"))
        assertEquals(custom.copy(listDensity = ListDensityVariant.BALANCED), nulled)
    }

    @Test
    fun hymnListLayoutIsOnePanelUntilChosen() {
        // Saved before the choice existed: the list stays one panel.
        val older = VariantCodec.parseOverrides("""{"listDensity":"COZY"}""")
        assertEquals(HymnListLayout.ONE_PANEL, older.hymnListLayout)
        assertEquals(ListDensityVariant.COZY, older.listDensity)

        val cards = UiVariantOverrides(hymnListLayout = HymnListLayout.SEPARATE_CARDS)
        assertTrue(cards.hasThemeCustomizations())
        assertEquals(cards, VariantCodec.parseOverrides(VariantCodec.serializeOverrides(cards)))
        val newer = VariantCodec.serializeOverrides(cards).replace("\"SEPARATE_CARDS\"", "\"FROM_THE_FUTURE\"")
        assertEquals(UiVariantOverrides(), VariantCodec.parseOverrides(newer))
    }

    @Test
    fun bookBarIsA48DpBarUntilChosen() {
        val older = VariantCodec.parseOverrides("""{"listDensity":"COZY"}""")
        assertEquals(BookBarStyle.BAR, older.bookBarStyle)
        assertEquals(BookBarHeight.REGULAR, older.bookBarHeight)
        assertEquals(48, BookBarHeight.REGULAR.heightDp)
        assertEquals(40, BookBarHeight.COMPACT.heightDp)

        val pills = UiVariantOverrides(bookBarStyle = BookBarStyle.PILLS, bookBarHeight = BookBarHeight.COMPACT)
        assertTrue(pills.hasThemeCustomizations())
        assertEquals(pills, VariantCodec.parseOverrides(VariantCodec.serializeOverrides(pills)))
    }

    @Test
    fun savedThemesSurviveOneUnknownOptionValue() {
        val themes = VariantCodec.addTheme(
            existing = emptyList(),
            name = "Choir",
            baseStyleName = "SOFT_CLAY",
            overrides = UiVariantOverrides(accentColor = AccentColorVariant.TEAL, dockStyle = DockStyleOverride.ICON_ONLY),
            id = "a",
        )
        val newer = VariantCodec.serializeSavedThemes(themes).replace("\"ICON_ONLY\"", "\"FROM_THE_FUTURE\"")
        val parsed = VariantCodec.parseSavedThemes(newer)
        assertEquals(1, parsed.size)
        assertEquals("Choir", parsed.single().name)
        assertEquals(AccentColorVariant.TEAL, parsed.single().overrides.accentColor)
        assertEquals(null, parsed.single().overrides.dockStyle)
    }

    @Test
    fun hymnOfDayIsOffByDefaultEvenWhenTheOldKeySaidOn() {
        assertFalse(UiVariantOverrides().showHymnOfDay)
        assertTrue(UiVariantOverrides().showContinueCard)
        // Overrides saved before D-40 stored the old default (true) under
        // the old key; it must not switch the card back on.
        val old = VariantCodec.parseOverrides("""{"showHymnOfDay":true,"showRecentlyViewed":false}""")
        assertFalse(old.showHymnOfDay)
        assertFalse(old.showContinueCard)
        val now = VariantCodec.parseOverrides("""{"hymnOfDayOnHome":true}""")
        assertTrue(now.showHymnOfDay)
    }

    @Test
    fun lyricsHeaderDefaultsToCompactAndOldOverridesStillParse() {
        assertEquals(LyricsHeaderStyle.COMPACT, UiVariantOverrides().lyricsHeaderStyle)
        // Saved before the lyrics header existed, with the title and
        // sol-fa styles the Customizer no longer offers.
        val old = VariantCodec.parseOverrides(
            """{"lyricsTitleStyle":"GRADIENT_BANNER","lyricsSolfaStyle":"LEFT_MONO_BAR","lyricsNumberStyle":"SWISS_MONO"}""",
        )
        assertEquals(LyricsHeaderStyle.COMPACT, old.lyricsHeaderStyle)
        assertEquals(LyricsTitleStyle.GRADIENT_BANNER, old.lyricsTitleStyle)
        assertEquals(LyricsNumberStyle.SWISS_MONO, old.lyricsNumberStyle)
        val classic = UiVariantOverrides(lyricsHeaderStyle = LyricsHeaderStyle.CLASSIC)
        assertEquals(classic, VariantCodec.parseOverrides(VariantCodec.serializeOverrides(classic)))
    }

    @Test
    fun verseAndChorusDefaultToInlineAndBandAndAreReadingChoices() {
        assertEquals(LyricsVerseStyle.INLINE, UiVariantOverrides().lyricsVerseStyle)
        assertEquals(LyricsChorusStyle.BAND, UiVariantOverrides().lyricsChorusStyle)
        // Saved before they existed: still the defaults.
        val old = VariantCodec.parseOverrides("""{"lyricsHeaderStyle":"CLASSIC"}""")
        assertEquals(LyricsVerseStyle.INLINE, old.lyricsVerseStyle)
        assertEquals(LyricsChorusStyle.BAND, old.lyricsChorusStyle)
        // The Indent chorus is no longer offered: saved, it reads as Band and keeps the rest.
        val indent = VariantCodec.parseOverrides("""{"lyricsVerseStyle":"DROP","lyricsChorusStyle":"INDENT"}""")
        assertEquals(LyricsChorusStyle.BAND, indent.lyricsChorusStyle)
        assertEquals(LyricsVerseStyle.DROP, indent.lyricsVerseStyle)
        val chosen = UiVariantOverrides(lyricsVerseStyle = LyricsVerseStyle.DROP, lyricsChorusStyle = LyricsChorusStyle.CARD)
        assertEquals(chosen, VariantCodec.parseOverrides(VariantCodec.serializeOverrides(chosen)))
        // Reading choices, not theme changes: they survive a preset pick.
        assertTrue(chosen.hasCustomizations())
        assertFalse(chosen.hasThemeCustomizations())
        assertEquals(chosen, chosen.copy(accentColor = AccentColorVariant.CORAL).readerChoicesOnly())
    }

    @Test
    fun aPresetThemeKeepsOnlyTheReadingChoices() {
        val custom = UiVariantOverrides(
            accentColor = AccentColorVariant.VIOLET,
            lyricsNumberStyle = LyricsNumberStyle.SOLID_ACCENT,
            lyricsHeaderStyle = LyricsHeaderStyle.COMFORTABLE,
        )
        assertEquals(
            UiVariantOverrides(lyricsHeaderStyle = LyricsHeaderStyle.COMFORTABLE),
            custom.readerChoicesOnly(),
        )
        assertFalse(UiVariantOverrides(accentColor = AccentColorVariant.TEAL).readerChoicesOnly().hasCustomizations())
    }

    @Test
    fun malformedJsonFallsBackSafely() {
        assertEquals(UiVariantOverrides(), VariantCodec.parseOverrides("{bad json"))
        assertEquals(emptyList<SavedCustomTheme>(), VariantCodec.parseSavedThemes("not-a-list"))
    }

    @Test
    fun savedThemesAddReplaceAndDelete() {
        val o1 = UiVariantOverrides(accentColor = AccentColorVariant.TEAL)
        val o2 = UiVariantOverrides(accentColor = AccentColorVariant.CORAL)

        var list = VariantCodec.addTheme(emptyList(), "Sunday Night", "SPATIAL_GLASS", o1, "id1")
        assertEquals(1, list.size)
        assertEquals("Sunday Night", list.first().name)

        // Same name replaces existing entry case-insensitively
        list = VariantCodec.addTheme(list, "sunday night", "LIQUID_GLASS", o2, "id2")
        assertEquals(1, list.size)
        assertEquals("id2", list.first().id)

        val encoded = VariantCodec.serializeSavedThemes(list)
        assertEquals(list, VariantCodec.parseSavedThemes(encoded))

        val afterDelete = VariantCodec.deleteTheme(list, "id2")
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun navButtonStyleIsAThemeChoiceThatOldSavesLackAndKeep() {
        assertEquals(NavButtonStyle.SOFT_DISC, UiVariantOverrides().navButtonStyle)
        // Saved before the option existed: today's look.
        assertEquals(NavButtonStyle.SOFT_DISC, VariantCodec.parseOverrides("""{"playButtonStyle":"NEON_VINYL"}""").navButtonStyle)
        val ring = UiVariantOverrides(navButtonStyle = NavButtonStyle.ACCENT_RING)
        assertTrue(ring.hasThemeCustomizations())
        assertEquals(ring, VariantCodec.parseOverrides(VariantCodec.serializeOverrides(ring)))
        assertEquals(NavButtonStyle.SOFT_DISC, ring.keptAcrossPresets().navButtonStyle)
    }

    @Test
    fun autoScrollButtonsAreMinusPlusUntilSkipIconsArePicked() {
        assertEquals(AutoScrollButtons.PLUS_MINUS, UiVariantOverrides().autoScrollButtons)
        // Saved before the option existed: − / + as before.
        assertEquals(AutoScrollButtons.PLUS_MINUS, VariantCodec.parseOverrides("""{"navButtonStyle":"GHOST"}""").autoScrollButtons)
        val skip = UiVariantOverrides(autoScrollButtons = AutoScrollButtons.SKIP)
        assertTrue(skip.hasCustomizations())
        assertEquals(skip, VariantCodec.parseOverrides(VariantCodec.serializeOverrides(skip)))
        assertEquals(listOf("− / +", "Skip icons"), AutoScrollButtons.entries.map { it.label })
    }
}
