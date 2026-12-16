package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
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
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * In a setlist the reader shows a banner above the lyrics; focus mode
 * takes it out. The verse being read must stay on screen — with unkeyed
 * items the list kept its index and jumped one verse ahead. The banner
 * itself arrives after the first frame and must still open in view,
 * below the top bar.
 */
@RunWith(AndroidJUnit4::class)
class ReaderFocusKeepsPlaceTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun focusModeKeepsTheVerseBeingRead() {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        runBlocking {
            assertNull("startup import failed", container.awaitStartupImport().importError)
        }
        val name = "Focus ${System.currentTimeMillis()}"
        val setlistId = runBlocking {
            val id = container.repository.createSetlist(name)
            container.repository.addToSetlist(id, EntryKey(BOOK_ID, LONG_HYMN))
            container.repository.addToSetlist(id, EntryKey(BOOK_ID, 1))
            id
        }
        try {
            composeRule.setContent {
                KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                    ReaderScreen(
                        container = container,
                        // Large text, so one verse fills most of the screen.
                        settings = UserSettings(keepScreenOn = false, customTextSizeSp = 40),
                        bookId = BOOK_ID,
                        number = LONG_HYMN,
                        setlistId = setlistId,
                        onBack = {},
                        onOpenHymn = { _, _ -> },
                    )
                }
            }
            composeRule.waitUntilAtLeastOneExists(hasText("1 of 2 · $name"), TIMEOUT_MS)

            composeRule.onNode(hasScrollToIndexAction()).performScrollToKey("verse/2")
            composeRule.onNode(hasContentDescription(VERSE_3)).assertIsDisplayed()

            composeRule.onNodeWithContentDescription(FOCUS_ENTER).performClick()
            composeRule.waitUntilExactlyOneExists(hasContentDescription(FOCUS_EXIT), TIMEOUT_MS)
            composeRule.waitForIdle()
            composeRule.onNode(hasContentDescription(VERSE_3)).assertIsDisplayed()
        } finally {
            runBlocking { container.repository.deleteSetlist(setlistId) }
        }
    }

    @Test
    fun setlistBannerOpensBelowTheTopBar() {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        runBlocking {
            assertNull("startup import failed", container.awaitStartupImport().importError)
        }
        val name = "Banner ${System.currentTimeMillis()}"
        val setlistId = runBlocking {
            val id = container.repository.createSetlist(name)
            container.repository.addToSetlist(id, EntryKey(BOOK_ID, 1))
            container.repository.addToSetlist(id, EntryKey(BOOK_ID, LONG_HYMN))
            id
        }
        try {
            composeRule.setContent {
                KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                    ReaderScreen(
                        container = container,
                        settings = UserSettings(keepScreenOn = false),
                        bookId = BOOK_ID,
                        number = 1,
                        setlistId = setlistId,
                        onBack = {},
                        onOpenHymn = { _, _ -> },
                    )
                }
            }
            val banner = hasText("1 of 2 · $name")
            composeRule.waitUntilAtLeastOneExists(banner, TIMEOUT_MS)
            composeRule.waitForIdle()

            val bannerTop = composeRule.onNode(banner).getUnclippedBoundsInRoot().top
            val barBottom = composeRule.onNodeWithContentDescription(BACK).getUnclippedBoundsInRoot().bottom
            assertTrue("banner top $bannerTop is under the top bar (ends at $barBottom)", bannerTop >= barBottom)
        } finally {
            runBlocking { container.repository.deleteSetlist(setlistId) }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_ID = "houbungla"
        const val LONG_HYMN = 3 // five verses
        const val VERSE_3 = "Verse 3"
        const val FOCUS_ENTER = "Focus mode"
        const val FOCUS_EXIT = "Exit focus mode"
        const val BACK = "Back"
    }
}
