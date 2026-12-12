package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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

    // 1. Card surface engine override
    overrides.cardStyle?.let { cardOverride ->
        spec = when (cardOverride) {
            CardStyleOverride.GLASS -> spec.copy(
                surfaceKind = SurfaceKind.GLASS,
                cardBg = if (spec.isDark) Color(0x66122242) else Color(0x88FFFFFF),
                cardBorder = if (spec.isDark) Color(0x667DD3FC) else Color(0xE6FFFFFF),
                cardBorderWidth = 1.25.dp,
                brutalShadow = null,
                glassTint = if (spec.isDark) Color(0x550B162C) else Color(0x78FFFFFF),
                backdropKind = if (spec.backdropKind == BackdropKind.SOLID) {
                    if (spec.isDark) BackdropKind.SPATIAL_AURORA else BackdropKind.LIQUID_MESH
                } else {
                    spec.backdropKind
                },
            )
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

    // 1b. Card border thickness override
    overrides.cardBorderWeight?.let { bw ->
        spec = spec.copy(
            cardBorderWidth = bw.widthDp.dp,
            cardBorder = if (bw.widthDp == 0f) Color.Transparent else spec.cardBorder,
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

    // 4. Accent color override (preserving contrast for both light & dark styles)
    overrides.accentColor?.let { accent ->
        val baseAccent = Color(accent.hexArgb)
        val effectiveAccent = if (spec.isDark && baseAccent.luminance() < 0.14f) {
            Color(0xFFE2E8F0)
        } else {
            baseAccent
        }
        val onAccent = if (effectiveAccent.luminance() > 0.52f) Color(0xFF0F172A) else Color.White
        val softContainer = if (spec.isDark) effectiveAccent.copy(alpha = 0.22f) else effectiveAccent.copy(alpha = 0.14f)
        val softBorder = effectiveAccent.copy(alpha = if (spec.isDark) 0.45f else 0.30f)

        spec = spec.copy(
            colors = spec.colors.copy(
                primary = effectiveAccent,
                onPrimary = onAccent,
                primaryContainer = softContainer,
                onPrimaryContainer = if (spec.isDark) Color.White else effectiveAccent,
            ),
            pillActiveBg = effectiveAccent,
            pillActiveText = onAccent,
            heroArrowBg = effectiveAccent,
            heroArrowTint = onAccent,
            heroSubtitle = effectiveAccent,
            badgeBg = if (spec.badgeBg == Color.Transparent) Color.Transparent else softContainer,
            badgeText = effectiveAccent,
            badgeBorder = if (spec.badgeBorder != null) softBorder else null,
            navActiveBg = softContainer,
            navActiveTint = effectiveAccent,
            chorusBarStart = effectiveAccent,
            chorusBarEnd = effectiveAccent.copy(alpha = 0.72f),
            chorusBorder = softBorder,
            iconButtonTint = if (spec.isDark) effectiveAccent else spec.iconButtonTint,
        )
    }

    // 5. Badge style override
    overrides.badgeStyle?.let { badgeOverride ->
        spec = when (badgeOverride) {
            BadgeStyleOverride.PILL_FILLED -> spec.copy(
                badgeKind = BadgeKind.PILL_FILLED,
                badgeMonospace = false,
                badgeBg = if (spec.badgeBg == Color.Transparent) {
                    spec.colors.primary.copy(alpha = if (spec.isDark) 0.22f else 0.14f)
                } else {
                    spec.badgeBg
                },
                badgeRadius = 12.dp,
            )
            BadgeStyleOverride.OUTLINE_RING -> spec.copy(
                badgeKind = BadgeKind.OUTLINE_RING,
                badgeMonospace = false,
                badgeBg = Color.Transparent,
                badgeBorder = spec.colors.primary,
            )
            BadgeStyleOverride.MONOSPACE_TAG -> spec.copy(
                badgeKind = BadgeKind.MONOSPACE_TAG,
                badgeMonospace = true,
                badgeBg = if (spec.badgeBg == Color.Transparent) {
                    spec.colors.primary.copy(alpha = if (spec.isDark) 0.20f else 0.12f)
                } else {
                    spec.badgeBg
                },
                badgeBorder = spec.colors.primary.copy(alpha = 0.45f),
                badgeRadius = 6.dp,
            )
            BadgeStyleOverride.TYPO_ONLY -> spec.copy(
                badgeKind = BadgeKind.TYPO_ONLY,
                badgeMonospace = false,
                badgeBg = Color.Transparent,
                badgeBorder = null,
            )
        }
    }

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
