package com.kukilabu.ui.settings

import androidx.compose.ui.unit.dp
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.CardBorderWeight
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.CornerRadiusVariant
import com.kukilabu.domain.DockStyleOverride
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyVariantOverrides
import com.kukilabu.ui.theme.styleSpecFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Customizer's "Preset default · …" names what the preset draws, and the blur slider shows wherever glass blurs. */
class PresetDefaultsTest {

    @Test fun cardStyleNamesThePresetsOwnSurface() {
        assertEquals(CardStyleOverride.GLASS, PresetDefaults.cardStyle(styleSpecFor(UiStyle.LIQUID_GLASS)))
        assertEquals(CardStyleOverride.EDITORIAL_FLAT, PresetDefaults.cardStyle(styleSpecFor(UiStyle.NORDIC_ZEN)))
        assertEquals(CardStyleOverride.BRUTAL, PresetDefaults.cardStyle(styleSpecFor(UiStyle.NEO_BRUTAL)))
        assertNull(PresetDefaults.cardStyle(styleSpecFor(UiStyle.BENTO_VIBRANT)))
    }

    @Test fun aNamedCardStyleIsWhatThatOptionDraws() {
        for (preset in UiStyle.entries) {
            val spec = styleSpecFor(preset)
            val named = PresetDefaults.cardStyle(spec) ?: continue
            val chosen = spec.applyVariantOverrides(UiVariantOverrides(cardStyle = named))
            assertEquals("$preset", spec.surfaceKind, chosen.surfaceKind)
        }
    }

    @Test fun cornersAndBordersAreNamedOrGivenInDp() {
        for (preset in UiStyle.entries) {
            val spec = styleSpecFor(preset)
            PresetDefaults.cornerRadius(spec)?.let { assertEquals("$preset", it.radiusDp.dp, spec.cardRadius) }
            PresetDefaults.borderWeight(spec)?.let { weight ->
                if (weight != CardBorderWeight.NONE) assertEquals("$preset", weight.widthDp.dp, spec.cardBorderWidth)
            }
        }
        assertEquals(CornerRadiusVariant.SHARP, PresetDefaults.cornerRadius(styleSpecFor(UiStyle.LIQUID_GLASS).copy(cardRadius = 4.dp)))
        assertEquals(CardBorderWeight.NONE, PresetDefaults.borderWeight(styleSpecFor(UiStyle.LIQUID_GLASS).copy(cardBorderWidth = 0.dp)))
    }

    @Test fun sizesReadWithoutTrailingZeros() {
        assertEquals("16", PresetDefaults.formatDp(16.dp))
        assertEquals("1.25", PresetDefaults.formatDp(1.25.dp))
        assertEquals("0.75", PresetDefaults.formatDp(0.75.dp))
        assertEquals("1.35", PresetDefaults.formatDp(1.35.dp))
    }

    @Test fun dockIsNamedOnlyWhenDrawnInThatMaterial() {
        assertEquals(DockStyleOverride.GLASS_PILL, PresetDefaults.dockStyle(styleSpecFor(UiStyle.LIQUID_GLASS)))
        assertEquals(DockStyleOverride.FLAT_EDITORIAL, PresetDefaults.dockStyle(styleSpecFor(UiStyle.NORDIC_ZEN)))
        for (preset in UiStyle.entries) {
            val spec = styleSpecFor(preset)
            if (PresetDefaults.dockStyle(spec) == DockStyleOverride.GLASS_PILL) assertEquals(SurfaceKind.GLASS, spec.surfaceKind)
        }
    }

    @Test fun blurSliderShowsForGlassCardsOrTheGlassPillDock() {
        val flat = styleSpecFor(UiStyle.NORDIC_ZEN)
        assertFalse(glassBlurShows(flat, UiVariantOverrides()))
        val glassDock = UiVariantOverrides(dockStyle = DockStyleOverride.GLASS_PILL)
        assertTrue(glassBlurShows(flat.applyVariantOverrides(glassDock), glassDock))
        val glassCards = UiVariantOverrides(cardStyle = CardStyleOverride.GLASS)
        assertTrue(glassBlurShows(flat.applyVariantOverrides(glassCards), glassCards))
        assertTrue(glassBlurShows(styleSpecFor(UiStyle.LIQUID_GLASS), UiVariantOverrides()))
    }

    @Test fun classicCardIsNotCalledShadowFloat() {
        // The app draws no shadow under this card style.
        assertEquals("Classic Card", CardStyleOverride.STANDARD.label)
    }
}
