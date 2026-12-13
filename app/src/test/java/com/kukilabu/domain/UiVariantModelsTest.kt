package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiVariantModelsTest {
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
}
