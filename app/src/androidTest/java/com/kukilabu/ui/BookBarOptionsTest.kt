package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.BookBarHeight
import com.kukilabu.domain.BookBarStyle
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Customizer › Book bar: the bar (default) keeps its books 2 dp apart in
 * one track, pills stand 8 dp apart; segments are 48 dp, or 40 dp when
 * the owner picks the compact height — in every style. Other large
 * tracks (Customize's tabs, the Aa sheet, Settings' choices) take Bar /
 * Pills too, one look app-wide, but stay 48 dp whatever the height.
 */
@RunWith(AndroidJUnit4::class)
class BookBarOptionsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var style by mutableStateOf(UiStyle.LIQUID_GLASS)
    private var overrides by mutableStateOf(UiVariantOverrides())
    private var bookBar by mutableStateOf(true)

    @Test
    fun theBarIs48DpWithBooks2DpApartByDefault() {
        show()
        assertEquals(48f, segmentHeight(), SLACK)
        assertEquals(2f, gap(), SLACK)
    }

    @Test
    fun pillsAndTheCompactHeightApplyInEveryStyle() {
        overrides = UiVariantOverrides(bookBarStyle = BookBarStyle.PILLS, bookBarHeight = BookBarHeight.COMPACT)
        show()
        for (each in UiStyle.entries) {
            style = each
            composeRule.waitForIdle()
            assertEquals("$each height", 40f, segmentHeight(), SLACK)
            assertEquals("$each gap", 8f, gap(), SLACK)
        }
    }

    @Test
    fun otherLargeTracksTakePillsButStay48Dp() {
        overrides = UiVariantOverrides(bookBarStyle = BookBarStyle.PILLS, bookBarHeight = BookBarHeight.COMPACT)
        bookBar = false
        show()
        assertEquals(48f, segmentHeight(), SLACK)
        assertEquals(8f, gap(), SLACK)
    }

    @Test
    fun otherLargeTracksAreBarsWithTheBar() {
        overrides = UiVariantOverrides(bookBarHeight = BookBarHeight.COMPACT)
        bookBar = false
        show()
        assertEquals(48f, segmentHeight(), SLACK)
        assertEquals(2f, gap(), SLACK)
    }

    private fun show() {
        composeRule.setContent {
            KukiLabuTheme(uiStyle = style, choice = ThemeChoice.LIGHT, systemDark = false, variantOverrides = overrides) {
                Box(Modifier.width(360.dp)) {
                    StyledSegmentedTrack(
                        options = NAMES,
                        selected = NAMES[1],
                        labelOf = { it },
                        onSelect = {},
                        large = !bookBar,
                        bookBar = bookBar,
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun segment(name: String) =
        composeRule.onNode(isSelectable() and hasText(name)).fetchSemanticsNode().boundsInRoot

    private fun segmentHeight(): Float = dp(segment(NAMES[0]).height)

    /** From the first book's right edge to the second's left edge, in dp. */
    private fun gap(): Float = dp(segment(NAMES[1]).left - segment(NAMES[0]).right)

    private fun dp(px: Float): Float = with(composeRule.density) { px.toDp().value }

    private companion object {
        val NAMES = listOf("All", "Houbungla", "Lamdang")
        const val SLACK = 1f
    }
}
