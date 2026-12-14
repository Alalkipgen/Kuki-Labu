package com.kukilabu.ui

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import com.kukilabu.ui.components.HYMN_ROW_TEST_TAG
import com.kukilabu.ui.library.LIBRARY_LIST_TEST_TAG
import com.kukilabu.ui.library.LIBRARY_PAGER_TEST_TAG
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
        // The book's hymn list (the pager around it scrolls too, between
        // books). Scroll by the row's key: the list also holds header
        // items above the rows, so a row's index is not its position in
        // the book.
        composeRule.onNodeWithTag(LIBRARY_LIST_TEST_TAG).performScrollToKey(LAST_KEY)
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(LAST_TITLE).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /**
     * D-41: each book keeps its own scroll position. Scrolled to the end
     * of Houbungla, away to another book and back: still at the end.
     */
    @Test
    fun aBookKeepsItsPlaceAcrossABookSwitch() {
        composeRule.waitUntilExactlyOneExists(hasText(FIRST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG), TIMEOUT_MS)
        composeRule.onNodeWithTag(LIBRARY_LIST_TEST_TAG).performScrollToKey(LAST_KEY)
        composeRule.waitUntilExactlyOneExists(hasText(LAST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG), TIMEOUT_MS)

        composeRule.onNode(isSelectable() and hasText(OTHER_BOOK)).performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodes(hasText(LAST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG)).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNode(isSelectable() and hasText(BOOK_TITLE)).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(LAST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG), TIMEOUT_MS)
    }

    /**
     * A sideways swipe on the list turns to the next or previous book,
     * and the book tab follows; the swiped-to book keeps its place too.
     */
    @Test
    fun swipingTheListTurnsToTheNextBookAndTheTabFollows() {
        composeRule.waitUntilExactlyOneExists(hasText(FIRST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG), TIMEOUT_MS)
        composeRule.onNodeWithTag(LIBRARY_LIST_TEST_TAG).performScrollToKey(LAST_KEY)
        composeRule.waitUntilExactlyOneExists(hasText(LAST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG), TIMEOUT_MS)

        composeRule.onNodeWithTag(LIBRARY_PAGER_TEST_TAG).performTouchInput { swipeLeft() }
        composeRule.waitUntilExactlyOneExists(isSelectable() and isSelected() and hasText(OTHER_BOOK), TIMEOUT_MS)
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodes(hasText(LAST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG)).fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithTag(LIBRARY_PAGER_TEST_TAG).performTouchInput { swipeRight() }
        composeRule.waitUntilExactlyOneExists(isSelectable() and isSelected() and hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText(LAST_TITLE) and hasTestTag(HYMN_ROW_TEST_TAG), TIMEOUT_MS)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_TITLE = "Houbungla"
        const val OTHER_BOOK = "Ladeilhen"
        const val FIRST_TITLE = "Leiset Chunga Cheng Mijousen" // shown in Title Case
        const val LAST_KEY = "houbungla:517" // Houbungla has 517 entries
        const val LAST_TITLE = "Lapi" // Houbungla 517
    }
}
