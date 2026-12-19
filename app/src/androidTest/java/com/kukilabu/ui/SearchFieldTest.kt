package com.kukilabu.ui

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Search field: empty, TalkBack reads its hint as the field's own
 * label (the hint is part of the field, not a line beside it); typing a
 * letter at a time keeps every letter and finds the hymn; a search that
 * finds nothing says so in a card whose one button takes the suggestion.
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

    @Test
    fun aSearchWithNoMatchesSaysSoInACardWithTheSuggestionAsItsButton() {
        openSearch()
        val field = composeRule.onNode(hasSetTextAction())
        field.performClick()
        field.performTextReplacement(MISSPELT)
        composeRule.waitUntilExactlyOneExists(hasText("No matches for “$MISSPELT”"), TIMEOUT_MS)
        composeRule.onNode(hasText(HINT_NO_MATCHES)).assertIsDisplayed()
        val suggestion = hasText(DID_YOU_MEAN, substring = true) and hasClickAction()
        composeRule.waitUntilExactlyOneExists(suggestion, TIMEOUT_MS)
        composeRule.onNode(suggestion).performClick()
        composeRule.waitUntilDoesNotExist(hasText(DID_YOU_MEAN, substring = true), TIMEOUT_MS)
        field.assert(hasText(SUGGESTED))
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
        const val MISSPELT = "mijousan"
        const val SUGGESTED = "mijousen"
        const val DID_YOU_MEAN = "Did you mean"
        const val HINT_NO_MATCHES = "Check the spelling, or try a shorter phrase."
    }
}
