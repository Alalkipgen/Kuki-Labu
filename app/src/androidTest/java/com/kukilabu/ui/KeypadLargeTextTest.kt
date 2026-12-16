package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.library.NumberPadContent
import com.kukilabu.ui.library.numpadKeyTestTag
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Go to hymn number keypad at the largest text: phone font size
 * 200 % and App text size 130 %. Every digit stays whole inside its key
 * (they grow with the font size only until they are 28 dp tall); at
 * that size they used to be cut off at the bottom of the key.
 */
@RunWith(AndroidJUnit4::class)
class KeypadLargeTextTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun everyDigitFitsItsKeyAtTheLargestText() {
        val book = BookInfo("b", "Book", null, "ok", 1)
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) {
                KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false, appTextScale = 1.3f) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        NumberPadContent(
                            books = listOf(book),
                            book = book,
                            onSelectBook = {},
                            hymns = listOf(HymnSummary("h", "b", 1, "Title", "")),
                            input = "",
                            onInput = {},
                            onOpen = { _, _ -> },
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        for (digit in 0..9) {
            val layout = digitLayout(digit)
            assertFalse("digit $digit is cut off by its key", layout.didOverflowHeight)
        }
    }

    private fun digitLayout(digit: Int): TextLayoutResult {
        val node = composeRule.onNode(
            hasText("$digit") and hasAnyAncestor(hasTestTag(numpadKeyTestTag(digit))),
            useUnmergedTree = true,
        ).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        val action = checkNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action)
        check(action(results))
        return results.first()
    }
}
