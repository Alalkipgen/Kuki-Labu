package com.kukilabu.ui

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Search field: empty, TalkBack reads its hint as the field's own
 * label (the hint is part of the field, not a line beside it); typing a
 * letter at a time keeps every letter and finds the hymn.
 */
@RunWith(AndroidJUnit4::class)
class SearchFieldTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun theEmptyFieldIsLabelledWithItsHint() {
        openSearch()
        composeRule.onNode(hasSetTextAction()).assert(hasText(HINT))
    }

    @Test
    fun typingALetterAtATimeKeepsEveryLetterAndFindsTheHymn() {
        openSearch()
        val field = composeRule.onNode(hasSetTextAction())
        field.performClick()
        QUERY.forEach { letter -> field.performTextInput(letter.toString()) }
        field.assert(hasText(QUERY))
        composeRule.waitUntilAtLeastOneExists(hasText(TITLE, substring = true), TIMEOUT_MS)
    }

    /** Taps the floating dock's Search tab once the app has started, and waits for the field. */
    private fun openSearch() {
        val tab = hasAnyAncestor(hasTestTag(TAB_DOCK_TEST_TAG)) and hasClickAction() and hasText(SEARCH)
        composeRule.waitUntilExactlyOneExists(tab, TIMEOUT_MS)
        composeRule.onNode(tab).performClick()
        composeRule.waitUntilExactlyOneExists(hasSetTextAction(), TIMEOUT_MS)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val SEARCH = "Search"
        const val HINT = "Number, title or lyrics"
        const val QUERY = "seinan"
        const val TITLE = "Jesu Seinan Ka Jai"
    }
}
