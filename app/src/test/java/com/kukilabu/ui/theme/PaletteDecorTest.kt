package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.UiVariantOverrides
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Glass sheets, dialogs and rims follow the theme's own palette: iOS Aura
 * and Sakura get theirs, the Liquid Glass card style takes the palette of
 * the theme it is applied to, and text on them still reads.
 */
class PaletteDecorTest {
    private val cards = listOf<CardStyleOverride?>(null) + CardStyleOverride.entries

    private fun distance(a: Color, b: Color) = abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue)

    @Test fun liquidAndSpatialKeepTheStandardSet() {
        for (preset in listOf(UiStyle.LIQUID_GLASS, UiStyle.SPATIAL_GLASS)) {
            for (card in cards) {
                val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(cardStyle = card))
                assertEquals("$preset / $card", DecorColors.standard(s.isDark), s.decor)
            }
        }
    }

    @Test fun iosAuraAndSakuraSheetsTakeTheirOwnTint() {
        for (preset in listOf(UiStyle.IOS_AURA_PASTEL, UiStyle.SAKURA_BLUSH)) {
            val s = styleSpecFor(preset)
            assertEquals(preset.name, DecorColors.fromPalette(s.isDark, s.canvasBg, s.colors.primary), s.decor)
            val standard = DecorColors.standard(s.isDark)
            // Closer to the theme's own canvas than the standard blue-white sheet is.
            assertTrue(preset.name, distance(s.decor.sheetBg, s.canvasBg) < distance(standard.sheetBg, s.canvasBg))
            assertNotEquals(preset.name, standard.dialogRim, s.decor.dialogRim)
        }
    }

    @Test fun liquidGlassCardStyleTakesThePaletteOfOtherThemes() {
        for (preset in UiStyle.entries) {
            val base = styleSpecFor(preset)
            if (base.surfaceKind == SurfaceKind.GLASS) continue
            val s = base.applyVariantOverrides(UiVariantOverrides(cardStyle = CardStyleOverride.GLASS))
            // The sheet comes from the canvas; rims from the accent as the card style resolves it.
            val palette = DecorColors.fromPalette(base.isDark, base.canvasBg, base.colors.primary)
            assertEquals(preset.name, palette.sheetBg, s.decor.sheetBg)
            assertEquals(preset.name, palette.dialogBg, s.decor.dialogBg)
            assertNotEquals(preset.name, DecorColors.standard(s.isDark).dialogRim, s.decor.dialogRim)
            if (s.isDark) {
                // No sky-blue rim on dark themes that are not blue.
                assertNotEquals(preset.name, Color(0xCCBAE6FD), s.decor.specularRim.first())
                assertNotEquals(preset.name, Color(0xFF0D1B35), s.decor.sheetBg)
            }
        }
    }

    /** Sheet and dialog text reads on every glass look; a dialog is checked over a black and a white scrim. */
    @Test fun textReadsOnGlassSheetsAndDialogs() {
        for (preset in UiStyle.entries) {
            for (card in listOf(null, CardStyleOverride.GLASS)) {
                val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(cardStyle = card))
                if (s.surfaceKind != SurfaceKind.GLASS) continue
                val sheet = s.decor.sheetBg.compositeOver(s.canvasBg)
                val where = "$preset / $card"
                assertTrue("$where sheet ${contrastRatio(s.colors.onSurface, sheet)}", contrastRatio(s.colors.onSurface, sheet) >= 4.5f)
                assertTrue("$where sheet muted ${contrastRatio(s.colors.onSurfaceVariant, sheet)}", contrastRatio(s.colors.onSurfaceVariant, sheet) >= 4.5f)
                for (under in listOf(Color.Black, Color.White)) {
                    val dialog = s.decor.dialogBg.compositeOver(under)
                    assertTrue("$where dialog ${contrastRatio(s.colors.onSurface, dialog)}", contrastRatio(s.colors.onSurface, dialog) >= 4.5f)
                }
            }
        }
    }
}
