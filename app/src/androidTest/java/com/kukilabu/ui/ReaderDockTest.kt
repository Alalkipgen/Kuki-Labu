package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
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
 * The lyrics page dock: ▶ Auto turns the dock into
 * −10s · ❚❚ m:ss left · +10s under "Auto-scroll · total m:ss", with the
 * top bar out of the way; −10s and +10s change the run's length; pausing
 * shows ‹ · Resume · › with × Stop in place of ♥, and Stop brings the
 * normal dock back.
 */
@RunWith(AndroidJUnit4::class)
class ReaderDockTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun autoScrollTurnsTheDockIntoItsControlsAndPausesToResume() {
        val app = ApplicationProvider.getApplicationContext<KukiLabuApp>()
        val container = app.container
        runBlocking {
            val startup = container.awaitStartupImport()
            assertNull("startup import failed", startup.importError)
        }

        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                ReaderScreen(
                    container = container,
                    settings = UserSettings(keepScreenOn = false, autoScrollDurationSec = 150, autoScrollDelaySec = 0),
                    bookId = "houbungla",
                    number = 2,
                    onBack = {},
                    onOpenHymn = { _, _ -> },
                )
            }
        }

        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(FIRST_LINE).fetchSemanticsNodes().isNotEmpty()
        }

        // The running page asks for every frame, so the test drives the
        // clock itself; otherwise "idle" would wait for the run to end.
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription(START).performClick()
        composeRule.mainClock.advanceTimeBy(STEP_MS)
        composeRule.onNodeWithContentDescription(PAUSE).assertExists()
        assertTrue(
            "the top bar steps aside while the page scrolls",
            composeRule.onAllNodesWithContentDescription(MORE).fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithText("Auto-scroll · total 2:30").assertExists()
        composeRule.onNodeWithContentDescription(FASTER).performClick()
        composeRule.mainClock.advanceTimeBy(STEP_MS)
        composeRule.onNodeWithText("Auto-scroll · total 2:20").assertExists()
        composeRule.onNodeWithContentDescription(SLOWER).performClick()
        composeRule.mainClock.advanceTimeBy(STEP_MS)
        composeRule.onNodeWithText("Auto-scroll · total 2:30").assertExists()

        composeRule.onNodeWithContentDescription(PAUSE).performClick()
        composeRule.mainClock.advanceTimeBy(STEP_MS)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntilExactlyOneExists(hasContentDescription(RESUME), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasContentDescription(MORE), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText("Paused · ", substring = true), TIMEOUT_MS)
        assertTrue(
            "paused, Stop takes the place of the heart",
            composeRule.onAllNodesWithContentDescription(FAV_ADD_OR_REMOVE, substring = true)
                .fetchSemanticsNodes().isEmpty(),
        )

        composeRule.onNodeWithContentDescription(STOP).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription(START), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasContentDescription(FAV_ADD_OR_REMOVE, substring = true), TIMEOUT_MS)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val STEP_MS = 1_000L
        const val FIRST_LINE = "Eisem'a eihuhhing pau chu vahchoijun"
        const val START = "Start auto-scroll"
        const val PAUSE = "Pause auto-scroll"
        const val RESUME = "Resume auto-scroll"
        const val STOP = "Stop auto-scroll"
        const val FASTER = "10 seconds faster"
        const val SLOWER = "10 seconds slower"
        const val MORE = "More options"
        const val FAV_ADD_OR_REMOVE = "favourites"
    }
}
