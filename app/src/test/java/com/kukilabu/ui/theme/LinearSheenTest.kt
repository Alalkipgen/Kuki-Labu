package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.UiVariantOverrides
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Linear sheen border and aura glow follow the palette: Linear Dark
 * keeps its indigo exactly, Royal Gold and Sunset Ember draw theirs in
 * their own accent, and text over the aura still reads.
 */
class LinearSheenTest {
    private val ownSheen = listOf(UiStyle.ROYAL_GOLD_VELVET, UiStyle.SUNSET_EMBER)
    private val cards = listOf<CardStyleOverride?>(null) + CardStyleOverride.entries

    @Test fun linearDarkKeepsItsIndigoSheenAndAura() {
        val s = styleSpecFor(UiStyle.LINEAR_DARK)
        assertEquals(DecorColors.standard(isDark = true), s.decor)
        assertEquals(Color(0xFF0A0B0F), s.canvasBg)
    }

    @Test fun royalGoldAndSunsetSheenComesFromTheirPalette() {
        for (preset in ownSheen) {
            val s = styleSpecFor(preset)
            val card = s.cardBg.compositeOver(s.canvasBg)
            assertEquals(preset.name, DecorColors.standard(s.isDark).withPaletteSheen(card, s.colors.primary), s.decor)
            assertEquals(preset.name, s.colors.primary.copy(alpha = 0.4f), s.decor.sheenRim.first())
            // No indigo left in the border.
            val indigo = DecorColors.standard(s.isDark).sheenRim
            assertTrue(preset.name, s.decor.sheenRim.none { it in indigo })
            // The sides stay close to the card: a quiet edge, not a frame.
            for (stop in s.decor.sheenRim.drop(1)) {
                assertTrue("$preset $stop", contrastRatio(stop, card) < 1.6)
            }
        }
    }

    @Test fun royalGoldAuraGlowsGold() {
        val s = styleSpecFor(UiStyle.ROYAL_GOLD_VELVET)
        assertEquals(BackdropKind.LINEAR_AURA, s.backdropKind)
        assertEquals(s.colors.primary.copy(alpha = 0.25f), s.decor.auraGlow)
        assertFalse(s.decor.auraGlow == DecorColors.standard(s.isDark).auraGlow)
    }

    @Test fun liquidGlassCardStyleKeepsTheThemesAura() {
        for (preset in UiStyle.entries) {
            val base = styleSpecFor(preset)
            val s = base.applyVariantOverrides(UiVariantOverrides(cardStyle = CardStyleOverride.GLASS))
            if (s.backdropKind == base.backdropKind) {
                assertEquals(preset.name, base.decor.auraGlow, s.decor.auraGlow)
            }
        }
    }

    /** Body text keeps 7:1 and secondary text 4.5:1 where the aura is strongest. */
    @Test fun textReadsAtTheAurasPeak() {
        for (preset in UiStyle.entries) {
            for (card in cards) {
                val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(cardStyle = card))
                if (s.backdropKind != BackdropKind.LINEAR_AURA) continue
                val peak = s.decor.auraGlow.compositeOver(s.canvasBg)
                assertTrue("$preset / $card body", contrastRatio(s.colors.onBackground, peak) >= 7.0)
                assertTrue("$preset / $card body", contrastRatio(s.colors.onSurface, peak) >= 7.0)
                assertTrue("$preset / $card secondary", contrastRatio(s.colors.onSurfaceVariant, peak) >= 4.5)
            }
        }
    }
}
