package com.kukilabu.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.kukilabu.data.prefs.UiStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Legacy Dynamic colour: a wallpaper palette of the other mode than the
 * style (dark on a light style, light on a dark one) brings its own
 * backdrop and glass, so text never sits on a ground of its own
 * lightness; a palette of the style's own mode keeps the style's
 * backdrop as before.
 */
class LegacyDynamicTest {
    // Wallpaper palettes shaped like Android's: a blue one in each mode.
    private val darkWallpaper = darkColorScheme(
        primary = Color(0xFFA8C7FA),
        background = Color(0xFF111318),
        onBackground = Color(0xFFE2E2E9),
        surface = Color(0xFF111318),
        onSurface = Color(0xFFE2E2E9),
        onSurfaceVariant = Color(0xFFC4C6D0),
        surfaceContainerLowest = Color(0xFF0C0E13),
        outlineVariant = Color(0xFF44474F),
    )
    private val lightWallpaper = lightColorScheme(
        primary = Color(0xFF415F91),
        background = Color(0xFFF9F9FF),
        onBackground = Color(0xFF191C20),
        surface = Color(0xFFF9F9FF),
        onSurface = Color(0xFF191C20),
        onSurfaceVariant = Color(0xFF44474F),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        outlineVariant = Color(0xFFC4C6D0),
    )

    private fun ratio(fg: Color, bg: Color) = contrastRatio(fg.compositeOver(bg), bg)

    @Test fun liquidGlassInADarkPaletteHasADarkMesh() {
        val s = styleSpecFor(UiStyle.LIQUID_GLASS).withDynamicColors(darkWallpaper, dark = true)
        assertTrue(s.isDark)
        assertEquals(BackdropKind.LIQUID_MESH, s.backdropKind)
        for (ground in s.decor.meshBase) {
            assertTrue("body text on the mesh $ground", ratio(s.colors.onBackground, ground) >= 7f)
            for (glow in s.decor.meshOrbs) {
                val under = glow.compositeOver(ground)
                for (glass in s.copy(canvasBg = under).frostedGlassColors()) {
                    assertTrue("glass text over $under", ratio(s.colors.onSurface, glass) >= 7f)
                    assertTrue("secondary glass text over $under", ratio(s.colors.onSurfaceVariant, glass) >= 4.5f)
                }
            }
        }
    }

    @Test fun everyStyleOfTheOtherModeDrawsItsBackdropFromThePalette() {
        for (preset in UiStyle.entries) {
            val base = styleSpecFor(preset)
            val wallpaper = if (base.isDark) lightWallpaper else darkWallpaper
            val s = base.withDynamicColors(wallpaper, dark = !base.isDark)
            assertTrue(
                "$preset keeps a backdrop in its own fixed colours",
                s.backdropKind in setOf(BackdropKind.LIQUID_MESH, BackdropKind.LINEAR_AURA, BackdropKind.SOLID),
            )
            assertEquals(preset.name, wallpaper.background, s.canvasBg)
            assertTrue("$preset text on its canvas", ratio(s.colors.onBackground, s.canvasBg) >= 7f)
            for (ground in s.decor.meshBase) {
                assertTrue("$preset text on its mesh", ratio(s.colors.onBackground, ground) >= 7f)
            }
            assertEquals(preset.name, DecorColors.fromPalette(s.isDark, wallpaper.background, wallpaper.primary).sheetBg, s.decor.sheetBg)
            if (s.surfaceKind == SurfaceKind.GLASS) {
                for (glass in s.frostedGlassColors()) {
                    assertTrue("$preset text on its glass", ratio(s.colors.onSurface, glass) >= 7f)
                }
            }
        }
    }

    @Test fun aPaletteOfTheStylesOwnModeKeepsItsBackdrop() {
        for (preset in UiStyle.entries) {
            val base = styleSpecFor(preset)
            val wallpaper = if (base.isDark) darkWallpaper else lightWallpaper
            val s = base.withDynamicColors(wallpaper, dark = base.isDark)
            assertEquals(preset.name, base.backdropKind, s.backdropKind)
            assertEquals(preset.name, DecorColors.standard(base.isDark), s.decor)
            assertEquals(preset.name, wallpaper, s.colors)
        }
    }
}
