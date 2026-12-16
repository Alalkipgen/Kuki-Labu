package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.kukilabu.domain.BadgeStyleOverride
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.DockStyleOverride
import com.kukilabu.domain.UiVariantOverrides

/**
 * Layer 2 resolver: applies user-customized [UiVariantOverrides] cleanly on top of any of
 * the 12 curated [AppStyleSpec] base presets without breaking dark/light contrast.
 */
fun AppStyleSpec.applyVariantOverrides(overrides: UiVariantOverrides): AppStyleSpec {
    var spec = this

    // Resolve the accent first: card, border and badge tokens may depend on it.
    val requestedAccent = overrides.accentColor?.let { Color(it.hexArgb) }
        ?: if (overrides.cardStyle != null) spec.colors.primary else null
    requestedAccent?.let { originalAccent ->
        val effectiveAccent = accessibleAccent(originalAccent, spec, overrides.cardStyle)
        // Preserve all preset tokens unless the user chose an accent or contrast requires a shade adjustment.
        if (overrides.accentColor != null || effectiveAccent != originalAccent) {
            val onAccent = bestForeground(effectiveAccent)
            val softContainer = softAccentContainer(effectiveAccent, spec.isDark)
            val softBorder = effectiveAccent.copy(alpha = if (spec.isDark) 0.45f else 0.30f)
            val adaptBrandHero = overrides.accentColor != null && isBrandColoredHero(spec)
            val resolvedHeroStart = if (adaptBrandHero) {
                effectiveAccent
            } else {
                spec.heroStart
            }
            val resolvedHeroEnd = if (adaptBrandHero) {
                lerp(effectiveAccent, if (onAccent == Color.White) Color.Black else Color.White, 0.22f)
            } else {
                spec.heroEnd
            }
            val resolvedHeroTitle = if (adaptBrandHero) onAccent else spec.heroTitle
            val heroStart = resolvedHeroStart.compositeOver(spec.canvasBg)
            val heroEnd = resolvedHeroEnd.compositeOver(spec.canvasBg)
            val heroSubtitle = accessibleAgainst(
                if (adaptBrandHero) lerp(resolvedHeroTitle, effectiveAccent, 0.14f) else effectiveAccent,
                heroStart,
                heroEnd,
                fallback = resolvedHeroTitle,
            )
            // Keep the hero action button visibly separated from the hero gradient with AA icon contrast.
            val heroArrowBg = if (!adaptBrandHero && contrastRatio(effectiveAccent, heroEnd) >= 1.8f) {
                effectiveAccent
            } else {
                val frosted = resolvedHeroTitle.copy(alpha = 0.20f)
                val frostedStart = frosted.compositeOver(heroStart)
                val frostedEnd = frosted.compositeOver(heroEnd)
                val frostedTint = bestForeground(frostedEnd)
                if (
                    contrastRatio(frostedTint, frostedStart) >= 4.5f &&
                    contrastRatio(frostedTint, frostedEnd) >= 4.5f
                ) {
                    frosted
                } else {
                    resolvedHeroTitle
                }
            }
            val heroArrowTint = bestForeground(heroArrowBg.compositeOver(heroEnd))
            val iconSurface = spec.iconButtonBg.compositeOver(spec.canvasBg)
            // Light presets draw icons in ink, or in their accent; an accent icon follows the new accent.
            val iconFollowsAccent = spec.isDark ||
                (spec.iconButtonTint == spec.colors.primary && !isInk(spec.colors.primary))
            val iconTint = if (iconFollowsAccent) {
                accessibleAgainst(effectiveAccent, iconSurface, iconSurface, fallback = spec.colors.onSurface)
            } else {
                spec.iconButtonTint
            }
            val navSurface = spec.navBg.compositeOver(spec.canvasBg)
            val navActiveSurface = softContainer.compositeOver(navSurface)
            val navActiveTint = accessibleAgainst(effectiveAccent, navActiveSurface, navSurface, fallback = spec.colors.onSurface)
            val projectedCard = prospectiveCardFill(effectiveAccent, spec, overrides.cardStyle).compositeOver(spec.canvasBg)
            val badgeSurface = if (spec.badgeBg == Color.Transparent) projectedCard else softContainer.compositeOver(projectedCard)
            val badgeText = accessibleAgainst(effectiveAccent, badgeSurface, projectedCard, fallback = spec.colors.onSurface)
            val onPrimaryContainer = accessibleAgainst(
                if (spec.isDark) Color.White else effectiveAccent,
                softContainer.compositeOver(projectedCard),
                softContainer.compositeOver(spec.canvasBg),
                fallback = spec.colors.onSurface,
            )
            // A chosen accent also takes over the preset's companion hue and chorus tint.
            val chosen = overrides.accentColor != null
            spec = spec.copy(
                colors = spec.colors.copy(
                    primary = effectiveAccent,
                    onPrimary = onAccent,
                    primaryContainer = softContainer,
                    onPrimaryContainer = onPrimaryContainer,
                    secondary = if (chosen) accentCompanion(effectiveAccent, onAccent) else spec.colors.secondary,
                    surfaceTint = effectiveAccent,
                    inversePrimary = accessibleAgainst(
                        effectiveAccent,
                        spec.colors.inverseSurface,
                        spec.colors.inverseSurface,
                        fallback = spec.colors.inverseOnSurface,
                    ),
                ),
                chorusBg = if (chosen) accentChorusFill(effectiveAccent, spec, overrides.cardStyle) else spec.chorusBg,
                pillActiveBg = effectiveAccent,
                pillActiveText = onAccent,
                heroStart = resolvedHeroStart,
                heroEnd = resolvedHeroEnd,
                heroTitle = resolvedHeroTitle,
                heroArrowBg = heroArrowBg,
                heroArrowTint = heroArrowTint,
                heroSubtitle = heroSubtitle,
                badgeBg = if (spec.badgeBg == Color.Transparent) Color.Transparent else softContainer,
                badgeText = badgeText,
                badgeBorder = if (spec.badgeBorder != null) softBorder else null,
                navActiveBg = softContainer,
                navActiveTint = navActiveTint,
                chorusBarStart = effectiveAccent,
                chorusBarEnd = effectiveAccent.copy(alpha = 0.72f),
                chorusBorder = softBorder,
                iconButtonTint = iconTint,
            )
        }
    }

    // 1. Card surface engine override
    overrides.cardStyle?.let { cardOverride ->
        spec = when (cardOverride) {
            // Glass themes keep their own glass.
            CardStyleOverride.GLASS -> if (spec.surfaceKind == SurfaceKind.GLASS) {
                spec.copy(cardBorderWidth = 1.25.dp, brutalShadow = null)
            } else {
                // Other themes get glass in their own colours: tinted with their card colour,
                // over their own canvas with soft accent glows where it was plain. A backdrop
                // the theme keeps keeps its own aura glow.
                spec.copy(
                    surfaceKind = SurfaceKind.GLASS,
                    cardBg = if (spec.isDark) spec.cardBg.copy(alpha = 0.4f) else Color(0x88FFFFFF),
                    cardBorder = if (spec.isDark) spec.colors.primary.copy(alpha = 0.4f) else Color(0xE6FFFFFF),
                    cardBorderWidth = 1.25.dp,
                    brutalShadow = null,
                    glassTint = spec.cardBg.copy(alpha = spec.cardBg.alpha.coerceIn(GLASS_TINT_MIN, GLASS_TINT_MAX)),
                    decor = DecorColors.fromPalette(spec.isDark, spec.canvasBg, spec.colors.primary)
                        .copy(auraGlow = spec.decor.auraGlow),
                    backdropKind = if (spec.backdropKind == BackdropKind.SOLID) BackdropKind.LIQUID_MESH else spec.backdropKind,
                ).withReadableMesh()
            }
            CardStyleOverride.CLAY -> spec.copy(
                surfaceKind = SurfaceKind.CLAY,
                cardBg = if (spec.isDark) Color(0xFF1A2233) else Color(0xFFEFF4FA),
                cardBorder = if (spec.isDark) Color(0x33FFFFFF) else Color(0xCCFFFFFF),
                cardBorderWidth = 1.dp,
                brutalShadow = null,
            )
            CardStyleOverride.BRUTAL -> spec.copy(
                surfaceKind = SurfaceKind.BRUTAL,
                cardBg = if (spec.isDark) Color(0xFF18181B) else Color.White,
                cardBorder = if (spec.isDark) spec.colors.primary else Color(0xFF111111),
                cardBorderWidth = 2.25.dp,
                brutalShadow = if (spec.isDark) spec.colors.primary.copy(alpha = 0.75f) else Color(0xFF111111),
            )
            CardStyleOverride.GRADIENT_GLOW -> spec.copy(
                surfaceKind = SurfaceKind.LINEAR_SHEEN,
                cardBg = if (spec.isDark) spec.colors.primary.copy(alpha = 0.16f) else spec.colors.primary.copy(alpha = 0.08f),
                cardBorder = spec.colors.primary.copy(alpha = if (spec.isDark) 0.55f else 0.35f),
                cardBorderWidth = 1.35.dp,
                brutalShadow = null,
                cardRadius = 20.dp,
            )
            CardStyleOverride.EDITORIAL_FLAT -> spec.copy(
                surfaceKind = SurfaceKind.EDITORIAL_FLAT,
                cardBg = spec.canvasBg,
                cardBorder = if (spec.isDark) Color(0xFF2B303A) else Color(0xFFD8D0C4),
                cardBorderWidth = 0.75.dp,
                brutalShadow = null,
            )
            CardStyleOverride.STANDARD -> spec.copy(
                surfaceKind = SurfaceKind.STANDARD,
                cardBg = if (spec.isDark) spec.colors.surfaceContainer else Color.White,
                cardBorder = spec.colors.outlineVariant,
                cardBorderWidth = 1.dp,
                brutalShadow = null,
            )
            CardStyleOverride.CYBER_CUT -> spec.copy(
                surfaceKind = SurfaceKind.CYBER_CUT,
                cardBg = if (spec.isDark) Color(0xFF0A1210) else Color(0xFFF6FBF9),
                cardBorder = spec.colors.primary.copy(alpha = 0.65f),
                cardBorderWidth = 1.25.dp,
                brutalShadow = null,
            )
        }
    }

    // Keep secondary labels and shared badges readable when a chosen card changes the surface brightness.
    if (overrides.cardStyle != null) {
        val canvas = spec.canvasBg
        val card = spec.cardBg.compositeOver(canvas)
        val secondary = spec.colors.onSurfaceVariant
        if (contrastRatio(secondary, canvas) < 4.5f || contrastRatio(secondary, card) < 4.5f) {
            val toward = if (canvas.luminance() < 0.35f) Color.White else Color.Black
            val corrected = (0..100).asSequence().map { lerp(secondary, toward, it / 100f) }
                .firstOrNull { contrastRatio(it, canvas) >= 4.5f && contrastRatio(it, card) >= 4.5f } ?: toward
            spec = spec.copy(colors = spec.colors.copy(onSurfaceVariant = corrected))
        }
        val badgeSurface = spec.badgeBg.compositeOver(card)
        if (contrastRatio(spec.badgeText, badgeSurface) < 4.5f) {
            spec = spec.copy(
                badgeText = accessibleAgainst(spec.badgeText, badgeSurface, badgeSurface, fallback = spec.colors.onSurface),
            )
        }
    }

    // 1b. Card border thickness override. A frame the owner chose must be
    // seen, so its colour reads at the non-text contrast floor on the
    // canvas and on the card (a preset's own border is often decorative).
    overrides.cardBorderWeight?.let { bw ->
        spec = spec.copy(
            cardBorderWidth = bw.widthDp.dp,
            cardBorder = if (bw.widthDp == 0f) {
                Color.Transparent
            } else {
                spec.visibleBoundaryColor(
                    preferred = spec.cardBorder.takeIf { it.alpha > 0f } ?: spec.colors.outlineVariant,
                )
            },
        )
    }

    // 2. Corner radius override
    overrides.cornerRadius?.let { corner ->
        val r = corner.radiusDp.dp
        spec = spec.copy(
            cardRadius = r,
            heroRadius = (corner.radiusDp + 2).dp,
            badgeRadius = (corner.radiusDp / 2).coerceAtLeast(3).dp,
        )
    }

    // 3. Glass blur intensity override
    overrides.glassBlurDp?.let { blur ->
        spec = spec.copy(glassBlurRadius = blur.coerceIn(8, 32).dp)
    }

    // Number badge overrides do not rewrite the shared value-pill tokens.
    overrides.badgeStyle?.let { spec = spec.copy(numberBadgeOverride = it) }

    // 6. Dock style override
    overrides.dockStyle?.let { dockOverride ->
        spec = when (dockOverride) {
            DockStyleOverride.GLASS_PILL -> spec.copy(dockKind = DockKind.GLASS_PILL)
            DockStyleOverride.STANDARD_PILL -> spec.copy(dockKind = DockKind.STANDARD_PILL)
            DockStyleOverride.FLAT_EDITORIAL -> spec.copy(dockKind = DockKind.FLAT_EDITORIAL)
            DockStyleOverride.ICON_ONLY -> spec
        }
    }

    return spec
}

