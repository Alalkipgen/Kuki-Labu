package com.kukilabu.ui

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import com.kukilabu.ui.components.HYMN_ROW_TEST_TAG
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Focus mode hides the top bar, so the lyrics header leads with the
 * hymn number ("1 · HOUBUNGLA") until Exit brings the bar back (see
 * docs/DECISIONS.md). No sleeps — every step waits on semantics.
 */
@RunWith(AndroidJUnit4::class)
class ReaderFocusTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun focusModePutsTheNumberBeforeTheBook() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        val row = hasText(HYMN_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG)
        composeRule.waitUntilExactlyOneExists(row, TIMEOUT_MS)
        composeRule.onNode(row).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_LABEL), TIMEOUT_MS)
        composeRule.onNode(hasText(NUMBERED_LABEL)).assertDoesNotExist()

        composeRule.onNode(hasContentDescription(FOCUS_ENTER)).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(NUMBERED_LABEL), TIMEOUT_MS)

        composeRule.onNode(hasContentDescription(FOCUS_EXIT)).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_LABEL), TIMEOUT_MS)
        composeRule.onNode(hasText(NUMBERED_LABEL)).assertDoesNotExist()
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_TITLE = "Houbungla"
        const val HYMN_TITLE = "Leiset Chunga Cheng Mijousen" // shown in Title Case
        const val BOOK_LABEL = "HOUBUNGLA"
        const val NUMBERED_LABEL = "1 · HOUBUNGLA"
        const val FOCUS_ENTER = "Focus mode"
        const val FOCUS_EXIT = "Exit focus mode"
    }
}
