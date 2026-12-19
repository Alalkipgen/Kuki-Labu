package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.ui.components.EmptyStateCard
import com.kukilabu.ui.theme.KukiLabuTheme
import com.kukilabu.ui.theme.Symbols
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Round 2 QA at phone font size 200 % (screenshot tour 12e): Search's
 * "Did you mean “…”?" button wraps to a second line rather than cutting
 * the suggested word off with "…", the one thing the button is for.
 */
@RunWith(AndroidJUnit4::class)
class LargeTextLabelsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun didYouMeanWrapsInsteadOfCuttingTheWord() {
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) {
                KukiLabuTheme(uiStyle = UiStyle.LIQUID_GLASS, choice = ThemeChoice.LIGHT, systemDark = false) {
                    // A phone's width (Pixel 6: 411 dp), less the screen's side margins.
                    Box(Modifier.width(380.dp)) {
                        EmptyStateCard(
                            icon = Symbols.SearchOff,
                            title = "No matches for “mijousan”",
                            body = "Check the spelling, or try a shorter phrase.",
                            action = DID_YOU_MEAN,
                            onAction = {},
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val layout = layoutOf(DID_YOU_MEAN)
        assertTrue("the label wraps at 200 %", layout.lineCount > 1)
        assertFalse("the suggested word is cut off", layout.isLineEllipsized(layout.lineCount - 1))
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val node = composeRule.onNode(hasText(text), useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        val action = checkNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action)
        check(action(results))
        return results.first()
    }

    private companion object {
        const val DID_YOU_MEAN = "Did you mean “mijousen”?"
    }
}
