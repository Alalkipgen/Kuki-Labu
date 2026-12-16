package com.kukilabu.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.UiVariantOverrides
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Each theme's typography character equals what its screens drew by hand
 * before it had one source, so moving to it changes no pixel.
 */
class StyleTypeTest {
    private val monospacePresets = setOf(
        UiStyle.LINEAR_DARK,
        UiStyle.NOTHING_SWISS,
        UiStyle.AMOLED_MINT,
        UiStyle.CYBERPUNK_SYNTH,
        UiStyle.RETRO_Y2K,
    )

    @Test fun presetsKeepTheirTypeCharacter() {
        for (preset in UiStyle.entries) {
            val brutal = preset == UiStyle.NEO_BRUTAL
            val expected = StyleType(
                screenTitleWeight = if (brutal) FontWeight.Bold else null,
                heroTitleWeight = if (brutal) FontWeight.Black else null,
                continueTitleWeight = if (brutal) FontWeight.Black else null,
                rowTitleWeight = if (brutal) FontWeight.SemiBold else null,
                numberFamily = if (preset in monospacePresets) FontFamily.Monospace else null,
            )
            assertEquals(preset.name, expected, styleSpecFor(preset).styleType)
        }
    }

    /** The old per-site rules, read from the resolved spec, for every preset under every Card style. */
    @Test fun cardStylesKeepTheOldRules() {
        for (preset in UiStyle.entries) {
            for (card in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) {
                val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(cardStyle = card))
                val brutal = s.surfaceKind == SurfaceKind.BRUTAL
                val type = s.styleType
                val where = "$preset / $card"
                assertEquals(where, if (brutal) FontWeight.Bold else null, type.screenTitleWeight)
                assertEquals(where, if (brutal) FontWeight.Black else null, type.heroTitleWeight)
                // The Continue title drew SemiBold by hand, which is its role's weight.
                assertEquals(where, if (brutal) FontWeight.Black else FontWeight.SemiBold, type.continueTitleWeight ?: FontWeight.SemiBold)
                // The panel row title drew Normal by hand, which is its role's weight.
                assertEquals(where, if (brutal) FontWeight.SemiBold else FontWeight.Normal, type.rowTitleWeight ?: FontWeight.Normal)
                assertEquals(where, if (s.badgeMonospace) FontFamily.Monospace else null, type.numberFamily)
            }
        }
    }
}
