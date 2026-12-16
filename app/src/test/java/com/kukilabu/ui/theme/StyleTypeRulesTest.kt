package com.kukilabu.ui.theme

import androidx.compose.ui.text.font.FontWeight
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.UiVariantOverrides
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A theme's look may change a display title's weight and the number font,
 * nothing else about text: rows, labels, chips, tabs, small text and badges
 * keep their role's weight on every theme, and sizes always follow the role.
 */
class StyleTypeRulesTest {
    private val cardStyles = listOf<CardStyleOverride?>(null) + CardStyleOverride.entries

    /** The only type choices a theme can make: three display weights and the number font. */
    @Test fun aThemeCanOnlyChooseDisplayWeightsAndTheNumberFont() {
        val fields = StyleType::class.java.declaredFields
            .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) }
            .map { it.name }
            .toSet()
        assertEquals(setOf("screenTitleWeight", "heroTitleWeight", "continueTitleWeight", "numberFamily"), fields)
    }

    @Test fun onlyNeoBrutalDisplayTitlesAreHeavier() {
        for (preset in UiStyle.entries) {
            for (card in cardStyles) {
                val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(cardStyle = card))
                val type = s.styleType
                val where = "$preset / $card"
                if (s.surfaceKind == SurfaceKind.BRUTAL) {
                    assertEquals(where, FontWeight.Bold, type.screenTitleWeight)
                    assertEquals(where, FontWeight.Black, type.heroTitleWeight)
                    assertEquals(where, FontWeight.Black, type.continueTitleWeight)
                } else {
                    assertEquals(where, null, type.screenTitleWeight)
                    assertEquals(where, null, type.heroTitleWeight)
                    assertEquals(where, null, type.continueTitleWeight)
                }
                // Heavier, never lighter, than the role's own weight.
                listOfNotNull(type.screenTitleWeight, type.heroTitleWeight, type.continueTitleWeight).forEach {
                    assertTrue(where, it.weight >= FontWeight.SemiBold.weight)
                }
            }
        }
    }
}
