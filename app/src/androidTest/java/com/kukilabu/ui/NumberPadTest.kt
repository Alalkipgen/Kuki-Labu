package com.kukilabu.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import com.kukilabu.ui.library.NUMBER_FAB_TEST_TAG
import com.kukilabu.ui.library.NUMPAD_OPEN_TEST_TAG
import com.kukilabu.ui.library.NUMPAD_PREVIEW_TEST_TAG
import com.kukilabu.ui.library.numpadKeyTestTag
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Jump to sheet's # Number keypad (D-40, D-52): typing a number
 * shows that hymn's title before it opens, and a number the book
 * doesn't have says so and keeps Open disabled.
 */
@RunWith(AndroidJUnit4::class)
class NumberPadTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun typedNumberPreviewsTheTitleAndOpensTheReader() {
        openKeypad()
        type(9, 3)
        composeRule.waitUntilExactlyOneExists(preview(HYMN_93_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithTag(NUMPAD_OPEN_TEST_TAG).assertIsEnabled().performClick()
        composeRule.waitUntilExactlyOneExists(hasText("93. $HYMN_93_TITLE"), TIMEOUT_MS)
    }

    @Test
    fun missingNumberSaysSoAndOpenStaysDisabled() {
        openKeypad()
        type(6, 0, 0)
        composeRule.waitUntilExactlyOneExists(preview("No hymn 600"), TIMEOUT_MS)
        composeRule.onNodeWithTag(NUMPAD_OPEN_TEST_TAG).assertIsNotEnabled()
    }

    private fun openKeypad() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasTestTag(NUMBER_FAB_TEST_TAG), TIMEOUT_MS)
        composeRule.onNodeWithTag(NUMBER_FAB_TEST_TAG).performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Jump to"), TIMEOUT_MS)
        // The sheet's hymn list for the book arrives asynchronously.
        composeRule.waitUntilExactlyOneExists(hasTestTag(numpadKeyTestTag(1)), TIMEOUT_MS)
    }

    private fun preview(text: String) = hasTestTag(NUMPAD_PREVIEW_TEST_TAG) and hasText(text)

    private fun type(vararg digits: Int) {
        digits.forEach { composeRule.onNodeWithTag(numpadKeyTestTag(it)).performClick() }
        composeRule.waitForIdle()
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_TITLE = "Houbungla"
        const val HYMN_93_TITLE = "Jesu Seinan Ka Jai" // Houbungla 93, shown in Title Case
    }
}