private fun softAccentContainer(accent: Color, isDark: Boolean): Color =
    if (isDark) accent.copy(alpha = 0.22f) else accent.copy(alpha = 0.14f)

/** A near-grey colour: a preset whose accent is its ink (black, brown-black) rather than a hue. */
private fun isInk(color: Color): Boolean =
    maxOf(color.red, color.green, color.blue) - minOf(color.red, color.green, color.blue) < 0.1f

/** The accent's companion for two-tone fills (the capsule slider): a deeper or lighter shade of it. */
private fun accentCompanion(accent: Color, onAccent: Color): Color =
    lerp(accent, if (onAccent == Color.White) Color.Black else Color.White, 0.22f)

/**
 * The chorus band in the chosen accent: the accent's soft tint over the
 * card, made fainter only if body text (7:1) or the accent itself (4.5:1)
 * would stop reading on it, on the page (the lyrics) or on a card (a
 * chosen Customizer tile).
 */
private fun accentChorusFill(accent: Color, spec: AppStyleSpec, override: CardStyleOverride?): Color {
    val card = prospectiveCardFill(accent, spec, override)
    val backdrops = listOf(spec.canvasBg, card.compositeOver(spec.canvasBg))
    fun reads(fill: Color) = backdrops.all { backdrop ->
        val surface = fill.compositeOver(backdrop)
        contrastRatio(spec.colors.onSurface, surface) >= 7f && contrastRatio(accent, surface) >= 4.5f
    }
    var alpha = softAccentContainer(accent, spec.isDark).alpha
    while (alpha > 0f) {
        val fill = accent.copy(alpha = alpha).compositeOver(card)
        if (reads(fill)) return fill
        alpha -= 0.02f
    }
    return card
}

