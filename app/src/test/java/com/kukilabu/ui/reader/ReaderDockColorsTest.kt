package com.kukilabu.ui.reader

import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.LyricsPlayerDockStyle
import com.kukilabu.domain.NavButtonStyle
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.applyVariantOverrides
import com.kukilabu.ui.theme.contrastRatio
import com.kukilabu.ui.theme.styleSpecFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The lyrics page dock's own surfaces on every preset, accent and card
 * style: the Neo-Brutal dock is solid, and the side buttons (‹ n, n ›,
 * −10s, +10s) show an edge where their white fill meets a light dock,
 * and their icon reads in every Next / Previous style.
 */
class ReaderDockColorsTest {
    private fun everyTheme(): List<Pair<String, AppStyleSpec>> =
        UiStyle.entries.flatMap { preset ->
            (listOf<AccentColorVariant?>(null) + AccentColorVariant.entries).flatMap { accent ->
                (listOf<CardStyleOverride?>(null) + CardStyleOverride.entries).map { card ->
                    "$preset/$accent/$card" to styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(accentColor = accent, cardStyle = card))
                }
            }
        }

    @Test fun neoBrutalDockIsSolidEvenOnASeeThroughCard() {
        val themes = everyTheme()
        assertTrue("some card is see-through, so the test means something", themes.any { (_, s) -> s.cardBg.alpha < 1f })
        for ((name, s) in themes) {
            assertEquals("$name dock fill alpha", 1f, neoBrutalDockFill(s).alpha, 0.001f)
            assertEquals("$name dock measured as painted", listOf(neoBrutalDockFill(s)), readerDockBackdrops(s, LyricsPlayerDockStyle.NEO_BRUTAL))
        }
    }

    @Test fun sideButtonsShowOnEveryLightDock() {
        val failures = mutableListOf<String>()
        var lowest = Float.MAX_VALUE
        for ((name, s) in everyTheme()) for (dock in LyricsPlayerDockStyle.entries) {
            val backdrops = readerDockBackdrops(s, dock)
            val edge = neighbourEdge(s, backdrops)
            if (s.isDark) {
                assertNull("$name/$dock: a dark dock shows the fill itself", edge)
                continue
            }
            assertNotNull("$name/$dock: a light dock needs an edge", edge)
            for (b in backdrops) {
                val inside = neighbourFill(s).compositeOver(b)
                val painted = edge!!.compositeOver(inside)
                val ratio = minOf(contrastRatio(painted, b), contrastRatio(painted, inside))
                lowest = minOf(lowest, ratio)
                if (ratio < 3f) failures += "$name/$dock=%.2f".format(java.util.Locale.US, ratio)
            }
        }
        println("DOCK_SIDE_EDGE failures=${failures.size} lowest=%.2f".format(java.util.Locale.US, lowest))
        assertTrue("side button edge under 3:1: ${failures.take(20)}", failures.isEmpty())
    }

    @Test fun sideButtonEdgeIsTheLightestThatReads() {
        val lg = styleSpecFor(UiStyle.LIQUID_GLASS)
        val backdrops = readerDockBackdrops(lg, LyricsPlayerDockStyle.FLOATING_GLASS)
        val edge = neighbourEdge(lg, backdrops)!!
        // White on a white dock was 1.0:1, the button invisible.
        assertTrue(backdrops.any { contrastRatio(neighbourFill(lg).compositeOver(it), it) < 1.2f })
        assertTrue("edge is lighter than the full text colour", edge.alpha < 1f)
        val weaker = edge.copy(alpha = edge.alpha - 0.05f)
        assertTrue(
            "one step lighter misses 3:1 somewhere",
            backdrops.any { b ->
                val inside = neighbourFill(lg).compositeOver(b)
                val painted = weaker.compositeOver(inside)
                minOf(contrastRatio(painted, b), contrastRatio(painted, inside)) < 3f
            },
        )
    }

    @Test fun sideButtonIconsReadInEveryNavStyle() {
        val failures = mutableListOf<String>()
        var lowest = Float.MAX_VALUE
        for ((name, s) in everyTheme()) for (dock in LyricsPlayerDockStyle.entries) for (nav in NavButtonStyle.entries) {
            val backdrops = readerDockBackdrops(s, dock)
            val look = sideButtonLook(s, backdrops, nav, s.colors.primary, s.colors.onSurface)
            for (b in backdrops) {
                val inside = look.fill?.compositeOver(b) ?: b
                var ratio = contrastRatio(look.ink, inside)
                lowest = minOf(lowest, ratio)
                if (ratio < 3f) failures += "$name/$dock/$nav=%.2f".format(java.util.Locale.US, ratio)
            }
        }
        println("DOCK_NAV_ICON failures=${failures.size} lowest=%.2f".format(java.util.Locale.US, lowest))
        assertTrue("side button icon under 3:1: ${failures.take(20)}", failures.isEmpty())
    }

    @Test fun navStylesDrawWhatTheirNamesSay() {
        val s = styleSpecFor(UiStyle.LIQUID_GLASS)
        val backdrops = readerDockBackdrops(s, LyricsPlayerDockStyle.FLOATING_GLASS)
        val accent = s.colors.primary
        val ink = s.colors.onSurface
        assertEquals(listOf("Soft Disc", "Glyph", "Squircle", "Connected"), NavButtonStyle.entries.map { it.label })
        val soft = sideButtonLook(s, backdrops, NavButtonStyle.SOFT_DISC, accent, ink)
        assertEquals("Soft Disc is the dock as it was", neighbourFill(s), soft.fill)
        assertEquals(neighbourEdge(s, backdrops), soft.edge)
        val glyph = sideButtonLook(s, backdrops, NavButtonStyle.GHOST, accent, ink)
        assertNull(glyph.fill)
        assertNull(glyph.edge)
        assertTrue("Glyph draws the bare double triangles, larger", glyph.glyph && glyph.iconDp > soft.iconDp)
        assertEquals(ink, glyph.ink)
        // Squircle: a solid deep-navy squircle of the accent, the icon white on it.
        val squircle = sideButtonLook(s, backdrops, NavButtonStyle.TONAL_SQUIRCLE, accent, ink)
        assertEquals(16, squircle.cornerDp)
        assertEquals(squircleFill(accent), squircle.fill)
        assertEquals(1f, squircle.fill!!.alpha)
        assertEquals(androidx.compose.ui.graphics.Color.White, squircle.ink)
        assertTrue("navy, darker than the accent", squircle.fill!!.luminance() < accent.luminance())
        // A pale accent's squircle goes further toward navy, so its white icon still reads.
        val pale = androidx.compose.ui.graphics.Color(0xFFE0E7FF)
        val paleSquircle = sideButtonLook(s, backdrops, NavButtonStyle.TONAL_SQUIRCLE, pale, ink)
        assertEquals(androidx.compose.ui.graphics.Color.White, paleSquircle.ink)
        assertTrue(contrastRatio(paleSquircle.ink, paleSquircle.fill!!) >= 4.5f)
        // Connected: segments in the accent's tint joined to ▶; a pale accent gives way to the text colour.
        val connected = sideButtonLook(s, backdrops, NavButtonStyle.ACCENT_RING, accent, ink)
        assertTrue(connected.connected)
        assertEquals(accent.copy(alpha = NAV_TINT), connected.fill)
        assertEquals(CONNECTED_OUTER_DP, connected.cornerDp)
        val paleConnected = sideButtonLook(s, backdrops, NavButtonStyle.ACCENT_RING, pale, ink)
        assertEquals(ink, paleConnected.ink)
    }
}
