package com.kukilabu.ui

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.reader.READER_PAGE_TEST_TAG
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The lyrics page's sideways swipe (D-68): a long drag or a fling turns
 * to the next or previous hymn, a short slow drag springs back, and the
 * first hymn has nothing before it.
 */
@RunWith(AndroidJUnit4::class)
class ReaderSwipeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Volatile private var opened: Pair<String, Int>? = null
    private val log = mutableListOf<String>()

    private fun diag(): String {
        val ctx = ApplicationProvider.getApplicationContext<KukiLabuApp>()
        val scale = Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val n = runBlocking { ctx.container.repository.neighbours(BOOK, 2) }
        return "scale=$scale nb=${n.first?.number}/${n.second?.number} events=" + synchronized(log) { log.joinToString(" ") }
    }

    private fun awaitOpened(expected: Pair<String, Int>) {
        runCatching { composeRule.waitUntil(5_000) { opened != null } }
        assertEquals(diag(), expected, opened)
    }

    private fun showReader(number: Int) {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        runBlocking {
            assertNull("startup import failed", container.awaitStartupImport().importError)
        }
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
              Box(Modifier.pointerInput(Unit) {
                  awaitPointerEventScope {
                      while (true) {
                          val e = awaitPointerEvent(PointerEventPass.Main)
                          val c = e.changes.firstOrNull() ?: continue
                          synchronized(log) {
                              if (log.size < 40) log.add("${e.type}@${c.position.x.toInt()},${c.position.y.toInt()}${if (c.isConsumed) "C" else ""}")
                          }
                      }
                  }
              }) {
                ReaderScreen(
                    container = container,
                    settings = UserSettings(keepScreenOn = false),
                    bookId = BOOK,
                    number = number,
                    onBack = {},
                    onOpenHymn = { book, n -> opened = book to n },
                )
              }
            }
        }
        composeRule.waitUntilExactlyOneExists(hasContentDescription("Hymn $number, go to number"), TIMEOUT_MS)
    }

    private fun drag(from: Float, to: Float, durationMillis: Long = 300) {
        composeRule.onNodeWithTag(READER_PAGE_TEST_TAG).performTouchInput {
            if (to < from) swipeLeft(startX = width * from, endX = width * to, durationMillis = durationMillis)
            else swipeRight(startX = width * from, endX = width * to, durationMillis = durationMillis)
        }
    }

    @Test
    fun aLongDragLeftOpensTheNextHymn() {
        showReader(2)
        drag(0.85f, 0.25f)
        awaitOpened(BOOK to 3)
    }

    @Test
    fun aLongDragRightOpensThePreviousHymn() {
        showReader(2)
        drag(0.15f, 0.75f)
        awaitOpened(BOOK to 1)
    }

    @Test
    fun diagEdgeTapOpensTheNextHymn() {
        showReader(2)
        composeRule.onNodeWithTag(READER_PAGE_TEST_TAG).performTouchInput { click(Offset(width * 0.9f, centerY)) }
        awaitOpened(BOOK to 3)
    }

    @Test
    fun diagMidDragLeftOpensTheNextHymn() {
        showReader(2)
        drag(0.7f, 0.1f)
        awaitOpened(BOOK to 3)
    }

    @Test
    fun aShortSlowDragSpringsBack() {
        showReader(2)
        drag(0.55f, 0.45f, durationMillis = 800)
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeRule.waitForIdle()
        assertNull(opened)
    }

    @Test
    fun theFirstHymnHasNothingBeforeIt() {
        showReader(1)
        drag(0.15f, 0.85f)
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeRule.waitForIdle()
        assertNull(opened)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val SETTLE_MS = 1_000L
        const val BOOK = "houbungla"
    }
}
