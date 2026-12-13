package com.kukilabu.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import com.kukilabu.ui.components.HYMN_ROW_TEST_TAG
import com.kukilabu.ui.library.NUMBER_FAB_TEST_TAG
import com.kukilabu.ui.library.jumpLetterTestTag
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Arming test (docs/PLAN.md, library): the Library must scroll a
 * full-size book — Houbungla's 517 entries — to the very end
 * without jank traps or a crash, on the low-end device class the
 * performance budget names. Reaching the last row is the proof;
 * the frame-level budget itself is the release checklist's
 * manual pass.
 */
@RunWith(AndroidJUnit4::class)
class LibraryScrollTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun libraryScrollsToTheLastOf517Entries() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText(FIRST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG), TIMEOUT_MS)
        // The hymn list is the lazy list that holds the hymns (the book
        // tabs scroll too when they don't fit, but are not lazy). Scroll
        // by the row's key: the list also holds header items above the
        // rows, so a row's index is not its position in the book.
        composeRule.onNode(hasScrollToKeyAction() and hasAnyDescendant(hasText(FIRST_TITLE)))
            .performScrollToKey(LAST_KEY)
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(LAST_TITLE).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /**
     * D-52 (replacing the D-41 rail): the Jump to sheet's A Letter tab
     * greys out letters no title starts with and jumps the A–Z list to
     * the first title with the tapped letter; the round button then
     * reads "A"; and the place survives a trip to another book.
     */
    @Test
    fun letterJumpReachesTheFirstTitleAndTheBookKeepsItsPlace() {
        composeRule.waitUntilExactlyOneExists(hasText(FIRST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG), TIMEOUT_MS)
        composeRule.onNodeWithTag(NUMBER_FAB_TEST_TAG).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(JUMP_TITLE), TIMEOUT_MS)
        composeRule.onNode(isSelectable() and hasText(LETTER_TAB)).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(jumpLetterTestTag("K")), TIMEOUT_MS)
        composeRule.onNodeWithTag(jumpLetterTestTag("F")).assertIsNotEnabled() // no Houbungla title starts with F
        composeRule.onNodeWithTag(jumpLetterTestTag("K")).assertIsEnabled().performClick()
        composeRule.waitUntilExactlyOneExists(hasText(FIRST_K_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG), TIMEOUT_MS)
        // A–Z order now: the round button jumps to letters.
        composeRule.onNodeWithContentDescription(LETTER_BUTTON).assertExists()

        // Away to another book and back: still at K in Houbungla.
        composeRule.onNode(isSelectable() and hasText(OTHER_BOOK)).performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(FIRST_K_TITLE).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNode(isSelectable() and hasText(BOOK_TITLE)).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(FIRST_K_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG), TIMEOUT_MS)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_TITLE = "Houbungla"
        const val OTHER_BOOK = "Ladeilhen"
        const val FIRST_TITLE = "Leiset Chunga Cheng Mijousen" // shown in Title Case
        const val LAST_KEY = "houbungla:517" // Houbungla has 517 entries
        const val LAST_TITLE = "Lapi" // Houbungla 517
        const val FIRST_K_TITLE = "Ka Dinge Dettah In Galvon Po Kahi" // Houbungla 165, first K title A–Z
        const val JUMP_TITLE = "Jump to"
        const val LETTER_TAB = "A Letter"
        const val LETTER_BUTTON = "Jump to a letter"
    }
}
