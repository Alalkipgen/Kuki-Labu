package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Arming test (docs/PLAN.md, reader): the reader at its most
 * extreme settings — the largest text step under a 200% system
 * font scale (an effective ~68 sp) — must still compose and show
 * the hymn's title and first line. This is the device class the
 * app exists for (elder singers, system font turned all the way
 * up); a crash or a clipped-away title here is a release blocker,
 * and only a test that renders it can catch it.
 *
 * The wait is two-staged so a failure says where it stuck: the
 * data load is probed directly first, then the test waits for
 * the reader's loading text to leave the screen (the hymn
 * arrived), and only then for the title itself (the hymn
 * composed at the extreme scale). On a timeout the semantics
 * tree goes to the log under the ReaderArmingTest tag.
 */
@RunWith(AndroidJUnit4::class)
class ReaderArmingTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun readerAtMaxTextAndFontScaleStillShowsTheHymn() {
        val app = ApplicationProvider.getApplicationContext<KukiLabuApp>()
        val container = app.container
        // Same first-launch import MainActivity performs.
        runBlocking {
            val current = container.settingsStore.settings.first()
            val pack = container.loadBundledPack()
            if (container.repository.importIfNewer(pack, current.importedDataVersion)) {
                container.settingsStore.setImportedDataVersion(pack.dataVersion)
            }
        }
        // Probe the data load on its own: the reader can only show
        // what the repository returns for this key.
        val loaded = runBlocking { container.repository.hymnByNumber("houbungla", 1) }
        assertNotNull("the repository returned no hymn for houbungla 1", loaded)
        assertEquals(HYMN_TITLE, loaded!!.text.title)
        val extreme = UserSettings(readerTextStep = 5, keepScreenOn = false)
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                KukiLabuTheme(choice = com.kukilabu.data.prefs.ThemeChoice.LIGHT, systemDark = false) {
                    ReaderScreen(
                        container, extreme, "houbungla", 1,
                        onBack = {}, onOpenHymn = { _, _ -> },
                    )
                }
            }
        }
        try {
            // Stage one: the loading text leaves — the hymn arrived.
            composeRule.waitUntil(TIMEOUT_MS) {
                composeRule.onAllNodesWithText(LOADING_TEXT).fetchSemanticsNodes().isEmpty()
            }
            // Stage two: the hymn composed at the extreme scale.
            // This waits for at least one match rather than exactly
            // one: with the title on screen the exactly-one wait
            // still timed out in CI, while the tree printed below
            // showed the title composed — the count, not the
            // content, is what never settled.
            composeRule.waitUntil(TIMEOUT_MS) {
                composeRule.onAllNodesWithText(HYMN_TITLE, substring = true).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (t: Throwable) {
            android.util.Log.d(
                "ReaderArmingTest",
                "title matches at failure: " +
                    composeRule.onAllNodesWithText(HYMN_TITLE, substring = true).fetchSemanticsNodes().size,
            )
            composeRule.onRoot().printToLog("ReaderArmingTest")
            throw t
        }
        composeRule.onNodeWithText(HYMN_TITLE, substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(FIRST_LINE).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val LOADING_TEXT = "Loading…"
        const val HYMN_TITLE = "LEISET CHUNGA CHENG MIJOUSEN"
        const val FIRST_LINE = "Leiset chunga cheng mijousen"
    }
}
