package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.ui.components.ActionPill
import com.kukilabu.ui.components.AppDialog
import com.kukilabu.ui.components.DialogButtons
import com.kukilabu.ui.components.PillKind
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The one dialog style: a centred heading, then pill buttons — two equal
 * halves side by side when the labels fit, stacked full width with the
 * action on top when large text would cut them, one button full width.
 */
@RunWith(AndroidJUnit4::class)
class AppDialogTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun twoShortLabelsSitSideBySideInEqualHalves() {
        setButtons(fontScale = 1f, CANCEL, RESET)
        val cancel = button(CANCEL)
        val reset = button(RESET)
        assertEquals("not on one row", cancel.positionInRoot.y, reset.positionInRoot.y, SLACK)
        assertTrue("Cancel is not first", cancel.positionInRoot.x < reset.positionInRoot.x)
        assertEquals("unequal halves", cancel.size.width.toFloat(), reset.size.width.toFloat(), SLACK)
        assertEquals("halves", px(HALF), reset.size.width.toFloat(), SLACK)
    }

    @Test
    fun atDoubleFontSizeLongLabelsStackFullWidthWithTheActionOnTop() {
        setButtons(fontScale = 2f, CANCEL, DELETE)
        val cancel = button(CANCEL)
        val delete = button(DELETE)
        assertTrue("the action is not on top", delete.positionInRoot.y + delete.size.height <= cancel.positionInRoot.y + SLACK)
        assertEquals("Delete is not full width", px(WIDTH), delete.size.width.toFloat(), SLACK)
        assertEquals("Cancel is not full width", px(WIDTH), cancel.size.width.toFloat(), SLACK)
    }

    @Test
    fun oneButtonTakesTheFullWidth() {
        setButtons(fontScale = 1f, OK)
        assertEquals(px(WIDTH), button(OK).size.width.toFloat(), SLACK)
    }

    @Test
    fun theTitleIsAHeadingAndCancelDismissesInEveryStyle() {
        var style by mutableStateOf(UiStyle.entries.first())
        var dismissed = 0
        composeRule.setContent {
            KukiLabuTheme(uiStyle = style, choice = ThemeChoice.LIGHT, systemDark = false) {
                AppDialog(
                    title = TITLE,
                    body = BODY,
                    dismissLabel = CANCEL,
                    confirmLabel = RESET,
                    danger = true,
                    onConfirm = {},
                    onDismiss = { dismissed++ },
                )
            }
        }
        for ((i, each) in UiStyle.entries.withIndex()) {
            style = each
            composeRule.waitForIdle()
            val title = composeRule.onNode(hasText(TITLE)).fetchSemanticsNode()
            assertTrue("$each: the title is not a heading", title.config.contains(SemanticsProperties.Heading))
            composeRule.onNode(hasText(BODY)).fetchSemanticsNode()
            composeRule.onNode(hasText(CANCEL) and hasClickAction()).performClick()
            composeRule.waitForIdle()
            assertEquals("$each: Cancel did not dismiss", i + 1, dismissed)
        }
    }

    /** [labels] as dialog buttons, dismiss first and the action last, in a [WIDTH] wide dialog. */
    private fun setButtons(fontScale: Float, vararg labels: String) {
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                    Box(Modifier.width(WIDTH)) {
                        DialogButtons {
                            labels.forEachIndexed { i, label ->
                                ActionPill(
                                    text = label,
                                    onClick = {},
                                    kind = if (i == labels.lastIndex) PillKind.PRIMARY else PillKind.SECONDARY,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun button(label: String): SemanticsNode = composeRule.onNode(hasText(label) and hasClickAction()).fetchSemanticsNode()

    private fun px(dp: Dp): Float = with(composeRule.density) { dp.toPx() }

    private companion object {
        const val TITLE = "Reset to default?"
        const val BODY = "Theme and font go back to default."
        const val CANCEL = "Cancel"
        const val RESET = "Reset"
        const val DELETE = "Delete setlist"
        const val OK = "OK"
        val WIDTH = 300.dp
        val HALF = (300.dp - 10.dp) / 2
        const val SLACK = 1.5f
    }
}
