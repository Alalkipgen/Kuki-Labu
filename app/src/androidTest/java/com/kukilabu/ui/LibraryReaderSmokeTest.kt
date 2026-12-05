package com.kukilabu.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Compose UI smoke test (docs/HARNESS.md §1): with the bundled
 * pack imported on launch, the Library shows the first book, hymn 1
 * opens in the reader with its title and first verse line, favouriting
 * it there makes it appear under the Favourites tab. No sleeps — every
 * step waits on semantics.
 */
@RunWith(AndroidJUnit4::class)
class LibraryReaderSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun libraryToReaderToFavourites() {
        // Library: the demo book chip and hymn 1's row (both arrive
        // asynchronously from the books/hymns flows — wait for each).
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText(HYMN_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithText(HYMN_TITLE).assertIsDisplayed()

        // Reader: numbered title and the first verse line.
        composeRule.onNodeWithText(HYMN_TITLE).performClick()
        composeRule.waitUntilExactlyOneExists(hasText("1. $HYMN_TITLE"), TIMEOUT_MS)
        composeRule.onNodeWithText(FIRST_VERSE_LINE).assertIsDisplayed()

        // Primary reader actions must remain discoverable through TalkBack
        // semantics, not only through their icons or gesture alternatives.
        composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Share hymn").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add to setlist").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(FAV_ADD).assertIsDisplayed()

        // Favourite it. The app's user.db persists across runs on a
        // reused emulator, so start from whichever state the heart is
        // in and drive it to favourited either way.
        if (composeRule.onAllNodesWithContentDescription(FAV_REMOVE).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithContentDescription(FAV_REMOVE).performClick()
            composeRule.waitUntilExactlyOneExists(hasContentDescription(FAV_ADD), TIMEOUT_MS)
        }
        composeRule.onNodeWithContentDescription(FAV_ADD).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription(FAV_REMOVE), TIMEOUT_MS)

        // Back to the Library, then the Favourites tab lists the hymn.
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithText("Favourites").performClick()
        composeRule.waitUntilExactlyOneExists(hasText(HYMN_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithText(HYMN_TITLE).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_TITLE = "Houbungla"
        const val HYMN_TITLE = "LEISET CHUNGA CHENG MIJOUSEN"
        const val FIRST_VERSE_LINE = "Leiset chunga cheng mijousen"
        const val FAV_ADD = "Add to favourites"
        const val FAV_REMOVE = "Remove from favourites"
    }
}