/**
 * Bento's selected tab: the preset's gradient with a white label while that
 * label reads 4.5:1 on it, otherwise the accent's own gradient and label.
 * Returns the gradient's colours and the label colour.
 */
internal fun bentoActiveTab(style: AppStyleSpec, customAccent: Boolean): Pair<List<Color>, Color> {
    val dock = style.navBg.compositeOver(style.canvasBg)
    val preset = listOf(style.navActiveTint, style.heroEnd)
    if (!customAccent && preset.all { contrastRatio(Color.White, it.compositeOver(dock)) >= 4.5f }) {
        return preset to Color.White
    }
    val endShade = lerp(
        style.pillActiveBg,
        if (style.pillActiveText == Color.White) Color.Black else Color.White,
        0.12f,
    )
    return listOf(style.pillActiveBg, endShade) to style.pillActiveText
}

private fun bestForeground(background: Color): Color =
    if (contrastRatio(Color.Black, background) >= contrastRatio(Color.White, background)) Color.Black else Color.White

private fun prospectiveCardFill(candidate: Color, spec: AppStyleSpec, override: CardStyleOverride?): Color =
    when (override) {
        CardStyleOverride.GLASS -> if (spec.isDark) Color(0x66122242) else Color(0x88FFFFFF)
        CardStyleOverride.CLAY -> if (spec.isDark) Color(0xFF1A2233) else Color(0xFFEFF4FA)
        CardStyleOverride.BRUTAL -> if (spec.isDark) Color(0xFF18181B) else Color.White
        CardStyleOverride.GRADIENT_GLOW -> candidate.copy(alpha = if (spec.isDark) 0.16f else 0.08f)
        CardStyleOverride.EDITORIAL_FLAT -> spec.canvasBg
        CardStyleOverride.STANDARD -> if (spec.isDark) spec.colors.surfaceContainer else Color.White
        CardStyleOverride.CYBER_CUT -> if (spec.isDark) Color(0xFF0A1210) else Color(0xFFF6FBF9)
        null -> spec.cardBg
    }

