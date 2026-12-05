package com.kukilabu.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The `tunes` display half (docs/PLAN.md, Phase 6): hymn 1 of
 * Houbungla carries a sol-fa line in the data, and the reader shows
 * it under the title (the settings toggle defaults to on). No
 * sleeps — every step waits on semantics, like the smoke test.
 */
@RunWith(AndroidJUnit4::class)
class ReaderSolfaTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun readerShowsTheSolfaLine() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText(HYMN_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithText(HYMN_TITLE).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(SOLFA_LINE), TIMEOUT_MS)
        composeRule.onNodeWithText(SOLFA_LINE).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_TITLE = "Houbungla"
        const val HYMN_TITLE = "LEISET CHUNGA CHENG MIJOUSEN"
        const val SOLFA_LINE = "Sol-fa: Doh is G.d"
    }
}
