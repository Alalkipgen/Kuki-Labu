package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.UiVariantOverrides
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The standard glass and decoration colours hold exactly the literals
 * the screens drew with before they had one source. The expected values
 * are a frozen copy of those literals; do not edit them to match a change.
 */
class DecorColorsTest {
    @Test fun standardLightSetIsTheOldLiterals() {
        val d = DecorColors.standard(isDark = false)
        assertEquals(Color(0xFFF4F7FF), d.sheetBg)
        assertEquals(Color(0xF0F4F8FF), d.dialogBg)
        assertEquals(listOf(Color(0xFFFFFFFF), Color(0x88DBEAFE), Color(0xEEFFFFFF)), d.dialogRim)
        assertEquals(listOf(Color(0xF5FFFFFF), Color(0x33FFFFFF), Color(0xAAFFFFFF)), d.specularRim)
        assertEquals(listOf(Color(0x70FFFFFF), Color(0x20FFFFFF), Color(0x08FFFFFF)), d.sheen)
        assertEquals(Color(0x29465AAA), d.collapsedHairline)
        assertEquals(Color(0x1A14204F), d.collapsedShadow)
    }

    @Test fun standardDarkSetIsTheOldLiterals() {
        val d = DecorColors.standard(isDark = true)
        assertEquals(Color(0xFF0D1B35), d.sheetBg)
        assertEquals(Color(0xEB0D1B35), d.dialogBg)
        assertEquals(listOf(Color(0xCCBAE6FD), Color(0x447DD3FC), Color(0x88A855F7)), d.dialogRim)
        assertEquals(listOf(Color(0xCCBAE6FD), Color(0x227DD3FC), Color(0x77A855F7)), d.specularRim)
        assertEquals(listOf(Color(0x28FFFFFF), Color(0x08FFFFFF), Color(0x14000000)), d.sheen)
        assertEquals(Color.White.copy(alpha = 0.12f), d.collapsedHairline)
        assertEquals(Color.Black.copy(alpha = 0.30f), d.collapsedShadow)
    }

    @Test fun sheenAuraAndMeshAreTheOldLiteralsInBothModes() {
        for (dark in listOf(false, true)) {
            val d = DecorColors.standard(dark)
            assertEquals(listOf(Color(0x66818CF8), Color(0xFF252938), Color(0xFF1A1D28)), d.sheenRim)
            assertEquals(Color(0x405E6AD2), d.auraGlow)
            assertEquals(Color(0x005E6AD2), d.auraGlow.copy(alpha = 0f))
            assertEquals(listOf(Color(0xFFDCEBFF), Color(0xFFEAF3FF), Color(0xFFF3EBFF), Color(0xFFE3F4FF)), d.meshBase)
            assertEquals(listOf(Color(0x9938BDF8), Color(0x88818CF8), Color(0x8022D3EE), Color(0x77C084FC)), d.meshOrbs)
            // Each orb fades to its clear end exactly as the old literal did.
            assertEquals(
                listOf(Color(0x0038BDF8), Color(0x00818CF8), Color(0x0022D3EE), Color(0x00C084FC)),
                d.meshOrbs.map { it.copy(alpha = 0f) },
            )
        }
    }

    /** Themes without glass of their own keep the standard set unless the Liquid Glass card style is picked. */
    @Test fun otherThemesUseTheStandardSet() {
        val ownPalette = setOf(UiStyle.IOS_AURA_PASTEL, UiStyle.SAKURA_BLUSH, UiStyle.ROYAL_GOLD_VELVET, UiStyle.SUNSET_EMBER)
        for (preset in UiStyle.entries - ownPalette) {
            for (card in listOf<CardStyleOverride?>(null) + (CardStyleOverride.entries - CardStyleOverride.GLASS)) {
                val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(cardStyle = card))
                assertEquals("$preset / $card", DecorColors.standard(s.isDark), s.decor)
            }
        }
    }
}