/** Adjust [preferred] toward light or dark until it hits [minRatio] on both [surfaceA] and [surfaceB]. */
internal fun accessibleAgainst(
    preferred: Color,
    surfaceA: Color,
    surfaceB: Color,
    fallback: Color,
    minRatio: Float = 4.5f,
): Color {
    if (contrastRatio(preferred, surfaceA) >= minRatio && contrastRatio(preferred, surfaceB) >= minRatio) {
        return preferred
    }
    val avgLum = (surfaceA.luminance() + surfaceB.luminance()) / 2f
    val primaryDir = if (avgLum < 0.35f) Color.White else Color.Black
    val altDir = if (primaryDir == Color.White) Color.Black else Color.White
    for (toward in listOf(primaryDir, altDir)) {
        for (step in 1..100) {
            val candidate = lerp(preferred, toward, step / 100f)
            if (contrastRatio(candidate, surfaceA) >= minRatio && contrastRatio(candidate, surfaceB) >= minRatio) {
                return candidate
            }
        }
    }
    if (contrastRatio(fallback, surfaceA) >= minRatio && contrastRatio(fallback, surfaceB) >= minRatio) {
        return fallback
    }
    val whiteMin = minOf(contrastRatio(Color.White, surfaceA), contrastRatio(Color.White, surfaceB))
    val blackMin = minOf(contrastRatio(Color.Black, surfaceA), contrastRatio(Color.Black, surfaceB))
    return if (blackMin >= whiteMin) Color.Black else Color.White
}

