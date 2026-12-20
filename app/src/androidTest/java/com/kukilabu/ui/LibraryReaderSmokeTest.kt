package com.kukilabu.ui

import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.KukiLabuApp
import com.kukilabu.MainActivity
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.ui.components.HYMN_ROW_TEST_TAG
import com.kukilabu.ui.reader.READER_DOCK_TEST_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Compose UI smoke test (docs/ARCHITECTURE.md §8): with the bundled
 * pack imported on launch, the Library shows the first book, hymn 1
 * opens in the reader with its title and first verse line, favouriting
 * it there makes it appear under the Saved tab's Favourites. No sleeps — every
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
        composeRule.waitUntilExactlyOneExists(libraryRow(HYMN_TITLE), TIMEOUT_MS)
        composeRule.onNode(libraryRow(HYMN_TITLE)).assertIsDisplayed()

        // Reader: numbered title and the first verse line.
        composeRule.onNode(libraryRow(HYMN_TITLE)).performClick()
        composeRule.waitUntilExactlyOneExists(hasText("1. $HYMN_TITLE"), TIMEOUT_MS)
        composeRule.onNodeWithText(FIRST_VERSE_LINE).assertIsDisplayed()

        // Primary reader actions must remain discoverable through TalkBack
        // semantics, not only through their icons or gesture alternatives.
        composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(FAV_ADD).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("More options").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("Share hymn"), TIMEOUT_MS)
        composeRule.onNodeWithContentDescription("Share hymn").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add to setlist").assertIsDisplayed()
        // The shared sheet header names the sheet; the × is its only close.
        composeRule.onNode(hasText("More options") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .assertIsDisplayed()
        composeRule.onAllNodes(hasText("Cancel") and hasClickAction()).assertCountEquals(0)
        closeMenuWithBack()

        // Favourite it. The app's user.db persists across runs on a
        // reused emulator, so start from whichever state the heart is
        // in and drive it to favourited either way.
        if (composeRule.onAllNodesWithContentDescription(FAV_REMOVE).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithContentDescription(FAV_REMOVE).performClick()
            composeRule.waitUntilExactlyOneExists(hasContentDescription(FAV_ADD), TIMEOUT_MS)
        }
        composeRule.onNodeWithContentDescription(FAV_ADD).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription(FAV_REMOVE), TIMEOUT_MS)

        // Back to the Library, then the Saved tab (Favourites segment)
        // lists the hymn.
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithText("Saved").performClick()
        composeRule.waitUntilExactlyOneExists(hasText(HYMN_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithText(HYMN_TITLE).assertIsDisplayed()
    }

    @Test
    fun setlistRun_showsBannerNextCardAndFinish() {
        val setlistName = "Run mode ${System.currentTimeMillis()}"

        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        val container = (composeRule.activity.application as KukiLabuApp).container
        val setlistId = runBlocking {
            val id = container.repository.createSetlist(setlistName)
            container.repository.addToSetlist(id, EntryKey(BOOK_ID, 1))
            container.repository.addToSetlist(id, EntryKey(BOOK_ID, 2))
            id
        }
        // Setlists live in the Saved tab's Setlists segment.
        composeRule.onNodeWithText("Saved").performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Setlists"), TIMEOUT_MS)
        composeRule.onNodeWithText("Setlists").performClick()
        composeRule.waitUntilExactlyOneExists(hasText(setlistName), TIMEOUT_MS)
        composeRule.onNodeWithText(setlistName).performClick()

        // The fixture is seeded through the repository; this test focuses on
        // the run reader semantics rather than repeating add-dialog coverage.
        check(setlistId > 0)
        composeRule.waitUntilExactlyOneExists(hasText(SECOND_HYMN_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithText("Play").performClick()
        composeRule.waitUntilExactlyOneExists(hasText("1. $HYMN_TITLE"), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText("1 of 2 · $setlistName"), TIMEOUT_MS)
        composeRule.onNodeWithText("Exit").assertIsDisplayed()

        // After the lyrics: the next hymn's card with Next ›.
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(SECOND_HYMN_TITLE))
        composeRule.onNodeWithText(SECOND_HYMN_TITLE).assertIsDisplayed()
        composeRule.onNode(hasText("Next") and hasClickAction())
            .performScrollToAboveDock(composeRule, READER_DOCK_TEST_TAG)
            .performClick()

        // The last hymn: the banner moves on and the card says the list is done.
        composeRule.waitUntilExactlyOneExists(hasText("2 of 2 · $setlistName"), TIMEOUT_MS)
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Setlist finished"))
        composeRule.onNodeWithText("Setlist finished").assertIsDisplayed()
        composeRule.onNode(hasText("Done") and hasClickAction()).assertIsDisplayed()
    }

    /** A Library list row (not the Continue card or a recent chip) showing [title]. */
    private fun libraryRow(title: String) = hasText(title) and hasTestTag(HYMN_ROW_TEST_TAG)

    private fun menuClosed() =
        composeRule.onAllNodesWithContentDescription("Share hymn").fetchSemanticsNodes().isEmpty()

    /**
     * Closes the More options sheet with system Back. A Back sent while
     * the sheet's window is still taking focus can be lost (the system
     * hands it to a window that is already going away), so while the
     * sheet is still open after a short wait, Back is sent again — never
     * once it has closed, which would leave the lyrics page instead.
     */
    private fun closeMenuWithBack() {
        repeat(BACK_ATTEMPTS) {
            if (menuClosed()) return
            pressBack()
            try {
                composeRule.waitUntil(BACK_WAIT_MS) { menuClosed() }
                return
            } catch (stillOpen: ComposeTimeoutException) {
                // Still open: that Back was lost; send another.
            }
        }
        composeRule.waitUntil(TIMEOUT_MS) { menuClosed() }
    }

    /**
     * System Back, through UiAutomation. Instrumentation's own key
     * injection is refused on the API 24 emulator while a popup's window
     * (the More options menu) is taking focus ("Injecting to another
     * application requires INJECT_EVENTS permission"); UiAutomation may
     * inject into any window, the way UiDevice.pressBack() does.
     */
    private fun pressBack() {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val now = SystemClock.uptimeMillis()
        val down = KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 0)
        val up = KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK, 0)
        check(automation.injectInputEvent(down, true) && automation.injectInputEvent(up, true)) {
            "Back was not injected"
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BACK_ATTEMPTS = 4
        const val BACK_WAIT_MS = 3_000L
        const val BOOK_ID = "houbungla"
        const val BOOK_TITLE = "Houbungla"
        const val HYMN_TITLE = "Leiset Chunga Cheng Mijousen" // shown in Title Case
        const val SECOND_HYMN_TITLE = "Eisem'a Eihuhhing Pau Chu Vahchoijun"
        const val FIRST_VERSE_LINE = "Leiset chunga cheng mijousen"
        const val FAV_ADD = "Add to favourites"
        const val FAV_REMOVE = "Remove from favourites"
    }
}
