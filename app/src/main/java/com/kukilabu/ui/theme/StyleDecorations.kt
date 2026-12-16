package com.kukilabu.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kukilabu.domain.UiVariantOverrides
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/** Returns the proper geometric shape for the active UI style (rounded, sharp, or cyber chamfered). */
fun styleCardShape(style: AppStyleSpec, radius: Dp = style.cardRadius): Shape =
    when (style.surfaceKind) {
        SurfaceKind.CYBER_CUT -> CutCornerShape(radius)
        else -> RoundedCornerShape(radius)
    }

/**
 * Rich, bespoke ambient canvas drawn behind the app content.
 * Marked as a HazeSource by the caller so Liquid Glass & Spatial Dark Glass
 * refract and blur the glowing ambient orbs in real time.
 */
@Composable
fun AmbientStyleBackdrop(
    style: AppStyleSpec,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(style.canvasBg),
    ) {
        when (style.backdropKind) {
            BackdropKind.LIQUID_MESH -> {
                val orbs = style.decor.meshOrbs
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Base airy sky-ice gradient
                    drawRect(
                        brush = Brush.verticalGradient(colors = style.decor.meshBase),
                    )
                    // Luminous floating orbs that shine & refract through Haze Liquid Glass cards
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orbs[0], orbs[0].copy(alpha = 0f)),
                            center = Offset(w * 0.14f, h * 0.08f),
                            radius = w * 0.65f,
                        ),
                        center = Offset(w * 0.14f, h * 0.08f),
                        radius = w * 0.65f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orbs[1], orbs[1].copy(alpha = 0f)),
                            center = Offset(w * 0.88f, h * 0.24f),
                            radius = w * 0.60f,
                        ),
                        center = Offset(w * 0.88f, h * 0.24f),
                        radius = w * 0.60f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orbs[2], orbs[2].copy(alpha = 0f)),
                            center = Offset(w * 0.20f, h * 0.62f),
                            radius = w * 0.58f,
                        ),
                        center = Offset(w * 0.20f, h * 0.62f),
                        radius = w * 0.58f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orbs[3], orbs[3].copy(alpha = 0f)),
                            center = Offset(w * 0.82f, h * 0.86f),
                            radius = w * 0.62f,
                        ),
                        center = Offset(w * 0.82f, h * 0.86f),
                        radius = w * 0.62f,
                    )
                }
            }

            BackdropKind.SPATIAL_AURORA -> {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(Color(0xFF040814))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xAA0284C7), Color(0x000284C7)),
                            center = Offset(w * 0.18f, h * 0.12f),
                            radius = w * 0.70f,
                        ),
                        center = Offset(w * 0.18f, h * 0.12f),
                        radius = w * 0.70f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x997C3AED), Color(0x007C3AED)),
                            center = Offset(w * 0.88f, h * 0.36f),
                            radius = w * 0.65f,
                        ),
                        center = Offset(w * 0.88f, h * 0.36f),
                        radius = w * 0.65f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x8006B6D4), Color(0x0006B6D4)),
                            center = Offset(w * 0.22f, h * 0.82f),
                            radius = w * 0.65f,
                        ),
                        center = Offset(w * 0.22f, h * 0.82f),
                        radius = w * 0.65f,
                    )
                }
            }

            BackdropKind.LINEAR_AURA -> {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    drawRect(style.canvasBg)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(style.decor.auraGlow, style.decor.auraGlow.copy(alpha = 0f)),
                            center = Offset(w * 0.5f, 0f),
                            radius = w * 0.95f,
                        ),
                        center = Offset(w * 0.5f, 0f),
                        radius = w * 0.95f,
                    )
                }
            }

            BackdropKind.SPOTIFY_WASH -> {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFF0E4F55),
                                0.28f to Color(0xFF122729),
                                0.55f to Color(0xFF121212),
                                1.0f to Color(0xFF121212),
                            ),
                        ),
                    )
                }
            }

            BackdropKind.SWISS_DOTS -> {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Color(0xFFF6F6F3))
                    val step = 16.dp.toPx()
                    val dotRadius = 1.dp.toPx()
                    val maxY = (size.height * 0.30f).coerceAtLeast(220.dp.toPx())
                    var y = step
                    while (y < maxY) {
                        var x = step
                        while (x < size.width) {
                            drawCircle(
                                color = Color(0x18111111),
                                radius = dotRadius,
                                center = Offset(x, y),
                            )
                            x += step
                        }
                        y += step
                    }
                }
            }

            BackdropKind.AMOLED_GLOW -> {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    drawRect(Color.Black)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x3300F5A0), Color(0x0000F5A0)),
                            center = Offset(w * 0.5f, 0f),
                            radius = w * 0.85f,
                        ),
                        center = Offset(w * 0.5f, 0f),
                        radius = w * 0.85f,
                    )
                }
            }

            BackdropKind.AURA_PASTEL -> {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFF5E9FF), Color(0xFFFFF1E6), Color(0xFFFDF2F8)),
                        ),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x88C084FC), Color(0x00C084FC)),
                            center = Offset(w * 0.15f, h * 0.12f),
                            radius = w * 0.65f,
                        ),
                        center = Offset(w * 0.15f, h * 0.12f),
                        radius = w * 0.65f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x80FDBA74), Color(0x00FDBA74)),
                            center = Offset(w * 0.85f, h * 0.40f),
                            radius = w * 0.62f,
                        ),
                        center = Offset(w * 0.85f, h * 0.40f),
                        radius = w * 0.62f,
                    )
                }
            }

            BackdropKind.SAKURA_GLASS -> {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFFFE4EC), Color(0xFFFFF1F5), Color(0xFFFCE7F3)),
                        ),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x88F472B6), Color(0x00F472B6)),
                            center = Offset(w * 0.82f, h * 0.10f),
                            radius = w * 0.65f,
                        ),
                        center = Offset(w * 0.82f, h * 0.10f),
                        radius = w * 0.65f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x70FB7185), Color(0x00FB7185)),
                            center = Offset(w * 0.18f, h * 0.72f),
                            radius = w * 0.62f,
                        ),
                        center = Offset(w * 0.18f, h * 0.72f),
                        radius = w * 0.62f,
                    )
                }
            }

            BackdropKind.EMBER_AURORA -> {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(Color(0xFF150E0C))
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x66EA580C), Color(0x00EA580C)),
                            center = Offset(w * 0.20f, h * 0.08f),
                            radius = w * 0.75f,
                        ),
                        center = Offset(w * 0.20f, h * 0.08f),
                        radius = w * 0.75f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x55E11D48), Color(0x00E11D48)),
                            center = Offset(w * 0.85f, h * 0.75f),
                            radius = w * 0.70f,
                        ),
                        center = Offset(w * 0.85f, h * 0.75f),
                        radius = w * 0.70f,
                    )
                }
            }

            BackdropKind.SYNTHWAVE_NEON -> {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRect(Color(0xFF0B0719))
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x77EC4899), Color(0x00EC4899)),
                            center = Offset(w * 0.82f, h * 0.14f),
                            radius = w * 0.68f,
                        ),
                        center = Offset(w * 0.82f, h * 0.14f),
                        radius = w * 0.68f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x6622D3EE), Color(0x0022D3EE)),
                            center = Offset(w * 0.16f, h * 0.78f),
                            radius = w * 0.68f,
                        ),
                        center = Offset(w * 0.16f, h * 0.78f),
                        radius = w * 0.68f,
                    )
                }
            }

            BackdropKind.CHROME_Y2K -> {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFDCE4EE), Color(0xFFF1F5F9), Color(0xFFD5DFEC)),
                        ),
                    )
                }
            }

            BackdropKind.SOLID -> Unit
        }
    }
}