/** Keep the selected hue and adjust only as much as needed to read against the base surfaces and soft containers. */
internal fun accessibleAccent(accent: Color, spec: AppStyleSpec, override: CardStyleOverride? = null): Color {
    val canvas = spec.canvasBg
    val navSurface = spec.navBg.compositeOver(canvas)
    val chorusSurface = spec.chorusBg.compositeOver(canvas)
    val toward = if (canvas.luminance() < 0.35f) Color.White else Color.Black
    for (step in 0..100) {
        val candidate = if (step == 0) accent else lerp(accent, toward, step / 100f)
        // Some card fills depend on the accent itself, so evaluate the prospective fill at each step.
        val fill = prospectiveCardFill(candidate, spec, override)
        val card = fill.compositeOver(canvas)
        val soft = softAccentContainer(candidate, spec.isDark)
        val softCard = soft.compositeOver(card)
        val softNav = soft.compositeOver(navSurface)
        if (
            contrastRatio(candidate, canvas) >= 4.5f &&
            contrastRatio(candidate, card) >= 4.5f &&
            contrastRatio(candidate, softCard) >= 4.5f &&
            contrastRatio(candidate, softNav) >= 4.5f &&
            contrastRatio(candidate, chorusSurface) >= 4.5f
        ) return candidate
    }
    // Fallback: relax chorus/nav if a preset has an unusual surface, still guaranteeing canvas + card + softCard.
    for (step in 0..100) {
        val candidate = if (step == 0) accent else lerp(accent, toward, step / 100f)
        val card = prospectiveCardFill(candidate, spec, override).compositeOver(canvas)
        val softCard = softAccentContainer(candidate, spec.isDark).compositeOver(card)
        if (
            contrastRatio(candidate, canvas) >= 4.5f &&
            contrastRatio(candidate, card) >= 4.5f &&
            contrastRatio(candidate, softCard) >= 4.5f
        ) return candidate
    }
    return toward
}

internal fun contrastRatio(a: Color, b: Color): Float {
    val x = a.luminance()
    val y = b.luminance()
    return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
}

/** WCAG non-text contrast floor for a border or ring that has to be seen. */
internal const val BOUNDARY_CONTRAST = 3f

/** What a card can show behind its border: its fill, and on glass also the frosted tint a blurred card paints. */
internal fun AppStyleSpec.cardFills(): List<Color> =
    if (surfaceKind == SurfaceKind.GLASS) listOf(cardBg, glassTint) else listOf(cardBg)

/**
 * A border or ring colour that reads at [minRatio] against the canvas and
 * against each of [fills] (every fill sits on the canvas; the stroke is drawn
 * on the fill). [preferred] is kept when it already reads; otherwise it moves
 * toward the theme's ink only as far as needed, so the preset's hue survives.
 */
