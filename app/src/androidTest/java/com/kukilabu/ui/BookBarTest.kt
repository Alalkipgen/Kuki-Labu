package com.kukilabu.ui

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import com.kukilabu.ui.library.NUMBER_FAB_TEST_TAG
import com.kukilabu.ui.library.NUMPAD_TEST_TAG
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * One book bar everywhere a book is chosen or filtered: the Library's
 * book tabs, the Go to hymn number sheet's tabs and Search's book
 * filter are the same bar, so a book's segment is the same height on
 * each of them — 48 dp, the recommended touch size.
 */
@RunWith(AndroidJUnit4::class)
class BookBarTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun aBookSegmentIsTheSameHeightOnEveryScreen() {
        val segment = isSelectable() and hasText(BOOK)
        composeRule.waitUntilExactlyOneExists(segment, TIMEOUT_MS)
        val library = heightOf(segment)
        assertEquals(with(composeRule.density) { SEGMENT_HEIGHT.toPx() }, library, 0.5f)

        composeRule.onNodeWithTag(NUMBER_FAB_TEST_TAG).performClick()
        val inSheet = segment and hasAnyAncestor(hasTestTag(NUMPAD_TEST_TAG))
        composeRule.waitUntilExactlyOneExists(inSheet, TIMEOUT_MS)
        assertEquals(library, heightOf(inSheet), 0.5f)
        composeRule.onNode(hasContentDescription(CLOSE) and hasClickAction()).performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodes(inSheet).fetchSemanticsNodes().isEmpty()
        }

        openTab(SEARCH)
        composeRule.waitUntilExactlyOneExists(segment, TIMEOUT_MS)
        assertEquals(library, heightOf(segment), 0.5f)
    }

    private fun heightOf(matcher: SemanticsMatcher): Float =
        composeRule.onNode(matcher).fetchSemanticsNode().boundsInRoot.height

    /** Taps the floating dock's [label] tab. */
    private fun openTab(label: String) {
        val tab = hasAnyAncestor(hasTestTag(TAB_DOCK_TEST_TAG)) and hasClickAction() and hasContentDescription(label)
        composeRule.waitUntilExactlyOneExists(tab, TIMEOUT_MS)
        composeRule.onNode(tab).performClick()
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK = "Ladeilhen"
        const val CLOSE = "Close"
        const val SEARCH = "Search"
        val SEGMENT_HEIGHT = 48.dp
    }
}
