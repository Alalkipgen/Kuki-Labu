package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.reader.READER_DOCK_TEST_TAG
import com.kukilabu.ui.reader.READER_END_TEST_TAG
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Houbungla 2 repeats its chorus after every verse. With Full chorus
 * off the first is shown in full and the repeats fold to a pill that
 * opens (and folds again) in place; Full chorus (on by default) shows
 * every repeat in full. The
 * lyrics end with the last verse, with no source line (D-56).
 */
@RunWith(AndroidJUnit4::class)
class ReaderChorusTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun showHymn2(settings: UserSettings) {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        runBlocking {
            assertNull("startup import failed", container.awaitStartupImport().importError)
        }
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                ReaderScreen(
                    container = container,
                    settings = settings,
                    bookId = "houbungla",
                    number = 2,
                    onBack = {},
                    onOpenHymn = { _, _ -> },
                )
            }
        }
        composeRule.waitUntilExactlyOneExists(hasContentDescription(LOADED), TIMEOUT_MS)
    }

    @Test
    fun repeatsFoldAndOpenInPlace() {
        showHymn2(UserSettings(keepScreenOn = false, repeatChorusFull = false))
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasContentDescription(FOLDED))
        // The dock floats over the lyrics, so keep the tap clear of it.
        composeRule.onAllNodesWithContentDescription(FOLDED).onFirst()
            .performScrollToAboveDock(composeRule, READER_DOCK_TEST_TAG)
            .performClick()
        composeRule.waitUntilAtLeastOneExists(hasContentDescription(FOLD), TIMEOUT_MS)
        composeRule.onAllNodesWithContentDescription(FOLD).onFirst()
            .performScrollToAboveDock(composeRule, READER_DOCK_TEST_TAG)
            .performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithContentDescription(FOLD).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun repeatChorusInFullShowsNoPills() {
        showHymn2(UserSettings(keepScreenOn = false, repeatChorusFull = true))
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(READER_END_TEST_TAG))
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithContentDescription(FOLDED).fetchSemanticsNodes().isEmpty())
        // The lyrics end with the last verse: no "Source: …" line (D-56).
        assertTrue(composeRule.onAllNodesWithText(SOURCE_PREFIX, substring = true).fetchSemanticsNodes().isEmpty())
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val FOLDED = "Chorus (folded)"
        const val FOLD = "Fold chorus"
        const val SOURCE_PREFIX = "Source: "
        const val LOADED = "Hymn 2, go to number"
    }
}
