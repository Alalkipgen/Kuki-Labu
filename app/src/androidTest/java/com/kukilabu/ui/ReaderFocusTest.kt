package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Focus mode hides the top bar. The Card header then leads with the
 * hymn number ("1 · HOUBUNGLA") until Exit brings the bar back; the
 * Compact header keeps its own number chip either way (see
 * docs/DECISIONS.md, D-164). No sleeps — every step waits on semantics.
 */
@RunWith(AndroidJUnit4::class)
class ReaderFocusTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun showReader(header: LyricsHeaderStyle) {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        runBlocking {
            assertNull("startup import failed", container.awaitStartupImport().importError)
        }
        composeRule.setContent {
            KukiLabuTheme(
                choice = ThemeChoice.LIGHT,
                systemDark = false,
                variantOverrides = UiVariantOverrides(lyricsHeaderStyle = header),
            ) {
                ReaderScreen(
                    container = container,
                    settings = UserSettings(keepScreenOn = false),
                    bookId = "houbungla",
                    number = 1,
                    onBack = {},
                    onOpenHymn = { _, _ -> },
                )
            }
        }
        composeRule.waitUntilExactlyOneExists(hasContentDescription(GO_TO_1), TIMEOUT_MS)
    }

    @Test
    fun focusModePutsTheNumberBeforeTheBook() {
        showReader(LyricsHeaderStyle.COMFORTABLE)
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_LABEL), TIMEOUT_MS)
        composeRule.onNode(hasText(NUMBERED_LABEL)).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(FOCUS_ENTER).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(NUMBERED_LABEL), TIMEOUT_MS)
        composeRule.onNode(hasContentDescription(GO_TO_1)).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(FOCUS_EXIT).performClick()
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_LABEL), TIMEOUT_MS)
        composeRule.onNode(hasText(NUMBERED_LABEL)).assertDoesNotExist()
    }

    @Test
    fun compactHeaderKeepsItsNumberInFocusMode() {
        showReader(LyricsHeaderStyle.COMPACT)
        composeRule.onNodeWithContentDescription(BACK).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(FOCUS_ENTER).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription(FOCUS_EXIT), TIMEOUT_MS)
        composeRule.onNode(hasContentDescription(BACK)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(GO_TO_1).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(FOCUS_EXIT).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription(BACK), TIMEOUT_MS)
        composeRule.onNodeWithContentDescription(GO_TO_1).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val GO_TO_1 = "Hymn 1, go to number"
        const val BOOK_LABEL = "HOUBUNGLA"
        const val NUMBERED_LABEL = "1 · HOUBUNGLA"
        const val BACK = "Back"
        const val FOCUS_ENTER = "Focus mode"
        const val FOCUS_EXIT = "Exit focus mode"
    }
}
