package com.kukilabu.ui

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.MainActivity
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.model.EntryKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Settings tab (see docs/DECISIONS.md): a line spacing button
 * changes the Preview at once, and Reset to default puts the reading
 * settings back while favourites, setlists and history stay. Settings
 * and user.db persist on a reused emulator, so each test restores what
 * it changed. No sleeps — every step waits on semantics.
 */
@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val container get() = (composeRule.activity.application as KukiLabuApp).container

    @Test
    fun lineSpacingButtonUpdatesThePreview() {
        val before = runBlocking { container.settingsStore.settings.first().readerLineHeightStep }
        try {
            openSettings()
            // The buttons sit in their own sideways scroller, and performScrollTo
            // only moves the nearest one: bring the row below them into view on
            // the page first, which puts the buttons on screen too.
            composeRule.onNodeWithText("Keep screen on").performScrollTo()
            composeRule.onNodeWithText("1.8×").performClick()
            composeRule.waitUntilExactlyOneExists(hasText(" sp · 1.8×", substring = true), TIMEOUT_MS)
            composeRule.onNodeWithText("1.3×").performClick()
            composeRule.waitUntilExactlyOneExists(hasText(" sp · 1.3×", substring = true), TIMEOUT_MS)
        } finally {
            runBlocking { container.settingsStore.setLineHeightStep(before) }
        }
    }

    @Test
    fun resetKeepsFavouritesSetlistsAndHistory() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        val repo = container.repository
        val store = container.settingsStore
        val key = EntryKey(BOOK_ID, 1)
        val setlistName = "Reset keeps ${System.currentTimeMillis()}"
        val wasFavourite = runBlocking { repo.isFavourite(key).first() }
        val setlistId = runBlocking {
            repo.setFavourite(key, true)
            repo.recordView(key)
            store.setLineHeightStep(2)
            repo.createSetlist(setlistName).also { repo.addToSetlist(it, key) }
        }
        try {
            openSettings()
            composeRule.onNodeWithText(RESET_BUTTON).performScrollTo().performClick()
            composeRule.waitUntilExactlyOneExists(hasText(RESET_PROMISE, substring = true), TIMEOUT_MS)
            composeRule.onNodeWithText(RESET_ACTION).performClick()
            composeRule.waitUntil(TIMEOUT_MS) {
                runBlocking { store.settings.first().readerLineHeightStep } == UserSettings().readerLineHeightStep
            }

            runBlocking {
                assertTrue(repo.favouriteKeys().first().contains(key))
                assertTrue(repo.historyKeys().first().contains(key))
                val setlist = repo.setlists().first().single { it.id == setlistId }
                assertEquals(setlistName, setlist.name)
                assertEquals(listOf(key), repo.setlistEntries(setlistId).first())
            }
        } finally {
            runBlocking {
                repo.deleteSetlist(setlistId)
                repo.setFavourite(key, wasFavourite)
            }
        }
    }

    private fun openSettings() {
        composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitUntilExactlyOneExists(hasText("PREVIEW"), TIMEOUT_MS)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_ID = "houbungla"
        const val BOOK_TITLE = "Houbungla"
        const val RESET_BUTTON = "Reset to default"
        const val RESET_PROMISE = "Your favourites, setlists and history stay."
        const val RESET_ACTION = "Reset"
    }
}
