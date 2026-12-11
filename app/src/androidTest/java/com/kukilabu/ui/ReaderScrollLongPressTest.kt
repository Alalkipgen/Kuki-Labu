package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies that slowly scrolling through lyrics (holding a finger down longer
 * than the ~400 ms long-press timeout while moving past touch slop) does NOT
 * open the verse-share / Copy dialog.
 */
@RunWith(AndroidJUnit4::class)
class ReaderScrollLongPressTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun slowScrollDoesNotOpenShareSectionDialog() {
        val app = ApplicationProvider.getApplicationContext<KukiLabuApp>()
        val container = app.container
        runBlocking {
            val current = container.settingsStore.settings.first()
            val pack = container.loadBundledPack()
            if (container.repository.importIfNewer(pack, current.importedDataVersion)) {
                container.settingsStore.setImportedDataVersion(pack.dataVersion)
            }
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
                )
            }
        }

        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(LOADING_TEXT).fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(FIRST_LINE).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText(FIRST_LINE).performTouchInput {
            val start = center
            down(start)
            // 16 steps * 50 ms = 800 ms finger-down (> 400 ms long-press timeout)
            // while moving 16 px per step past touchSlop early in the gesture.
            for (step in 1..16) {
                advanceEventTime(50L)
                moveTo(Offset(start.x, start.y - step * 16f))
            }
            up()
        }

        composeRule.waitForIdle()
        assertTrue(
            "Slow scroll must not open the verse-share dialog",
            composeRule.onAllNodesWithText(SHARE_SECTION_TITLE).fetchSemanticsNodes().isEmpty(),
        )
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val LOADING_TEXT = "Loading…"
        const val FIRST_LINE = "Leiset chunga cheng mijousen"
        const val SHARE_SECTION_TITLE = "Share this section"
    }
}
