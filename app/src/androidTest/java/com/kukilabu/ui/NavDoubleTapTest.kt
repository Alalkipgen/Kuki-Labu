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
 * A second tap that lands while the screen is already sliding away is
 * dropped: a double tap on ← used to pop the Library too and leave a
 * blank window, and a double tap on a hymn opened it twice. The clock is
 * held so both taps land before any frame of the slide.
 */
@RunWith(AndroidJUnit4::class)
class NavDoubleTapTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val row = hasText(HYMN_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG)

    @Test
    fun aDoubleTapOnBackLandsInTheLibrary() {
        openTheFirstHymn()
        composeRule.waitForIdle() // the slide in is over: the reader is resumed

        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(hasContentDescription(BACK)).performClick()
        composeRule.onNode(hasContentDescription(BACK)).performClick()
        composeRule.mainClock.autoAdvance = true

        composeRule.waitUntilExactlyOneExists(row, TIMEOUT_MS)
    }

    @Test
    fun aDoubleTapOnAHymnOpensItOnce() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(row, TIMEOUT_MS)
        composeRule.waitForIdle()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(row).performClick()
        composeRule.onNode(row).performClick()
        composeRule.mainClock.autoAdvance = true

        composeRule.waitUntilExactlyOneExists(hasContentDescription(READER_NUMBER), TIMEOUT_MS)
        composeRule.waitForIdle()
        composeRule.onNode(hasContentDescription(BACK)).performClick()
        composeRule.waitUntilExactlyOneExists(row, TIMEOUT_MS)
    }

    private fun openTheFirstHymn() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(row, TIMEOUT_MS)
        composeRule.onNode(row).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription(READER_NUMBER), TIMEOUT_MS)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_TITLE = "Houbungla"
        const val HYMN_TITLE = "Leiset Chunga Cheng Mijousen" // shown in Title Case
        // The open reader's hymn number (the header's number chip, D-164): one reader, one chip.
        const val READER_NUMBER = "Hymn 1, go to number"
        const val BACK = "Back"
    }
}
