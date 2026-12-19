package com.kukilabu.ui.components

import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.ui.theme.contrastRatio
import com.kukilabu.ui.theme.styleSpecFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pop-up menus (a setlist row's Move up · Move down · Remove, a
 * collection's Rename · Delete collection) are opaque in every style, so
 * the rows behind never show through, and their labels and rim read.
 */
class AppMenuTest {

    @Test
    fun everyStylesMenuIsOpaque() {
        UiStyle.entries.forEach { ui ->
            assertEquals("$ui: the menu shows what is behind it", 1f, menuFill(styleSpecFor(ui)).alpha, 0f)
        }
    }

    @Test
    fun menuLabelsReadOnTheMenu() {
        UiStyle.entries.forEach { ui ->
            val style = styleSpecFor(ui)
            val ratio = contrastRatio(style.colors.onSurface, menuFill(style))
            assertTrue("$ui: menu label is %.2f:1".format(ratio), ratio >= 4.5f)
        }
    }

    @Test
    fun liquidGlassMenusUseTheSheetColour() {
        val style = styleSpecFor(UiStyle.LIQUID_GLASS)
        assertEquals(style.decor.sheetBg, menuFill(style))
    }
}
