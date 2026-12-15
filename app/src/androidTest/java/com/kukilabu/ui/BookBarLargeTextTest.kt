package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.BookShortName
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The book bar at large text: its labels grow with the phone's font
 * size, and when the full names no longer fit the bar uses the short
 * ones (HBL, LDL, LCM) before it scrolls, while a screen reader still
 * hears every full name.
 */
@RunWith(AndroidJUnit4::class)
class BookBarLargeTextTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun atDoubleFontSizeTheBarFitsASmallPhoneInEveryStyle() {
        var style by mutableStateOf(UiStyle.entries.first())
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) {
                KukiLabuTheme(uiStyle = style, choice = ThemeChoice.LIGHT, systemDark = false) {
                    Box(Modifier.width(SMALL_PHONE).testTag(BAR)) {
                        StyledSegmentedTrack(
                            options = NAMES,
                            selected = SELECTED,
                            labelOf = { it },
                            onSelect = {},
                            large = true,
                            shortLabelOf = { if (it == ALL) it else BookShortName.of(it.lowercase(), it) },
                        )
                    }
                }
            }
        }
        val minHeight = with(composeRule.density) { MIN_SEGMENT_HEIGHT.toPx() }
        for (each in UiStyle.entries) {
            style = each
            composeRule.waitForIdle()
            val bar = composeRule.onNodeWithTag(BAR).fetchSemanticsNode().boundsInRoot
            for (name in NAMES) {
                // Unclipped, so a segment scrolled out of the bar would show.
                val segment = composeRule.onNode(isSelectable() and hasText(name)).fetchSemanticsNode()
                val left = segment.positionInRoot.x
                val right = left + segment.size.width
                assertTrue(
                    "$each: $name ($left–$right) is outside the bar (${bar.left}–${bar.right})",
                    left >= bar.left - SLACK && right <= bar.right + SLACK,
                )
                assertTrue("$each: $name is under 48 dp", segment.size.height >= minHeight - SLACK)
            }
        }
    }

    @Test
    fun labelsGrowWithTheFontSize() {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                Column {
                    for ((scale, tag) in listOf(1f to NORMAL, 2f to DOUBLE)) {
                        DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(scale)) {
                            Box(Modifier.testTag(tag)) {
                                StyledSegmentedTrack(
                                    options = listOf(SELECTED),
                                    selected = SELECTED,
                                    labelOf = { it },
                                    onSelect = {},
                                    large = true,
                                    fillWidth = false,
                                )
                            }
                        }
                    }
                }
            }
        }
        val normal = composeRule.onNodeWithTag(NORMAL).fetchSemanticsNode().size.width
        val double = composeRule.onNodeWithTag(DOUBLE).fetchSemanticsNode().size.width
        assertTrue("at double font size the label is $double px wide, at normal $normal px", double >= normal * 1.4f)
    }

    private companion object {
        const val ALL = "All"
        const val SELECTED = "Ladeilhen"
        val NAMES = listOf(ALL, "Houbungla", SELECTED, "Lachom")
        const val BAR = "bar"
        const val NORMAL = "normal"
        const val DOUBLE = "double"
        val SMALL_PHONE = 320.dp
        val MIN_SEGMENT_HEIGHT = 48.dp
        const val SLACK = 1f
    }
}
