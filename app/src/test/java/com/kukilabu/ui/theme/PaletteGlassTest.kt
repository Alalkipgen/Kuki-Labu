package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.DockStyleOverride
import com.kukilabu.domain.UiVariantOverrides
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Liquid Glass card style and the Glass Pill dock take the colours of
 * the theme they are used on, and text on them still reads.
 */
class PaletteGlassTest {
    private fun cardGlass(preset: UiStyle) =
        styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(cardStyle = CardStyleOverride.GLASS))

    private fun pillDock(preset: UiStyle) =
        styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(dockStyle = DockStyleOverride.GLASS_PILL)).glassPillDock()

    private val glassThemes = UiStyle.entries.filter { styleSpecFor(it).surfaceKind == SurfaceKind.GLASS }
    private val otherThemes = UiStyle.entries - glassThemes.toSet()

    private fun ratio(fg: Color, bg: Color) = contrastRatio(fg.compositeOver(bg), bg)

    @Test fun glassThemesKeepTheirGlassUnderTheCardStyle() {
        for (preset in glassThemes) {
            val base = styleSpecFor(preset)
            val s = cardGlass(preset)
            assertEquals(preset.name, base.glassTint, s.glassTint)
            assertEquals(preset.name, base.cardBg, s.cardBg)
            assertEquals(preset.name, base.decor, s.decor)
            assertEquals(preset.name, base.backdropKind, s.backdropKind)
        }
    }

    @Test fun cardStyleTintsGlassWithTheThemesOwnCardColour() {
        for (preset in otherThemes) {
            val base = styleSpecFor(preset)
            val s = cardGlass(preset)
            assertEquals(preset.name, base.cardBg.copy(alpha = s.glassTint.alpha), s.glassTint)
            assertTrue(preset.name, s.glassTint.alpha in GLASS_TINT_MIN..GLASS_TINT_MAX)
            if (base.backdropKind == BackdropKind.SOLID) assertEquals(preset.name, BackdropKind.LIQUID_MESH, s.backdropKind)
            // No Liquid Glass blue mesh, navy tint or sky border on other themes.
            assertNotEquals(preset.name, DecorColors.standard(s.isDark).meshOrbs, s.decor.meshOrbs)
            if (s.isDark) assertNotEquals(preset.name, Color(0x667DD3FC), s.cardBorder)
        }
    }

    /** With the blur on, the glass shows the backdrop under its tint; text must read over every part of the mesh. */
    @Test fun textReadsOnCardStyleGlassOverTheWholeMesh() {
        for (preset in otherThemes) {
            val s = cardGlass(preset)
            if (s.backdropKind != BackdropKind.LIQUID_MESH) continue
            val unders = s.decor.meshBase + s.decor.meshBase.flatMap { b -> s.decor.meshOrbs.map { it.compositeOver(b) } }
            for (under in unders) {
                for (glass in s.copy(canvasBg = under).frostedGlassColors()) {
                    assertTrue("$preset body %.2f".format(ratio(s.colors.onSurface, glass)), ratio(s.colors.onSurface, glass) >= 7f)
                    assertTrue("$preset secondary %.2f".format(ratio(s.colors.onSurfaceVariant, glass)), ratio(s.colors.onSurfaceVariant, glass) >= 4.5f)
                }
            }
        }
    }

    @Test fun glassPillDockTabsReadOnEveryTheme() {
        for (preset in UiStyle.entries) {
            val base = styleSpecFor(preset)
            val d = pillDock(preset)
            paintedSurface(d, d.navBg).forEachIndexed { i, dock ->
                assertTrue("$preset inactive tab on dock $i %.2f".format(ratio(d.navInactiveTint, dock)), ratio(d.navInactiveTint, dock) >= 4.5f)
                if (base.surfaceKind != SurfaceKind.BENTO) {
                    val pill = d.navActiveBg.compositeOver(dock)
                    assertTrue("$preset active tab on dock $i %.2f".format(ratio(d.navActiveTint, pill)), ratio(d.navActiveTint, pill) >= 4.5f)
                }
            }
        }
    }

    /** Bento's selected tab is its own gradient; on the Glass Pill dock its label still reads over every painted dock colour. */
    @Test fun bentoSelectedTabReadsOnTheGlassPillDock() {
        val bento = UiStyle.entries.filter { styleSpecFor(it).surfaceKind == SurfaceKind.BENTO }
        assertTrue(bento.isNotEmpty())
        for (preset in bento) for (accent in listOf<AccentColorVariant?>(null) + AccentColorVariant.entries) {
            val s = styleSpecFor(preset).applyVariantOverrides(
                UiVariantOverrides(accentColor = accent, dockStyle = DockStyleOverride.GLASS_PILL),
            )
            val d = s.glassPillDock()
            val (colors, label) = bentoActiveTab(s, customAccent = accent != null)
            paintedSurface(d, d.navBg).forEachIndexed { i, dock ->
                for (c in colors) {
                    val tab = c.compositeOver(dock)
                    assertTrue("$preset/$accent tab on dock $i %.2f".format(ratio(label, tab)), ratio(label, tab) >= 4.5f)
                }
            }
        }
    }

    @Test fun glassPillDockKeepsAThemesOwnGlassTint() {
        for (preset in UiStyle.entries) {
            val base = styleSpecFor(preset)
            val d = pillDock(preset)
            val expected = if (base.glassTint != Color.Transparent) base.glassTint else base.navBg.copy(alpha = d.glassTint.alpha)
            assertEquals(preset.name, expected, d.glassTint)
        }
        // Where the sheen already reads, it is left as it is.
        assertEquals(DecorColors.standard(false).sheen, pillDock(UiStyle.LIQUID_GLASS).decor.sheen)
    }
}
