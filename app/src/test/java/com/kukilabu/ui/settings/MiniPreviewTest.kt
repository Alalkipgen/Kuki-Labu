package com.kukilabu.ui.settings

import androidx.compose.ui.unit.dp
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.ui.theme.styleSpecFor
import org.junit.Assert.assertEquals
import org.junit.Test

/** Miniatures keep each theme's corner-to-height ratio, so a sharp theme stays sharp and a round one round. */
class MiniPreviewTest {

    @Test fun cornersShrinkWithTheMiniature() {
        assertEquals(8f, miniRadius(16.dp, 28.dp).value, 0.001f)
        assertEquals(4f, miniRadius(16.dp, 14.dp, fullHeight = 56.dp).value, 0.001f)
    }

    @Test fun everyThemeKeepsItsCornerRatio() {
        for (preset in UiStyle.entries) {
            val spec = styleSpecFor(preset)
            val mini = miniRadius(spec.cardRadius, 13.dp)
            assertEquals("$preset", spec.cardRadius.value / MiniRowFullHeight.value, mini.value / 13f, 0.001f)
        }
    }
}
