package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.ui.components.SheetTitleBar
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The one sheet header: the title is a heading at the start of the
 * sheet, or just after the ← when there is one (D-78), the × is a 48 dp touch target in every
 * style, and a long title at double font size wraps instead of being cut.
 */
@RunWith(AndroidJUnit4::class)
class SheetTitleBarTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun titleStartsAtTheStartAndTheCloseButtonIs48dpInEveryStyle() {
        var style by mutableStateOf(UiStyle.entries.first())
        var withBack by mutableStateOf(false)
        composeRule.setContent {
            KukiLabuTheme(uiStyle = style, choice = ThemeChoice.LIGHT, systemDark = false) {
                Box(Modifier.width(PHONE).testTag(BAR)) {
                    SheetTitleBar(
                        title = TITLE,
                        closeDescription = CLOSE,
                        onClose = {},
                        onBack = if (withBack) ({}) else null,
                        backDescription = BACK,
                    )
                }
            }
        }
        val touch = with(composeRule.density) { 48.dp.toPx() }
        val gap = with(composeRule.density) { 8.dp.toPx() }
        for (each in UiStyle.entries) {
            for (back in listOf(false, true)) {
                style = each
                withBack = back
                composeRule.waitForIdle()
                val bar = composeRule.onNodeWithTag(BAR).fetchSemanticsNode().boundsInRoot
                val title = composeRule.onNode(hasText(TITLE)).fetchSemanticsNode()
                val start = bar.left + if (back) touch + gap else 0f
                assertEquals("$each, back $back: title not at the start", start, title.boundsInRoot.left, SLACK)
                assertTrue("$each: title is not a heading", title.config.contains(SemanticsProperties.Heading))
                val close = composeRule.onNode(hasContentDescription(CLOSE) and hasClickAction()).fetchSemanticsNode()
                assertEquals("$each: × width", touch, close.size.width.toFloat(), SLACK)
                assertEquals("$each: × height", touch, close.size.height.toFloat(), SLACK)
                val backButtons = composeRule.onAllNodes(hasContentDescription(BACK) and hasClickAction())
                    .fetchSemanticsNodes().size
                assertEquals("$each: ← shown", if (back) 1 else 0, backButtons)
            }
        }
    }

    @Test
    fun aLongTitleAtDoubleFontSizeWrapsInsteadOfBeingCut() {
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) {
                KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                    Box(Modifier.width(SMALL_PHONE)) {
                        SheetTitleBar(title = LONG_TITLE, closeDescription = CLOSE, onClose = {})
                    }
                }
            }
        }
        val layout = layoutOf(composeRule.onNode(hasText(LONG_TITLE)).fetchSemanticsNode())
        assertTrue("no text layout for the title", layout != null)
        assertFalse("the title is cut", layout!!.hasVisualOverflow)
        assertTrue("the title did not wrap", layout.lineCount > 1)
    }

    private fun layoutOf(node: SemanticsNode): TextLayoutResult? {
        val results = mutableListOf<TextLayoutResult>()
        val action = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return null
        return if (action(results)) results.firstOrNull() else null
    }

    private companion object {
        const val TITLE = "Hymn number"
        const val LONG_TITLE = "Open-source licences"
        const val CLOSE = "Close"
        const val BACK = "Back"
        const val BAR = "bar"
        val PHONE = 360.dp
        val SMALL_PHONE = 320.dp
        const val SLACK = 1f
    }
}