/**
 * Applies real-time Haze 2.2.0 frosted glass blur + diagonal specular refraction border
 * when the active style is a Glass style, or clean dual-shadow Clay / Linear sheen / standard fills.
 */
@Composable
fun Modifier.applyGlassOrStyleSurface(
    style: AppStyleSpec,
    shape: Shape,
    hazeState: HazeState? = LocalHazeState.current,
    fillColor: Color = style.cardBg,
    borderWidth: Dp = style.cardBorderWidth,
    borderColor: Color = style.cardBorder,
    cornerRadiusForClay: Dp = style.cardRadius,
    // Glass paints a decorative light rim. A border with a job (a frame
    // the owner chose, a focus ring) is drawn in its own colour instead.
    solidBorder: Boolean = glassBorderIsChosen(LocalUiVariants.current, style, borderColor),
): Modifier {
    val glassBlurStyle = remember(style.style, style.glassTint, style.glassBlurRadius, style.canvasBg) {
        HazeBlurStyle {
            blurRadius(style.glassBlurRadius)
            noiseFactor(0.06f)
            backgroundColor(style.canvasBg)
            colorEffects(listOf(HazeColorEffect.tint(style.glassTint)))
            // Where the blur is off (Android 7–11) the surface shows this
            // solid frosted colour instead; most glass tints are clear and
            // would leave the surface see-through.
            fallbackColorEffect(HazeColorEffect.tint(style.glassFrostedColor()))
        }
    }

    val variant = LocalUiVariants.current
    val customBorder = cardFrameIsChosen(variant)

    return when (style.surfaceKind) {
        SurfaceKind.GLASS -> {
            val specularRim = Brush.linearGradient(colors = style.decor.specularRim)
            val sheen = Brush.verticalGradient(colors = style.decor.sheen)
            this
                .clip(shape)
                .then(
                    if (hazeState != null) {
                        Modifier.hazeBlur(
                            input = HazeInput.Sources(hazeState),
                            style = glassBlurStyle,
                        )
                    } else {
                        Modifier.background(fillColor)
                    },
                )
                .background(sheen)
                .then(
                    when {
                        borderWidth <= 0.dp || borderColor == Color.Transparent -> Modifier
                        solidBorder -> Modifier.border(borderWidth, borderColor, shape)
                        else -> Modifier.border(borderWidth, specularRim, shape)
                    },
                )
        }

        SurfaceKind.CLAY -> {
            // True 3D Dual-Shadow Claymorphism: bright top-left highlight + soft bottom-right shadow
            this
                .drawBehind {
                    val cr = CornerRadius(cornerRadiusForClay.toPx(), cornerRadiusForClay.toPx())
                    val offsetPx = 3.dp.toPx()
                    drawRoundRect(
                        color = clayHighlightColor(style.isDark),
                        topLeft = Offset(-offsetPx, -offsetPx),
                        size = size,
                        cornerRadius = cr,
                        style = Fill,
                    )
                    drawRoundRect(
                        color = clayShadowColor(style.isDark),
                        topLeft = Offset(offsetPx, offsetPx),
                        size = size,
                        cornerRadius = cr,
                        style = Fill,
                    )
                }
                .clip(shape)
                .background(fillColor)
                .then(if (borderWidth > 0.dp && borderColor != Color.Transparent) {
                    val defaultClayBorder = if (style.isDark) Color(0x33FFFFFF) else Color(0xCCFFFFFF)
                    Modifier.border(if (customBorder) borderWidth else 1.dp, if (customBorder) borderColor else defaultClayBorder, shape)
                } else Modifier)
        }

        SurfaceKind.LINEAR_SHEEN -> {
            val topSheenBorder = Brush.verticalGradient(
                colors = if (customBorder) listOf(borderColor.copy(alpha = borderColor.alpha * 0.65f), borderColor, borderColor.copy(alpha = borderColor.alpha * 0.7f))
                else listOf(linearSheenTop(style, variant)) + style.decor.sheenRim.drop(1),
            )
            this
                .clip(shape)
                .background(fillColor)
                .then(if (borderWidth > 0.dp && borderColor != Color.Transparent) Modifier.border(if (customBorder) borderWidth else 1.dp, topSheenBorder, shape) else Modifier)
        }

        SurfaceKind.CYBER_CUT -> {
            this
                .clip(shape)
                .background(fillColor)
                .then(if (borderWidth > 0.dp && borderColor != Color.Transparent) Modifier.border(borderWidth, borderColor, shape) else Modifier)
        }

        else -> {
            this
                .clip(shape)
                .background(fillColor)
                .then(if (borderWidth > 0.dp && borderColor != Color.Transparent) Modifier.border(borderWidth, borderColor, shape) else Modifier)
        }
    }
}

