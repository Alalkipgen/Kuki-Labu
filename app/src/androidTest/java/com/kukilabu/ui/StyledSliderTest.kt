package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.ui.components.SLIDER_PAD_X
import com.kukilabu.ui.components.SLIDER_VALUE_BUBBLE_TEST_TAG
import com.kukilabu.ui.components.StyledSlider
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The app's slider (DESIGN.md, sliders): a tap lands on the value under
 * the finger — the ends of the drawn track are the ends of the range, on
 * any screen density — and a drag shows the value in a bubble over the
 * thumb, gone again when the finger lifts.
 */
@RunWith(AndroidJUnit4::class)
class StyledSliderTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var value by mutableFloatStateOf(50f)

    private fun showSlider() {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                StyledSlider(
                    value = value,
                    onValueChange = { value = it },
                    valueRange = 0f..100f,
                    valueLabel = { "${it.toInt()}" },
                    modifier = Modifier
                        .width(300.dp)
                        .testTag(SLIDER),
                )
            }
        }
    }

    @Test
    fun tapsOnTheTrackEndsGiveTheRangeEnds() {
        showSlider()
        composeRule.onNodeWithTag(SLIDER).performTouchInput {
            click(Offset(SLIDER_PAD_X.toPx(), centerY))
        }
        composeRule.runOnIdle { assertEquals(0f, value, 0.5f) }

        composeRule.onNodeWithTag(SLIDER).performTouchInput {
            click(Offset(width - SLIDER_PAD_X.toPx(), centerY))
        }
        composeRule.runOnIdle { assertEquals(100f, value, 0.5f) }

        composeRule.onNodeWithTag(SLIDER).performTouchInput { click(center) }
        composeRule.runOnIdle { assertEquals(50f, value, 0.5f) }
    }

    @Test
    fun accessibilityCanSetSliderProgress() {
        showSlider()
        composeRule.onNodeWithTag(SLIDER).performSemanticsAction(SemanticsActions.SetProgress) { it(75f) }
        composeRule.runOnIdle { assertEquals(75f, value, 0.01f) }
    }

    @Test
    fun aScreenReaderHearsTheValueAsTheBubbleShowsIt() {
        showSlider()
        composeRule.onNodeWithTag(SLIDER).assert(stateIs("50"))
        composeRule.onNodeWithTag(SLIDER).performSemanticsAction(SemanticsActions.SetProgress) { it(75f) }
        composeRule.onNodeWithTag(SLIDER).assert(stateIs("75"))
    }

    private fun stateIs(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    @Test
    fun theValueBubbleShowsOnlyWhileDragging() {
        showSlider()
        composeRule.onNodeWithTag(SLIDER_VALUE_BUBBLE_TEST_TAG).assertDoesNotExist()

        composeRule.onNodeWithTag(SLIDER).performTouchInput {
            down(center)
            repeat(DRAG_STEPS) { moveBy(Offset(width / 4f / DRAG_STEPS, 0f)) }
        }
        composeRule.onNodeWithTag(SLIDER_VALUE_BUBBLE_TEST_TAG).assertExists()

        composeRule.onNodeWithTag(SLIDER).performTouchInput { up() }
        composeRule.onNodeWithTag(SLIDER_VALUE_BUBBLE_TEST_TAG).assertDoesNotExist()
        composeRule.runOnIdle { assertTrue("dragging right should raise the value, got $value", value > 50f) }
    }

    private companion object {
        const val SLIDER = "slider_under_test"
        const val DRAG_STEPS = 10
    }
}
