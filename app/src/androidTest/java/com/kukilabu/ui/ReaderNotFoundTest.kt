package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A key the installed pack does not carry (an old shared link, a setlist
 * entry from a book this edition leaves out) must not leave "Loading…" on
 * screen for ever: the reader says the hymn is not here and offers Back.
 */
@RunWith(AndroidJUnit4::class)
class ReaderNotFoundTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun missingHymnShowsNotFoundWithBack() {
        val app = ApplicationProvider.getApplicationContext<KukiLabuApp>()
        val container = app.container
        runBlocking {
            assertNull("startup import failed", container.awaitStartupImport().importError)
        }
        var backPressed = false
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                ReaderScreen(
                    container = container,
                    settings = UserSettings(keepScreenOn = false),
                    bookId = "no-such-book",
                    number = 9999,
                    onBack = { backPressed = true },
                    onOpenHymn = { _, _ -> },
                )
            }
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(NOT_FOUND, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText("Loading…").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Back").performClick()
        composeRule.runOnIdle { assertTrue("Back was not offered", backPressed) }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val NOT_FOUND = "is not in this version of the hymn book"
    }
}
