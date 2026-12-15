package com.kukilabu.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Texts that once set their own size now draw a text role: the bottom
 * bar's labels (Medium whether chosen or not), Settings' rows (16/24 sp,
 * no added letter spacing), the Font sheet's rows and the theme cards'
 * names. Run at the emulator's default font size.
 */
@RunWith(AndroidJUnit4::class)
class TextRolesInUseTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bottomBarLabelsAreSmallLabelsWhetherChosenOrNot() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        for (label in listOf(LIBRARY, SETTINGS)) {
            val style = styleOf(hasText(label) and hasAnyAncestor(hasTestTag(TAB_DOCK_TEST_TAG)))
            assertEquals("$label size", 12.sp, style.fontSize)
            assertEquals("$label weight", FontWeight.Medium, style.fontWeight)
        }
    }

    @Test
    fun settingsRowsAndTheFontSheetUseTheRowRole() {
        openSettings()
        val row = styleOf(hasText(THEME))
        assertEquals(16.sp, row.fontSize)
        assertEquals(24.sp, row.lineHeight)
        assertEquals(0.sp, row.letterSpacing)

        composeRule.onNodeWithText(FONT).performScrollToAboveDock(composeRule).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(LORA), TIMEOUT_MS)
        assertEquals(16.sp, styleOf(hasText(LORA)).fontSize)
    }

    @Test
    fun themeCardNamesAreSmallLabels() {
        openSettings()
        composeRule.onNodeWithText(THEME).performScrollToAboveDock(composeRule).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(SECOND_STYLE), TIMEOUT_MS)
        val name = styleOf(hasText(SECOND_STYLE))
        assertEquals(12.sp, name.fontSize)
        assertEquals(FontWeight.Medium, name.fontWeight)
    }

    private fun openSettings() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithText(SETTINGS).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(PREVIEW), TIMEOUT_MS)
    }

    private fun styleOf(matcher: SemanticsMatcher): TextStyle {
        val node = composeRule.onNode(matcher, useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        val action = checkNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action)
        check(action(results))
        return results.first().layoutInput.style
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_TITLE = "Houbungla"
        const val LIBRARY = "Library"
        const val SETTINGS = "Settings"
        const val PREVIEW = "PREVIEW"
        const val THEME = "Theme"
        const val FONT = "Font"
        const val LORA = "Lora"
        const val SECOND_STYLE = "Material 3 Expressive"
    }
}
