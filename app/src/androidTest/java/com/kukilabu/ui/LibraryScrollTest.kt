package com.kukilabu.ui

import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import com.kukilabu.ui.components.FAST_SCROLL_TEST_TAG
import com.kukilabu.ui.components.HYMN_ROW_TEST_TAG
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
     * D-41: the fast-scroll rail shows once the list moves and one drag
     * down it reaches the book's last hymn; the scrolled list folds the
     * tab counts away; and the position survives a trip to another book.
     */
    @Test
    fun fastScrollRailReachesTheLastHymnAndTheBookKeepsItsPlace() {
        composeRule.waitUntilExactlyOneExists(hasText(FIRST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG), TIMEOUT_MS)
        // At rest: the tab shows its count and there is no rail.
        composeRule.waitUntilExactlyOneExists(isSelectable() and hasText(BOOK_TITLE) and hasText(BOOK_COUNT), TIMEOUT_MS)
        composeRule.onNodeWithTag(FAST_SCROLL_TEST_TAG).assertDoesNotExist()

        composeRule.onNode(hasScrollToKeyAction() and hasAnyDescendant(hasText(FIRST_TITLE)))
            .performTouchInput { swipeUp() }
        composeRule.onNodeWithTag(FAST_SCROLL_TEST_TAG).performTouchInput {
            down(topCenter)
            moveTo(center)
            moveTo(bottomCenter)
            up()
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(LAST_TITLE).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodes(isSelectable() and hasText(BOOK_TITLE) and hasText(BOOK_COUNT))
                .fetchSemanticsNodes().isEmpty()
        }

        // Away to another book and back: still at the end of Houbungla.
        composeRule.onNode(isSelectable() and hasText(OTHER_BOOK, substring = true)).performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(LAST_TITLE).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNode(isSelectable() and hasText(BOOK_TITLE, substring = true)).performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(LAST_TITLE).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_TITLE = "Houbungla"
        const val BOOK_COUNT = "517" // the tab's count line
        const val OTHER_BOOK = "Ladeilhen"
        const val FIRST_TITLE = "Leiset Chunga Cheng Mijousen" // shown in Title Case
        const val LAST_KEY = "houbungla:517" // Houbungla has 517 entries
        const val LAST_TITLE = "Lapi" // Houbungla 517
    }
}
