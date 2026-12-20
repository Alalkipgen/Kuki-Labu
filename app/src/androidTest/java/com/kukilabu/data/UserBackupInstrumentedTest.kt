package com.kukilabu.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.UserDb
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.prefs.SettingsSnapshot
import com.kukilabu.data.prefs.SettingsStore
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.Backup
import com.kukilabu.domain.model.EntryKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A backup written on one phone restores on another: favourites, history,
 * setlists, chords and settings come back, and restoring the same file
 * again adds nothing. A backup without settings leaves the phone's alone,
 * and a hymn's own auto-scroll time on the phone is kept. Each test puts
 * back the settings it changed.
 */
@RunWith(AndroidJUnit4::class)
class UserBackupInstrumentedTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
    private val settingsStore = SettingsStore(context)

    private fun <T> withRepository(block: suspend (HymnRepository) -> T): T = runBlocking {
        val json = Json { ignoreUnknownKeys = true }
        val hymnDb = Room.inMemoryDatabaseBuilder(context, HymnDb::class.java)
            .setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
        val userDb = Room.inMemoryDatabaseBuilder(context, UserDb::class.java)
            .setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
        try {
            block(HymnRepository(hymnDb, userDb, PackImporter(hymnDb, json), json))
        } finally {
            hymnDb.close()
            userDb.close()
        }
    }

    /** The looks and reading settings as they are now, read without changing them. */
    private suspend fun settingsNow(): SettingsSnapshot =
        settingsStore.resetAllToDefaults().also { settingsStore.restoreSettings(it) }

    @Test
    fun aBackupRestoresOnAnotherPhoneAndTwiceAddsNothing(): Unit = runBlocking {
        val before = settingsNow()
        val sunday = listOf(EntryKey("houbungla", 2), EntryKey("houbungla", 7))
        try {
            settingsStore.setTheme(ThemeChoice.DARK)
            val text = withRepository { old ->
                old.setFavourite(EntryKey("houbungla", 2), true)
                old.recordView(EntryKey("houbungla", 7))
                val id = old.createSetlist("Sunday")
                sunday.forEach { old.addToSetlist(id, it) }
                old.saveUserChords(EntryKey("houbungla", 2), "{key: G}\n[G]Amen\n")
                old.addToCollection(old.createCollection("Christmas")!!, EntryKey("houbungla", 9))
                UserBackup(old, settingsStore, clock = { 1_000 }).write()
            }
            settingsStore.setTheme(ThemeChoice.LIGHT)

            withRepository { fresh ->
                val backup = UserBackup(fresh, settingsStore)
                val first = backup.restore(text) as UserBackup.Outcome.Done
                assertEquals(2, first.restored.favourites)
                assertEquals(1, first.restored.collections)
                assertEquals(1, first.restored.history)
                assertEquals(1, first.restored.setlists)
                assertEquals(1, first.restored.chords)
                assertTrue(first.restored.settings >= 1)
                assertEquals(listOf(EntryKey("houbungla", 2), EntryKey("houbungla", 9)), fresh.favouriteKeys().first())
                val christmas = fresh.collections().first().single()
                assertEquals("Christmas", christmas.name)
                assertEquals(listOf(EntryKey("houbungla", 9)), fresh.collectionEntries(christmas.id).first())
                assertEquals(listOf(EntryKey("houbungla", 7)), fresh.historyKeys().first())
                val setlist = fresh.setlists().first().single()
                assertEquals("Sunday", setlist.name)
                assertEquals(sunday, fresh.setlistEntries(setlist.id).first())
                assertEquals("{key: G}\n[G]Amen\n", fresh.userChords(EntryKey("houbungla", 2)).first())
                assertEquals(ThemeChoice.DARK, settingsStore.settings.first().theme)

                val again = backup.restore(text) as UserBackup.Outcome.Done
                assertEquals(Backup.Restored(settings = again.restored.settings), again.restored)
                assertEquals(1, fresh.setlists().first().size)
                assertEquals(1, fresh.collections().first().size)
                // A collection's hymns become favourites even when the file lists them only there.
                val handMade = """{"app":"kuki-labu","format":2,"collections":[{"name":"CHRISTMAS","entries":[{"book":"houbungla","number":11}]}]}"""
                val third = backup.restore(handMade) as UserBackup.Outcome.Done
                assertEquals(1, third.restored.collections)
                assertEquals(1, third.restored.favourites)
                assertTrue(EntryKey("houbungla", 11) in fresh.favouriteKeys().first())
                assertEquals(listOf(christmas.id), fresh.collections().first().map { it.id })
                assertEquals(UserBackup.Outcome.NotABackup, backup.restore("{}"))
            }
        } finally {
            settingsStore.restoreSettings(before)
        }
    }

    @Test
    fun aBackupWithoutSettingsLeavesThePhonesAloneAndOwnTimesStay(): Unit = runBlocking {
        val before = settingsNow()
        try {
            settingsStore.setTheme(ThemeChoice.DARK)
            settingsStore.setSongAutoScrollSec("houbungla", 2, 120)
            withRepository { phone ->
                val backup = UserBackup(phone, settingsStore)
                val noSettings = """{"app":"kuki-labu","format":1,"favourites":[{"book":"houbungla","number":2}]}"""
                val done = backup.restore(noSettings) as UserBackup.Outcome.Done
                assertEquals(Backup.Restored(favourites = 1), done.restored)
                assertEquals(ThemeChoice.DARK, settingsStore.settings.first().theme)

                val withTimes = """{"app":"kuki-labu","format":1,"settings":{"theme":"LIGHT",""" +
                    """"per_song_auto_scroll":"houbungla:2=300\nladeilhen:3=90"}}"""
                backup.restore(withTimes) as UserBackup.Outcome.Done
                val now = settingsStore.settings.first()
                assertEquals(ThemeChoice.LIGHT, now.theme)
                assertEquals(120, now.perSongAutoScrollSec["houbungla:2"])
                assertEquals(90, now.perSongAutoScrollSec["ladeilhen:3"])
            }
        } finally {
            settingsStore.restoreSettings(before)
        }
    }

    @Test
    fun settingsThisAppDoesNotKnowChangeNothingAndOwnTimesStay(): Unit = runBlocking {
        val before = settingsNow()
        try {
            settingsStore.setTheme(ThemeChoice.DARK)
            settingsStore.setSongAutoScrollSec("houbungla", 2, 120)
            // Only names from a newer app, or known names with the wrong type.
            val unknown = mapOf("future_setting" to true, "theme" to 5, "keep_screen_on" to "yes")
            assertEquals(0, settingsStore.restoreBackupValues(unknown))
            assertEquals(ThemeChoice.DARK, settingsStore.settings.first().theme)
            assertEquals(120, settingsStore.settings.first().perSongAutoScrollSec["houbungla:2"])

            // A backup without per-hymn times keeps the phone's.
            assertEquals(1, settingsStore.restoreBackupValues(mapOf("theme" to "LIGHT")))
            val now = settingsStore.settings.first()
            assertEquals(ThemeChoice.LIGHT, now.theme)
            assertEquals(120, now.perSongAutoScrollSec["houbungla:2"])

            // So does one whose per-hymn times are not text.
            assertEquals(1, settingsStore.restoreBackupValues(mapOf("theme" to "DARK", "per_song_auto_scroll" to 5)))
            assertEquals(120, settingsStore.settings.first().perSongAutoScrollSec["houbungla:2"])
        } finally {
            settingsStore.restoreSettings(before)
        }
    }
}
