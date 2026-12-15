package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.library.NUMPAD_OPEN_TEST_TAG
import com.kukilabu.ui.library.NUMPAD_PREVIEW_TEST_TAG
import com.kukilabu.ui.library.numpadKeyTestTag
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The lyrics page's top bar: the hymn number opens the go-to-number
 * keypad on this book, with every book a chip away in the Library's
 * order, and Aa opens the reading sheet.
 */
@RunWith(AndroidJUnit4::class)
class ReaderTopBarTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var jumpedTo: Pair<String, Int>? = null

    private fun showReader() {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        runBlocking {
            assertNull("startup import failed", container.awaitStartupImport().importError)
        }
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                ReaderScreen(
                    container = container,
                    settings = UserSettings(keepScreenOn = false),
                    bookId = "houbungla",
                    number = 1,
                    onBack = {},
                    onOpenHymn = { _, _ -> },
                    onJumpToHymn = { book, number -> jumpedTo = book to number },
                )
            }
        }
        composeRule.waitUntilExactlyOneExists(hasContentDescription(GO_TO_1), TIMEOUT_MS)
    }

    @Test
    fun numberOpensTheKeypadAndJumpsWithinTheBook() {
        showReader()
        composeRule.onNodeWithContentDescription(GO_TO_1).performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Hymn number"), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasTestTag(numpadKeyTestTag(9)), TIMEOUT_MS)
        composeRule.onNodeWithTag(numpadKeyTestTag(9)).performClick()
        composeRule.onNodeWithTag(numpadKeyTestTag(3)).performClick()
        composeRule.waitUntilExactlyOneExists(
            hasTestTag(NUMPAD_PREVIEW_TEST_TAG) and hasText(HYMN_93_TITLE),
            TIMEOUT_MS,
        )
        composeRule.onNodeWithTag(NUMPAD_OPEN_TEST_TAG).assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals("houbungla" to 93, jumpedTo)
    }

    @Test
    fun keypadOpensAHymnInAnotherBook() {
        showReader()
        composeRule.onNodeWithContentDescription(GO_TO_1).performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Hymn number"), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(isSelectable() and hasText(OTHER_BOOK), TIMEOUT_MS)
        composeRule.onNode(isSelectable() and hasText(OTHER_BOOK)).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(numpadKeyTestTag(3)), TIMEOUT_MS)
        composeRule.onNodeWithTag(numpadKeyTestTag(3)).performClick()
        composeRule.waitUntilExactlyOneExists(
            hasTestTag(NUMPAD_PREVIEW_TEST_TAG) and hasText("$OTHER_BOOK · Hymn 3"),
            TIMEOUT_MS,
        )
        composeRule.onNodeWithTag(NUMPAD_OPEN_TEST_TAG).assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals("ladeilhen" to 3, jumpedTo)
    }

    @Test
    fun keypadListsTheBooksInTheLibrarysOrder() {
        showReader()
        composeRule.onNodeWithContentDescription(GO_TO_1).performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Hymn number"), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(isSelectable() and hasText(OTHER_BOOK), TIMEOUT_MS)
        val starts = BOOK_ORDER.map { name ->
            composeRule.onNode(isSelectable() and hasText(name)).fetchSemanticsNode().boundsInRoot.left
        }
        assertTrue("segments start at $starts", starts.zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun aaOpensTheReadingSheet() {
        showReader()
        composeRule.onNodeWithContentDescription("Reading settings").performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Text size"), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText("Line spacing"), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText("Auto-scroll"), TIMEOUT_MS)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val GO_TO_1 = "Hymn 1, go to number"
        const val OTHER_BOOK = "Ladeilhen"
        /** The Library's order, which the bar keeps everywhere. */
        val BOOK_ORDER = listOf("Houbungla", "Ladeilhen", "Lachom")
        const val HYMN_93_TITLE = "Jesu Seinan Ka Jai" // Houbungla 93, shown in Title Case
    }
}