/**
 * Glass's frosted colour, the tint over the canvas: what the blur shows
 * behind the sheen, and the solid scrim glass paints where the blur is
 * off, so it looks and reads the same on every Android version.
 */
internal fun AppStyleSpec.glassFrostedColor(): Color = glassTint.compositeOver(canvasBg)

/**
 * What a glass surface shows: the frosted colour, then each stop of the
 * sheen over that. Neither the blur nor the scrim shows the surface's own
 * fill, so text on glass is measured against these colours.
 */
internal fun AppStyleSpec.frostedGlassColors(): List<Color> {
    val frosted = glassFrostedColor()
    return listOf(frosted) + decor.sheen.map { it.compositeOver(frosted) }
}

/**
 * The Glass Pill dock style on this theme. A glass theme keeps its own
 * tint; any other dock is tinted with its own nav colour (as opaque as
 * Liquid Glass's range allows), and each sheen stop is kept faint enough
 * that both tab colours still read at 4.5:1 on it.
 */
internal fun AppStyleSpec.glassPillDock(): AppStyleSpec {
    val tint = if (glassTint != Color.Transparent) glassTint else navBg.copy(alpha = navBg.alpha.coerceIn(GLASS_TINT_MIN, GLASS_TINT_MAX))
    val glass = copy(surfaceKind = SurfaceKind.GLASS, glassTint = tint)
    val frosted = glass.glassFrostedColor()
    // Bento's selected tab is drawn on its own gradient, not on the dock.
    val checkActive = surfaceKind != SurfaceKind.BENTO
    fun reads(dock: Color): Boolean {
        if (contrastRatio(navInactiveTint.compositeOver(dock), dock) < 4.5f) return false
        if (!checkActive) return true
        val pill = navActiveBg.compositeOver(dock)
        return contrastRatio(navActiveTint.compositeOver(pill), pill) >= 4.5f
    }
    val sheen = decor.sheen.map { stop -> fadeUntil(stop) { reads(it.compositeOver(frosted)) } }
    return glass.copy(decor = decor.copy(sheen = sheen))
}

