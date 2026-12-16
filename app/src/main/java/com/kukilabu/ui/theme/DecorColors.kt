package com.kukilabu.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp

/**
 * The fixed colours a theme's surfaces and decorations draw with besides
 * its palette: glass sheet and dialog fills and rims, the glass card rim
 * and sheen, the Linear sheen border and aura glow, the collapsed title
 * bar's line and shadow, and the Liquid mesh backdrop. Liquid Glass,
 * Spatial Glass and Linear Dark keep the standard set; other glass looks
 * take theirs from the palette ([fromPalette]), and so do Royal Gold's
 * and Sunset Ember's sheen and aura ([withPaletteSheen]). See
 * docs/DESIGN.md.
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
    /** The glass sheen, top to bottom, painted over the frosted fill. */
    val sheen: List<Color>,
    /** The Linear sheen border, top to bottom, when no accent colour is picked. */
    val sheenRim: List<Color>,
    /** The Linear aura's glow at the top of the screen, fading to clear. */
    val auraGlow: Color,
    /** The line under the collapsed title bar. */
    val collapsedHairline: Color,
    /** The soft shadow under the collapsed title bar. */
    val collapsedShadow: Color,
    /** The Liquid mesh backdrop's base gradient, top to bottom. */
    val meshBase: List<Color>,
    /** The Liquid mesh backdrop's four glowing orbs, each fading to clear. */
    val meshOrbs: List<Color>,
) {
    /**
     * This set with the Linear sheen border and aura in a palette's
     * colours: the border's top edge is the accent, faint, its sides and
     * bottom the card tinted a little toward the accent, and the aura
     * glows in the accent.
     */
    fun withPaletteSheen(card: Color, accent: Color): DecorColors = copy(
        sheenRim = listOf(accent.copy(alpha = 0.4f), lerp(card, accent, 0.15f), lerp(card, accent, 0.06f)),
        auraGlow = accent.copy(alpha = 0.25f),
    )

    companion object {
        /** The standard set for a light or dark palette. */
        fun standard(isDark: Boolean): DecorColors = if (isDark) StandardDark else StandardLight

        /**
         * Glass sheets, dialogs, rims and mesh in a palette's own colours,
         * built the way the standard set is: a light sheet is the canvas
         * lifted halfway to white, a dark one lifted a little; dialogs are
         * the sheet, nearly opaque; rims are white on light palettes and
         * the accent, lightened, on dark ones; the mesh is the canvas,
         * never darker on light palettes nor lighter on dark ones, with
         * accent glows (see [withReadableMesh] for how strong they may be).
         */
        fun fromPalette(isDark: Boolean, canvas: Color, accent: Color): DecorColors {
            val base = standard(isDark)
            val ground = canvas.copy(alpha = 1f)
            return if (isDark) {
                val sheet = lerp(ground, Color.White, 0.08f)
                val light = lerp(accent, Color.White, 0.6f).compositeOver(ground)
                base.copy(
                    sheetBg = sheet,
                    dialogBg = sheet.copy(alpha = 0.92f),
                    dialogRim = listOf(light.copy(alpha = 0.8f), accent.copy(alpha = 0.27f), accent.copy(alpha = 0.53f)),
                    specularRim = listOf(light.copy(alpha = 0.8f), accent.copy(alpha = 0.13f), accent.copy(alpha = 0.47f)),
                    meshBase = listOf(ground, lerp(ground, Color.Black, 0.15f), ground, lerp(ground, Color.Black, 0.1f)),
                    meshOrbs = listOf(
                        accent.copy(alpha = 0.35f),
                        lerp(accent, Color.White, 0.2f).copy(alpha = 0.25f),
                        accent.copy(alpha = 0.2f),
                        lerp(accent, ground, 0.3f).copy(alpha = 0.3f),
                    ),
                )
            } else {
                val sheet = lerp(ground, Color.White, 0.5f)
                base.copy(
                    sheetBg = sheet,
                    dialogBg = sheet.copy(alpha = 0.94f),
                    dialogRim = listOf(Color.White, lerp(accent, Color.White, 0.85f).copy(alpha = 0.53f), Color.White.copy(alpha = 0.93f)),
                    meshBase = listOf(
                        lerp(ground, Color.White, 0.3f),
                        lerp(ground, Color.White, 0.5f),
                        lerp(ground, Color.White, 0.15f),
                        ground,
                    ),
                    meshOrbs = listOf(
                        lerp(accent, Color.White, 0.35f).copy(alpha = 0.6f),
                        accent.copy(alpha = 0.4f),
                        lerp(accent, Color.White, 0.55f).copy(alpha = 0.5f),
                        lerp(accent, Color.White, 0.2f).copy(alpha = 0.35f),
                    ),
                )
            }
        }

        private val sheen = listOf(Color(0x66818CF8), Color(0xFF252938), Color(0xFF1A1D28))
        private val auraGlow = Color(0x405E6AD2)
        private val meshBase = listOf(Color(0xFFDCEBFF), Color(0xFFEAF3FF), Color(0xFFF3EBFF), Color(0xFFE3F4FF))
        private val meshOrbs = listOf(Color(0x9938BDF8), Color(0x88818CF8), Color(0x8022D3EE), Color(0x77C084FC))

        private val StandardLight = DecorColors(
            sheetBg = Color(0xFFF4F7FF),
            dialogBg = Color(0xF0F4F8FF),
            dialogRim = listOf(Color(0xFFFFFFFF), Color(0x88DBEAFE), Color(0xEEFFFFFF)),
            specularRim = listOf(Color(0xF5FFFFFF), Color(0x33FFFFFF), Color(0xAAFFFFFF)),
            sheen = listOf(Color(0x70FFFFFF), Color(0x20FFFFFF), Color(0x08FFFFFF)),
            sheenRim = sheen,
            auraGlow = auraGlow,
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
            sheen = listOf(Color(0x28FFFFFF), Color(0x08FFFFFF), Color(0x14000000)),
            sheenRim = sheen,
            auraGlow = auraGlow,
            collapsedHairline = Color.White.copy(alpha = 0.12f),
            collapsedShadow = Color.Black.copy(alpha = 0.30f),
            meshBase = meshBase,
            meshOrbs = meshOrbs,
        )
    }
}

/** This spec with glass sheets, dialogs and rims taken from its own palette. */
fun AppStyleSpec.withPaletteDecor(): AppStyleSpec =
    copy(decor = DecorColors.fromPalette(isDark, canvasBg, colors.primary))

/** This spec with the Linear sheen border and aura glow taken from its own palette. */
fun AppStyleSpec.withPaletteSheen(): AppStyleSpec =
    copy(decor = decor.withPaletteSheen(cardBg.compositeOver(canvasBg), colors.primary))
