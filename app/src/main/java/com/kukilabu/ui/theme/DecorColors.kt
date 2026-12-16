package com.kukilabu.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The fixed colours a theme's surfaces and decorations draw with besides
 * its palette: glass sheet and dialog fills and rims, the glass card rim,
 * the Linear sheen border, the collapsed title bar's line and shadow, and
 * the Liquid mesh backdrop. Every theme uses the standard light or dark
 * set for now. See docs/DESIGN.md.
 */
@Immutable
data class DecorColors(
    /** A bottom sheet's fill on glass. */
    val sheetBg: Color,
    /** A dialog's fill on glass. */
    val dialogBg: Color,
    /** A dialog's rim on glass, a diagonal gradient. */
    val dialogRim: List<Color>,
    /** A glass card's rim, a diagonal gradient. */
    val specularRim: List<Color>,
    /** The Linear sheen border, top to bottom, when no accent colour is picked. */
    val sheenRim: List<Color>,
    /** The line under the collapsed title bar. */
    val collapsedHairline: Color,
    /** The soft shadow under the collapsed title bar. */
    val collapsedShadow: Color,
    /** The Liquid mesh backdrop's base gradient, top to bottom. */
    val meshBase: List<Color>,
    /** The Liquid mesh backdrop's four glowing orbs, each fading to clear. */
    val meshOrbs: List<Color>,
) {
    companion object {
        /** The standard set for a light or dark palette. */
        fun standard(isDark: Boolean): DecorColors = if (isDark) StandardDark else StandardLight

        private val sheen = listOf(Color(0x66818CF8), Color(0xFF252938), Color(0xFF1A1D28))
        private val meshBase = listOf(Color(0xFFDCEBFF), Color(0xFFEAF3FF), Color(0xFFF3EBFF), Color(0xFFE3F4FF))
        private val meshOrbs = listOf(Color(0x9938BDF8), Color(0x88818CF8), Color(0x8022D3EE), Color(0x77C084FC))

        private val StandardLight = DecorColors(
            sheetBg = Color(0xFFF4F7FF),
            dialogBg = Color(0xF0F4F8FF),
            dialogRim = listOf(Color(0xFFFFFFFF), Color(0x88DBEAFE), Color(0xEEFFFFFF)),
            specularRim = listOf(Color(0xF5FFFFFF), Color(0x33FFFFFF), Color(0xAAFFFFFF)),
            sheenRim = sheen,
            collapsedHairline = Color(0x29465AAA),
            collapsedShadow = Color(0x1A14204F),
            meshBase = meshBase,
            meshOrbs = meshOrbs,
        )

        private val StandardDark = DecorColors(
            sheetBg = Color(0xFF0D1B35),
            dialogBg = Color(0xEB0D1B35),
            dialogRim = listOf(Color(0xCCBAE6FD), Color(0x447DD3FC), Color(0x88A855F7)),
            specularRim = listOf(Color(0xCCBAE6FD), Color(0x227DD3FC), Color(0x77A855F7)),
            sheenRim = sheen,
            collapsedHairline = Color.White.copy(alpha = 0.12f),
            collapsedShadow = Color.Black.copy(alpha = 0.30f),
            meshBase = meshBase,
            meshOrbs = meshOrbs,
        )
    }
}
