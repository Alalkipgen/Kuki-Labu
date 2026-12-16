package com.kukilabu.ui.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.CardBorderWeight
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.CornerRadiusVariant
import com.kukilabu.domain.DockStyleOverride
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.DockKind
import com.kukilabu.ui.theme.SurfaceKind
import java.util.Locale

/**
 * What a preset uses itself, in the Customizer's own words, so a card's
 * "Preset default" can say which choice that is. Null when none of the
 * card's options is what the preset draws (its look is its own).
 */
internal object PresetDefaults {
    fun cardStyle(preset: AppStyleSpec): CardStyleOverride? = when (preset.surfaceKind) {
        SurfaceKind.GLASS -> CardStyleOverride.GLASS
        SurfaceKind.CLAY -> CardStyleOverride.CLAY
        SurfaceKind.BRUTAL -> CardStyleOverride.BRUTAL
        SurfaceKind.EDITORIAL_FLAT -> CardStyleOverride.EDITORIAL_FLAT
        SurfaceKind.CYBER_CUT -> CardStyleOverride.CYBER_CUT
        SurfaceKind.STANDARD -> CardStyleOverride.STANDARD
        // Linear's sheen, the Swiss grid, Bento tiles and Spotify rows have no matching option.
        SurfaceKind.LINEAR_SHEEN, SurfaceKind.SWISS_GRID, SurfaceKind.BENTO, SurfaceKind.SPOTIFY_TRACK -> null
    }

    fun cornerRadius(preset: AppStyleSpec): CornerRadiusVariant? =
        CornerRadiusVariant.entries.firstOrNull { it.radiusDp.dp == preset.cardRadius }

    fun borderWeight(preset: AppStyleSpec): CardBorderWeight? =
        if (preset.cardBorderWidth == 0.dp || preset.cardBorder.alpha == 0f) {
            CardBorderWeight.NONE
        } else {
            CardBorderWeight.entries.firstOrNull { it.widthDp.dp == preset.cardBorderWidth }
        }

    fun accent(preset: AppStyleSpec): AccentColorVariant? =
        AccentColorVariant.entries.firstOrNull { Color(it.hexArgb) == preset.colors.primary }

    /** The dock options name a material too, so only a dock drawn in that material matches. */
    fun dockStyle(preset: AppStyleSpec): DockStyleOverride? = when (preset.dockKind) {
        DockKind.GLASS_PILL -> DockStyleOverride.GLASS_PILL.takeIf { preset.surfaceKind == SurfaceKind.GLASS }
        DockKind.STANDARD_PILL -> DockStyleOverride.STANDARD_PILL.takeIf { preset.surfaceKind == SurfaceKind.STANDARD }
        DockKind.FLAT_EDITORIAL -> DockStyleOverride.FLAT_EDITORIAL
        else -> null
    }

    /** A size as the Customizer writes it: "16", "1.25", "0.75". */
    fun formatDp(size: Dp): String =
        String.format(Locale.ROOT, "%.2f", size.value).trimEnd('0').trimEnd('.')
}

/**
 * Whether anything on screen blurs: glass cards ([resolved] is the preset
 * with [overrides] applied), or the Glass Pill dock on any card style.
 */
internal fun glassBlurShows(resolved: AppStyleSpec, overrides: UiVariantOverrides): Boolean =
    resolved.surfaceKind == SurfaceKind.GLASS || overrides.dockStyle == DockStyleOverride.GLASS_PILL