/**
 * This glass spec with each glow of its mesh faded just enough that text
 * on glass still reads over it: with the blur on, glass shows the mesh
 * under its tint, so body text must keep 7:1 and secondary text 4.5:1 on
 * every colour the glass shows over every part of the mesh.
 */
internal fun AppStyleSpec.withReadableMesh(): AppStyleSpec {
    fun reads(under: Color) = copy(canvasBg = under).frostedGlassColors().all { glass ->
        contrastRatio(colors.onSurface.compositeOver(glass), glass) >= 7f &&
            contrastRatio(colors.onSurfaceVariant.compositeOver(glass), glass) >= 4.5f
    }
    val orbs = decor.meshOrbs.map { orb -> fadeUntil(orb) { glow -> decor.meshBase.all { reads(glow.compositeOver(it)) } } }
    return copy(decor = decor.copy(meshOrbs = orbs))
}

/** [color] made more transparent, one step at a time, until [ok] holds (or it is clear). */
private fun fadeUntil(color: Color, ok: (Color) -> Boolean): Color {
    var alpha = color.alpha
    while (alpha > 0f && !ok(color.copy(alpha = alpha))) alpha = (alpha - 1f / 255f).coerceAtLeast(0f)
    return color.copy(alpha = alpha)
}

/** The opacity range of Liquid Glass's tints, used when a tint is taken from a theme's own colour. */
internal const val GLASS_TINT_MIN = 0.47f
internal const val GLASS_TINT_MAX = 0.80f

