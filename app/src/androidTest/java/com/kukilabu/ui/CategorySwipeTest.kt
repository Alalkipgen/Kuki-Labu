package com.kukilabu.ui

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import com.kukilabu.ui.favourites.SAVED_PAGER_TEST_TAG
import com.kukilabu.ui.search.SEARCH_PAGER_TEST_TAG
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Search's book filters and Saved's tabs follow a sideways swipe on the
 * page under them, and the chip or tab above moves along, so the two
 * always agree; a tap on a chip or tab still works as before.
 */
@RunWith(AndroidJUnit4::class)
class CategorySwipeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun swipingSearchMovesTheBookFilterAndTheChipFollows() {
        openTab(SEARCH)
        composeRule.waitUntilExactlyOneExists(selected(ALL), TIMEOUT_MS)

        composeRule.onNodeWithTag(SEARCH_PAGER_TEST_TAG).performTouchInput { swipeLeft() }
        composeRule.waitUntilExactlyOneExists(selected(FIRST_BOOK), TIMEOUT_MS)

        composeRule.onNodeWithTag(SEARCH_PAGER_TEST_TAG).performTouchInput { swipeRight() }
        composeRule.waitUntilExactlyOneExists(selected(ALL), TIMEOUT_MS)

        // A tap on a chip still selects it.
        composeRule.onNode(isSelectable() and hasText(SECOND_BOOK)).performClick()
        composeRule.waitUntilExactlyOneExists(selected(SECOND_BOOK), TIMEOUT_MS)
    }

    @Test
    fun swipingSavedMovesToTheNextTabAndTheTabFollows() {
        openTab(SAVED)
        composeRule.waitUntilExactlyOneExists(selected(FAVOURITES), TIMEOUT_MS)

        composeRule.onNodeWithTag(SAVED_PAGER_TEST_TAG).performTouchInput { swipeLeft() }
        composeRule.waitUntilExactlyOneExists(selected(SETLISTS), TIMEOUT_MS)

        composeRule.onNodeWithTag(SAVED_PAGER_TEST_TAG).performTouchInput { swipeLeft() }
        composeRule.waitUntilExactlyOneExists(selected(HISTORY), TIMEOUT_MS)

        composeRule.onNodeWithTag(SAVED_PAGER_TEST_TAG).performTouchInput { swipeRight() }
        composeRule.waitUntilExactlyOneExists(selected(SETLISTS), TIMEOUT_MS)

        // A tap on a tab still selects it.
        composeRule.onNode(isSelectable() and hasText(FAVOURITES)).performClick()
        composeRule.waitUntilExactlyOneExists(selected(FAVOURITES), TIMEOUT_MS)
    }

    /** Taps the floating dock's [label] tab, once the app has started. */
    private fun openTab(label: String) {
        val tab = hasAnyAncestor(hasTestTag(TAB_DOCK_TEST_TAG)) and hasClickAction() and hasContentDescription(label)
        composeRule.waitUntilExactlyOneExists(tab, TIMEOUT_MS)
        composeRule.onNode(tab).performClick()
    }

    private fun selected(label: String): SemanticsMatcher = isSelectable() and isSelected() and hasText(label)

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val SEARCH = "Search"
        const val SAVED = "Saved"
        const val ALL = "All"
        const val FIRST_BOOK = "Houbungla"
        const val SECOND_BOOK = "Ladeilhen"
        const val FAVOURITES = "Favourites"
        const val SETLISTS = "Setlists"
        const val HISTORY = "History"
    }
}