internal fun AppStyleSpec.visibleBoundaryColor(
    preferred: Color = cardBorder,
    fills: List<Color> = cardFills(),
    minRatio: Float = BOUNDARY_CONTRAST,
): Color {
    val canvas = canvasBg
    val surfaces = fills.map { it.compositeOver(canvas) }
    fun reads(color: Color): Boolean = surfaces.all { surface ->
        val stroke = color.compositeOver(surface)
        contrastRatio(stroke, surface) >= minRatio && contrastRatio(stroke, canvas) >= minRatio
    }
    if (reads(preferred)) return preferred
    val ink = colors.onSurface.compositeOver(canvas)
    val start = preferred.compositeOver(surfaces.first())
    for (step in 1..100) {
        val candidate = lerp(start, ink, step / 100f)
        if (reads(candidate)) return candidate
    }
    return ink
}

/**
 * An unselected option tile's outline in the Customizer. The tile is filled
 * like a card and sits on a card (on glass, one showing its frosted tint),
 * so the outline has to read on both, even when the chosen border weight
 * is Borderless.
 */
internal fun AppStyleSpec.optionTileBorder(): Color {
    val cards = cardFills().map { it.compositeOver(canvasBg) }
    return visibleBoundaryColor(fills = cardFills() + cards.map { cardBg.compositeOver(it) })
}

/** Resolve number-badge tokens only at the hymn-number rendering site. */
fun AppStyleSpec.numberBadgeStyle(): AppStyleSpec {
    val base = this
    val badgeOverride = numberBadgeOverride ?: return this
    val card = base.cardBg.compositeOver(base.canvasBg)
    val resolved = when (badgeOverride) {
        BadgeStyleOverride.PILL_FILLED -> base.copy(
            badgeKind = BadgeKind.PILL_FILLED,
            badgeMonospace = false,
            badgeBg = if (base.badgeBg == Color.Transparent) {
                base.colors.primary.copy(alpha = if (base.isDark) 0.22f else 0.14f)
            } else {
                base.badgeBg
            },
            badgeRadius = 12.dp,
        )
        BadgeStyleOverride.OUTLINE_RING -> base.copy(
            badgeKind = BadgeKind.OUTLINE_RING,
            badgeMonospace = false,
            badgeBg = Color.Transparent,
            badgeBorder = base.colors.primary,
        )
        BadgeStyleOverride.MONOSPACE_TAG -> base.copy(
            badgeKind = BadgeKind.MONOSPACE_TAG,
            badgeMonospace = true,
            badgeBg = if (base.badgeBg == Color.Transparent) {
                base.colors.primary.copy(alpha = if (base.isDark) 0.20f else 0.12f)
            } else {
                base.badgeBg
            },
            badgeBorder = base.colors.primary.copy(alpha = 0.45f),
            badgeRadius = 6.dp,
        )
        BadgeStyleOverride.TYPO_ONLY -> base.copy(
            badgeKind = BadgeKind.TYPO_ONLY,
            badgeMonospace = false,
            badgeBg = Color.Transparent,
            badgeBorder = null,
        )
    }
    val effectiveBg = resolved.badgeBg.compositeOver(card)
    val safeText = if (contrastRatio(resolved.badgeText, effectiveBg) >= 4.5f) {
        resolved.badgeText
    } else {
        accessibleAgainst(base.colors.primary, effectiveBg, effectiveBg, fallback = base.colors.onSurface)
    }
    return if (safeText == resolved.badgeText) resolved else resolved.copy(badgeText = safeText)
}

/**
 * True for presets whose Daily Hymn hero card uses a saturated brand-colored gradient
 * (white text on an opaque colored fill rather than a neutral dark/light card surface).
 */
private fun isBrandColoredHero(spec: AppStyleSpec): Boolean {
    if (spec.heroTitle != Color.White || spec.heroStart.alpha < 0.99f || spec.heroEnd.alpha < 0.99f) return false
    val maxChannel = maxOf(spec.heroStart.red, spec.heroStart.green, spec.heroStart.blue)
    val minChannel = minOf(spec.heroStart.red, spec.heroStart.green, spec.heroStart.blue)
    return (maxChannel - minChannel) >= 0.18f
}
