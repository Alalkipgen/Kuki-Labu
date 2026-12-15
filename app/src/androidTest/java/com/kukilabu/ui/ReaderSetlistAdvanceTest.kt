package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.ui.reader.READER_END_TEST_TAG
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.reader.SetlistAutoAdvance
import com.kukilabu.ui.theme.KukiLabuTheme
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/**
 * Setlist auto-advance (D-62): with the setting on, a run that reaches
 * the end of a setlist hymn shows "Next in n s" on the next-hymn card;
 * tapping it (or the countdown ending) opens the next hymn, and that hymn
 * starts auto-scrolling by itself.
 */
@RunWith(AndroidJUnit4::class)
class ReaderSetlistAdvanceTest {

    @get:Rule(order = 0)
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    // A stuck wait fails this test with the stuck thread's stack instead
    // of holding the whole emulator job until CI gives up.
    @get:Rule(order = 1)
    val timeout: Timeout = Timeout.builder()
        .withTimeout(4L, TimeUnit.MINUTES)
        .withLookingForStuckThread(true)
        .build()

    @Test
    fun theEndOfARunCountsDownAndTheNextHymnKeepsScrolling() {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        runBlocking {
            assertNull("startup import failed", container.awaitStartupImport().importError)
        }
        val name = "Auto-advance ${System.currentTimeMillis()}"
        val setlistId = runBlocking {
            val id = container.repository.createSetlist(name)
            container.repository.addToSetlist(id, EntryKey(BOOK_ID, 1))
            container.repository.addToSetlist(id, EntryKey(BOOK_ID, 2))
            id
        }
        try {
            var number by mutableIntStateOf(1)
            composeRule.setContent {
                KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                    ReaderScreen(
                        container = container,
                        settings = UserSettings(
                            keepScreenOn = false,
                            autoScrollDurationSec = 30,
                            autoScrollDelaySec = 0,
                            setlistAutoAdvance = true,
                        ),
                        bookId = BOOK_ID,
                        number = number,
                        setlistId = setlistId,
                        onBack = {},
                        onOpenHymn = { _, n -> number = n },
                    )
                }
            }
            composeRule.waitUntilExactlyOneExists(hasContentDescription("Hymn 1, go to number"), TIMEOUT_MS)
            composeRule.waitUntilAtLeastOneExists(hasText("1 of 2 · $name"), TIMEOUT_MS)

            // The running page asks for every frame: drive the clock by hand.
            composeRule.mainClock.autoAdvance = false
            composeRule.onNodeWithContentDescription(START).performClick()
            // Jump to the end rather than playing 30 s of frames (slow
            // emulators took minutes). The jump is not animated, so it needs
            // no frames while the clock is held, and it is no finger, so the
            // run goes on and ends at the bottom.
            composeRule.onNode(hasScrollToIndexAction()).performScrollToKey(READER_END_TEST_TAG)
            pumpUntil { exists(COUNTDOWN) }
            composeRule.onNode(COUNTDOWN).performClick()
            pumpUntil { number == 2 && exists(hasContentDescription(PAUSE)) }
            // Pause the new run, so nothing asks for frames any more.
            composeRule.onNodeWithContentDescription(PAUSE).performClick()
            pumpUntil { !exists(hasContentDescription(PAUSE)) }
        } finally {
            // The clock stays held: a run still going (after a failure) would
            // otherwise make the rule's teardown play it out frame by frame.
            // A hand-off not taken (after a failure) must not start a later
            // test's hymn scrolling by itself.
            SetlistAutoAdvance.pending = null
            runBlocking { container.repository.deleteSetlist(setlistId) }
        }
    }

    private fun exists(matcher: SemanticsMatcher): Boolean =
        composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    /** Moves the test clock on a quarter second at a time until [done]. */
    private fun pumpUntil(done: () -> Boolean) {
        val giveUp = System.currentTimeMillis() + PUMP_TIMEOUT_MS
        while (!done()) {
            check(System.currentTimeMillis() < giveUp) { "timed out" }
            composeRule.mainClock.advanceTimeBy(250L)
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val PUMP_TIMEOUT_MS = 120_000L
        const val BOOK_ID = "houbungla"
        const val START = "Start auto-scroll"
        const val PAUSE = "Pause auto-scroll"
        val COUNTDOWN_TEXT = Regex("""Next in \d+ s""")
        val COUNTDOWN = SemanticsMatcher("text is \"Next in n s\"") { node ->
            node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { COUNTDOWN_TEXT.matches(it.text) }
        }
    }
}