/** The Hymn of the Day card's text and arrow colours. */
internal data class HeroInk(val title: Color, val subtitle: Color, val arrowBg: Color, val arrowTint: Color)

/** The hero's own colours, chosen for its gradient. */
internal fun AppStyleSpec.heroInk(): HeroInk = HeroInk(heroTitle, heroSubtitle, heroArrowBg, heroArrowTint)

/**
 * The hero's colours on frosted glass. The blur ignores the hero gradient
 * its colours were chosen for, so each keeps the hero's own colour while it
 * reads 4.5:1 on the frosted tint and every sheen stop, else it takes the
 * theme's text colours (the arrow: the accent button).
 */
internal fun AppStyleSpec.heroInkOnGlass(): HeroInk {
    val glass = frostedGlassColors()
    fun reads(fg: Color) = glass.all { contrastRatio(fg.compositeOver(it), it) >= 4.5f }
    val arrowReads = glass.all {
        val button = heroArrowBg.compositeOver(it)
        contrastRatio(heroArrowTint.compositeOver(button), button) >= 4.5f
    }
    return HeroInk(
        title = if (reads(heroTitle)) heroTitle else colors.onSurface,
        subtitle = listOf(heroSubtitle, colors.onSurfaceVariant).firstOrNull { reads(it) } ?: colors.onSurface,
        arrowBg = if (arrowReads) heroArrowBg else colors.primary,
        arrowTint = if (arrowReads) heroArrowTint else colors.onPrimary,
    )
}

/**
 * Clay and linear-sheen cards draw the preset's own rim until the owner
 * picks a card style or border weight. An accent alone changes colours,
 * not the frame.
 */
internal fun cardFrameIsChosen(variant: UiVariantOverrides): Boolean =
    variant.cardStyle != null || variant.cardBorderWeight != null

/** The linear-sheen rim's top light: the preset's indigo, or the chosen accent at the same strength. */
internal fun linearSheenTop(style: AppStyleSpec, variant: UiVariantOverrides): Color =
    if (variant.accentColor != null) style.colors.primary.copy(alpha = 0.4f) else style.decor.sheenRim.first()

/** A glass card border is the owner's chosen frame when they picked a border weight. */
internal fun glassBorderIsChosen(variant: UiVariantOverrides, style: AppStyleSpec, borderColor: Color): Boolean =
    variant.cardBorderWeight != null && borderColor == style.cardBorder

/** Cycling pastel colors for Bento Vibrant & Neo-Brutal Pop number tiles so lists feel dynamic. */
fun bentoTileColors(index: Int): Pair<Color, Color> = when (index % 4) {
    0 -> Color(0xFFFFE4E6) to Color(0xFFBE123C) // Coral Rose
    1 -> Color(0xFFEDE9FE) to Color(0xFF6D28D9) // Electric Violet
    2 -> Color(0xFFCCFBF1) to Color(0xFF0F766E) // Fresh Teal
    else -> Color(0xFFFEF3C7) to Color(0xFFB45309) // Warm Amber
}

fun brutalTileBg(index: Int): Color = when (index % 4) {
    0 -> Color(0xFFFFE500) // Acid Yellow
    1 -> Color(0xFF86EFAC) // Pop Mint
    2 -> Color(0xFFFF90E8) // Pop Pink
    else -> Color(0xFF7DD3FC) // Pop Sky
}
