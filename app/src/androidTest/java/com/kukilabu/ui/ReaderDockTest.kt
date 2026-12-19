package com.kukilabu.ui

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.AutoScrollButtons
import com.kukilabu.domain.LyricsPlayerDockStyle
import com.kukilabu.domain.NavButtonStyle
import com.kukilabu.domain.PlayButtonStyle
import com.kukilabu.ui.reader.DOCK_POD_TEST_TAG
import com.kukilabu.ui.reader.DockMode
import com.kukilabu.ui.reader.ReaderDock
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.reader.SetlistAutoAdvance
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The lyrics page dock: ▶ turns ♥ · ⏮ · ▶ · ⏭ · ⛶ into − · ⏮ · ❚❚ · ⏭ · +,
 * with the top bar out of the way and no caption; − and + change the
 * run's length and show the new total for a moment; pausing shows
 * ♥ · ⏮ · ▶ · ⏭ · ■, and ■ Stop brings the normal dock back. ⏭ during a
 * run opens the next hymn, and the run starts there after the countdown.
 * Every Next / Previous and Play / Pause / Stop style keeps the buttons'
 * sizes, their dimmed state and their taps, and every dock style its
 * buttons; Split 3-Pod's pods are one height. Skip icons put replay 10
 * and forward 10 beside ❚❚ for the same − and + jobs.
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
        composeRule.waitUntilExactlyOneExists(hasContentDescription(PREV), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasContentDescription(NEXT), TIMEOUT_MS)
        composeRule.onNodeWithContentDescription(FOCUS).assertExists()

        // The running page asks for every frame, so the test drives the
        // clock itself; otherwise "idle" would wait for the run to end.
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription(START).performClick()
        composeRule.mainClock.advanceTimeBy(STEP_MS)
        composeRule.onNodeWithContentDescription(PAUSE).assertExists()
        composeRule.onNodeWithContentDescription(PREV).assertExists()
        composeRule.onNodeWithContentDescription(NEXT).assertExists()
        assertTrue(
            "the top bar steps aside while the page scrolls",
            composeRule.onAllNodesWithContentDescription(MORE).fetchSemanticsNodes().isEmpty(),
        )
        assertTrue("no caption above a running dock", noneWith(TOTAL))
        composeRule.onNodeWithContentDescription(FASTER).performClick()
        composeRule.mainClock.advanceTimeBy(STEP_MS)
        composeRule.onNodeWithContentDescription("$TOTAL 2:20").assertExists()
        composeRule.onNodeWithContentDescription(SLOWER).performClick()
        composeRule.mainClock.advanceTimeBy(STEP_MS)
        composeRule.onNodeWithContentDescription("$TOTAL 2:30").assertExists()
        composeRule.mainClock.advanceTimeBy(2 * STEP_MS)
        assertTrue("the new total goes away again", noneWith(TOTAL))

        composeRule.onNodeWithContentDescription(PAUSE).performClick()
        composeRule.mainClock.advanceTimeBy(STEP_MS)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntilExactlyOneExists(hasContentDescription(RESUME), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasContentDescription(MORE), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasContentDescription(FAV_ADD_OR_REMOVE, substring = true), TIMEOUT_MS)
        assertTrue("paused, Stop takes the place of focus mode", noneWith(FOCUS))

        composeRule.onNodeWithContentDescription(STOP).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription(START), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasContentDescription(FOCUS), TIMEOUT_MS)
    }

    @Test
    fun theNextHymnButtonKeepsARunGoing() {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        runBlocking { assertNull("startup import failed", container.awaitStartupImport().importError) }
        var number by mutableIntStateOf(2)
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                ReaderScreen(
                    container = container,
                    settings = UserSettings(keepScreenOn = false, autoScrollDurationSec = 150, autoScrollDelaySec = 2),
                    bookId = "houbungla",
                    number = number,
                    onBack = {},
                    onOpenHymn = { _, n -> number = n },
                )
            }
        }
        composeRule.waitUntilExactlyOneExists(hasContentDescription(NEXT), TIMEOUT_MS)
        try {
            composeRule.mainClock.autoAdvance = false
            composeRule.onNodeWithContentDescription(START).performClick()
            // Until the idle dock has faded out, ⏭ is on both docks.
            pumpUntil { !noneWith("Starting in 2") && countOf(NEXT) == 1 }
            composeRule.onNodeWithContentDescription(NEXT).performClick()
            pumpUntil { number == 3 && !noneWith("Starting in") && !noneWith(PAUSE) }
            pumpUntil { noneWith("Starting in") }
            // Pause the new run, so nothing asks for frames any more.
            composeRule.onNodeWithContentDescription(PAUSE).performClick()
            pumpUntil { noneWith(PAUSE) }
        } finally {
            // A hand-off not taken (after a failure) must not start a later test's hymn scrolling.
            SetlistAutoAdvance.pending = null
        }
    }

    @Test
    fun nextKeepsItsSoftDiscWhenTheNextHymnTurnsUp() {
        // Reading the button's pixels needs PixelCopy for a window (API 26);
        // the API 24 emulator skips this check.
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        // The lyrics page knows its neighbours a moment after it opens:
        // ⏭ starts dimmed and turns on, and must keep its disc.
        var next by mutableStateOf<Int?>(null)
        showDock(mode = { DockMode.IDLE }, next = { next }, uiStyle = UiStyle.AMOLED_MINT)
        composeRule.waitForIdle()
        next = 3
        composeRule.waitForIdle()
        val button = composeRule.onNodeWithContentDescription(NEXT).assertIsEnabled().captureToImage().toPixelMap()
        val px = with(composeRule.density) { 1.dp.toPx() }
        // Inside the disc, beside the icon, against the dock in the button's corner.
        val inside = button[(6 * px).toInt(), (24 * px).toInt()]
        val dock = button[(1 * px).toInt(), (1 * px).toInt()]
        assertTrue(
            "⏭ has no disc: %s inside, %s on the dock".format(inside, dock),
            inside.red - dock.red > DISC_STEP && inside.green - dock.green > DISC_STEP,
        )
    }

    @Test
    fun everyButtonStyleKeepsItsSizesAndTaps() {
        var nav by mutableStateOf(NavButtonStyle.SOFT_DISC)
        var play by mutableStateOf(PlayButtonStyle.SPOTIFY_CIRCLE)
        var stops = 0
        var nexts = 0
        showDock(nav = { nav }, play = { play }, onNext = { nexts++ }, onStop = { stops++ })
        for (n in NavButtonStyle.entries) for (p in PlayButtonStyle.entries) {
            nav = n
            play = p
            composeRule.waitForIdle()
            // No hymn before this one: ⏮ is dimmed and does nothing.
            composeRule.onNodeWithContentDescription(PREV_NONE).assertIsNotEnabled().assertWidthIsEqualTo(48.dp)
            composeRule.onNodeWithContentDescription(NEXT).assertIsEnabled().assertWidthIsEqualTo(48.dp).performClick()
            composeRule.onNodeWithContentDescription(RESUME).assertWidthIsEqualTo(56.dp)
            // ■ is the play button's smaller twin, still a 48 dp target.
            composeRule.onNodeWithContentDescription(STOP).assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp).performClick()
        }
        val combinations = NavButtonStyle.entries.size * PlayButtonStyle.entries.size
        assertEquals(combinations, nexts)
        assertEquals(combinations, stops)
    }

    @Test
    fun connectedJoinsPreviousPlayAndNext() {
        var nav by mutableStateOf(NavButtonStyle.ACCENT_RING)
        showDock(nav = { nav }, width = { ORDINARY_SCREEN })
        fun gaps(): Pair<Float, Float> {
            val prev = composeRule.onNodeWithContentDescription(PREV_NONE).fetchSemanticsNode().boundsInRoot
            val play = composeRule.onNodeWithContentDescription(RESUME).fetchSemanticsNode().boundsInRoot
            val next = composeRule.onNodeWithContentDescription(NEXT).fetchSemanticsNode().boundsInRoot
            return (play.left - prev.right) to (next.left - play.right)
        }
        composeRule.waitForIdle()
        val four = with(composeRule.density) { 4.dp.toPx() }
        val (before, after) = gaps()
        // One group: 4 dp between ⏮ ▶ ⏭.
        assertEquals(four, before, 1.5f)
        assertEquals(four, after, 1.5f)
        // The other styles spread the three across the dock.
        nav = NavButtonStyle.SOFT_DISC
        composeRule.waitForIdle()
        assertTrue("Soft Disc spreads the buttons", gaps().first > four * 2)
    }

    @Test
    fun everyDockStyleKeepsItsButtonsAndSplitPodsAreOneHeight() {
        var dock by mutableStateOf(LyricsPlayerDockStyle.FLOATING_GLASS)
        var width by mutableStateOf(NARROW_SCREEN)
        showDock(dock = { dock }, width = { width })
        // A 320 dp screen (Android's narrowest phone) shrinks the pods, never the buttons.
        for ((screen, podDp) in listOf(NARROW_SCREEN to 58.dp, ORDINARY_SCREEN to 64.dp)) {
            width = screen
            for (d in LyricsPlayerDockStyle.entries) {
                dock = d
                composeRule.waitForIdle()
                composeRule.onNodeWithContentDescription(RESUME).assertWidthIsEqualTo(56.dp)
                composeRule.onNodeWithContentDescription(NEXT).assertWidthIsEqualTo(48.dp)
                composeRule.onNodeWithContentDescription(STOP).assertWidthIsEqualTo(48.dp)
                val pods = composeRule.onAllNodesWithTag(DOCK_POD_TEST_TAG).fetchSemanticsNodes()
                if (d == LyricsPlayerDockStyle.SPLIT_THREE_POD) {
                    assertEquals("heart · player · Stop", 3, pods.size)
                    val podPx = with(composeRule.density) { podDp.roundToPx() }
                    assertEquals("$screen: the three pods are one height", listOf(podPx, podPx, podPx), pods.map { it.size.height })
                    assertEquals("$screen: the side pods are round", pods.first().size.height, pods.first().size.width)
                } else {
                    assertTrue("$d has no pods", pods.isEmpty())
                }
            }
        }
    }

    @Test
    fun skipIconsPutReplayAndForwardBesidePause() {
        var mode by mutableStateOf(DockMode.RUNNING)
        var buttons by mutableStateOf(AutoScrollButtons.SKIP)
        var fasters = 0
        var slowers = 0
        showDock(
            mode = { mode },
            buttons = { buttons },
            onFaster = { fasters++ },
            onSlower = { slowers++ },
            width = { ORDINARY_SCREEN },
        )
        composeRule.waitForIdle()
        fun leftToRight(vararg descriptions: String): List<String> =
            descriptions.sortedBy { composeRule.onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot.left }
        // Music player order: ⏮ · replay 10 · ❚❚ · forward 10 · ⏭, the same − and + jobs.
        val skip = listOf(PREV_NONE, FASTER, PAUSE, SLOWER, NEXT)
        assertEquals(skip, leftToRight(*skip.toTypedArray()))
        composeRule.onNodeWithContentDescription(FASTER).assertWidthIsEqualTo(48.dp).performClick()
        composeRule.onNodeWithContentDescription(SLOWER).assertWidthIsEqualTo(48.dp).performClick()
        assertEquals(1, fasters)
        assertEquals(1, slowers)
        // − / + stays − · ⏮ · ❚❚ · ⏭ · +.
        buttons = AutoScrollButtons.PLUS_MINUS
        composeRule.waitForIdle()
        val plusMinus = listOf(FASTER, PREV_NONE, PAUSE, NEXT, SLOWER)
        assertEquals(plusMinus, leftToRight(*plusMinus.toTypedArray()))
        // Paused looks the same either way: ♥ · ⏮ · ▶ · ⏭ · ■.
        buttons = AutoScrollButtons.SKIP
        mode = DockMode.PAUSED
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(STOP).assertExists()
        assertTrue("no faster / slower while paused", noneWith(FASTER) && noneWith(SLOWER))
    }

    /** The dock alone, paused unless [mode] says otherwise: no hymn before this one, hymn 3 after it. */
    private fun showDock(
        mode: () -> DockMode = { DockMode.PAUSED },
        buttons: () -> AutoScrollButtons = { AutoScrollButtons.PLUS_MINUS },
        dock: () -> LyricsPlayerDockStyle = { LyricsPlayerDockStyle.FLOATING_GLASS },
        nav: () -> NavButtonStyle = { NavButtonStyle.SOFT_DISC },
        play: () -> PlayButtonStyle = { PlayButtonStyle.SPOTIFY_CIRCLE },
        onNext: () -> Unit = {},
        onStop: () -> Unit = {},
        onFaster: () -> Unit = {},
        onSlower: () -> Unit = {},
        width: () -> Dp? = { null },
        next: () -> Int? = { 3 },
        uiStyle: UiStyle = UiStyle.LIQUID_GLASS,
    ) {
        composeRule.setContent {
            KukiLabuTheme(uiStyle = uiStyle, choice = ThemeChoice.LIGHT, systemDark = false) {
                // A set width stands in for a screen that wide, whatever the test device is.
                Box(width()?.let { Modifier.requiredWidth(it) } ?: Modifier) {
                    ReaderDock(
                        mode = mode(),
                        dockStyle = dock(),
                        playButtonStyle = play(),
                        navButtonStyle = nav(),
                        autoScrollButtons = buttons(),
                        isFavourite = false,
                        prevNumber = null,
                        nextNumber = next(),
                        durationSec = 150,
                        remainingSec = 90,
                        countdownSec = 0,
                        progress = { 0.4f },
                        onToggleFavourite = {},
                        onPrev = {},
                        onNext = onNext,
                        onPlay = {},
                        onPause = {},
                        onStop = onStop,
                        onFaster = onFaster,
                        onSlower = onSlower,
                        onEnterFocus = {},
                    )
                }
            }
        }
    }

    private fun countOf(description: String): Int =
        composeRule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    private fun noneWith(description: String): Boolean =
        composeRule.onAllNodesWithContentDescription(description, substring = true).fetchSemanticsNodes().isEmpty()

    /** Moves the test clock on a quarter second at a time until [done]. */
    private fun pumpUntil(done: () -> Boolean) {
        val giveUp = System.currentTimeMillis() + TIMEOUT_MS * 4
        while (!done()) {
            check(System.currentTimeMillis() < giveUp) { "timed out" }
            composeRule.mainClock.advanceTimeBy(250L)
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        /** Soft Disc's white at 10 % lifts AMOLED Mint's near-black dock by about 0.1. */
        const val DISC_STEP = 0.04f
        const val STEP_MS = 1_000L
        const val FIRST_LINE = "Eisem'a eihuhhing pau chu vahchoijun"
        const val START = "Start auto-scroll"
        const val PAUSE = "Pause auto-scroll"
        const val RESUME = "Resume auto-scroll"
        const val STOP = "Stop auto-scroll"
        val NARROW_SCREEN = 320.dp
        val ORDINARY_SCREEN = 360.dp
        const val FASTER = "10 seconds faster"
        const val SLOWER = "10 seconds slower"
        const val MORE = "More options"
        const val PREV = "Previous hymn, 1"
        const val PREV_NONE = "Previous hymn"
        const val NEXT = "Next hymn, 3"
        const val FOCUS = "Focus mode"
        const val TOTAL = "Auto-scroll total"
        const val FAV_ADD_OR_REMOVE = "favourites"
    }
}
