package com.kukilabu.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.UserDb
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.prefs.SettingsStore
import com.kukilabu.domain.Backup
import com.kukilabu.domain.SyncFile
import com.kukilabu.domain.SyncMerge
import com.kukilabu.domain.model.EntryKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The phone's side of a Drive sync: its rows read as the sync file holds
 * them, a merge's changes written back (a setlist found by its shared ID,
 * hymns in order), nothing written when the reader changed something
 * while the sync was out, and a setlist saved during a read is read
 * whole or not at all. Each test puts back the settings it changed.
 */
@RunWith(AndroidJUnit4::class)
class SyncRowsInstrumentedTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
    private val settingsStore = SettingsStore(context)

    private fun key(n: Int) = EntryKey("houbungla", n)
    private fun e(n: Int) = Backup.Entry("houbungla", n)

    private fun <T> withRows(block: suspend (HymnRepository, SyncRows) -> T): T = runBlocking {
        val json = Json { ignoreUnknownKeys = true }
        val hymnDb = Room.inMemoryDatabaseBuilder(context, HymnDb::class.java)
            .setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
        val userDb = Room.inMemoryDatabaseBuilder(context, UserDb::class.java)
            .setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
        val before = settingsStore.resetAllToDefaults().also { settingsStore.restoreSettings(it) }
        try {
            val repository = HymnRepository(hymnDb, userDb, PackImporter(hymnDb, json), json)
            block(repository, SyncRows(repository, settingsStore))
        } finally {
            settingsStore.restoreSettings(before)
            hymnDb.close()
            userDb.close()
        }
    }

    @Test
    fun thePhonesRowsReadAsTheSyncFileHoldsThem(): Unit = withRows { repo, rows ->
        repo.setFavourite(key(2), true)
        val sunday = repo.createSetlist("Sunday")
        repo.addToSetlist(sunday, key(7))
        repo.addToSetlist(sunday, key(2))
        repo.saveUserChords(key(2), "[G]Amen")
        settingsStore.setSongAutoScrollSec("houbungla", 2, 200)

        val read = rows.read()
        assertEquals(listOf(2), read.favourites.map { it.number })
        val setlist = read.setlists.single()
        assertEquals("Sunday", setlist.name)
        assertEquals(listOf(e(7), e(2)), setlist.entries)
        assertTrue(setlist.id.isNotBlank())
        assertEquals(listOf("[G]Amen"), read.chords.map { it.chordPro })
        assertTrue(SyncFile.AutoScroll("houbungla", 2, 200) in read.autoScroll)
    }

    @Test
    fun aMergesChangesAreWrittenAndASetlistIsFoundByItsSharedId(): Unit = withRows { repo, rows ->
        repo.setFavourite(key(1), true)
        repo.setFavourite(key(2), true)
        repo.addToSetlist(repo.createSetlist("Sunday"), key(1))
        repo.addToSetlist(repo.createSetlist("Old"), key(3))
        repo.saveUserChords(key(2), "[G]Amen")
        settingsStore.setSongAutoScrollSec("houbungla", 1, 100)
        val read = rows.read()
        val sunday = read.setlists.first { it.name == "Sunday" }
        val old = read.setlists.first { it.name == "Old" }

        val changes = SyncMerge.PhoneChanges(
            favouritesAdded = listOf(SyncFile.Favourite("houbungla", 3, 5)),
            favouritesRemoved = listOf(key(1)),
            setlistsSaved = listOf(
                sunday.copy(name = "Sunday AM", entries = listOf(e(4), e(1))),
                SyncFile.Setlist("from-drive", "Youth", 9, listOf(e(5))),
            ),
            setlistsRemoved = listOf(old.id),
            chordsSaved = listOf(SyncFile.Chords("houbungla", 4, "[C]Amen", 50)),
            chordsRemoved = listOf(key(2)),
            autoScrollSaved = listOf(SyncFile.AutoScroll("houbungla", 4, 300)),
            autoScrollRemoved = listOf(key(1)),
        )
        assertTrue(rows.write(read, changes))

        val after = rows.read()
        assertEquals(listOf(2, 3), after.favourites.map { it.number })
        assertEquals(
            setOf(Triple(sunday.id, "Sunday AM", listOf(e(4), e(1))), Triple("from-drive", "Youth", listOf(e(5)))),
            after.setlists.map { Triple(it.id, it.name, it.entries) }.toSet(),
        )
        assertEquals(listOf(SyncFile.Chords("houbungla", 4, "[C]Amen", 50)), after.chords)
        assertTrue(SyncFile.AutoScroll("houbungla", 4, 300) in after.autoScroll)
        assertTrue(after.autoScroll.none { it.book == "houbungla" && it.number == 1 })
    }

    @Test
    fun nothingIsWrittenWhenTheReaderChangedSomethingMeanwhile(): Unit = withRows { repo, rows ->
        val read = rows.read()
        repo.setFavourite(key(8), true)
        val changes = SyncMerge.PhoneChanges(favouritesAdded = listOf(SyncFile.Favourite("houbungla", 3)))
        assertFalse(rows.write(read, changes))
        assertEquals(listOf(8), rows.read().favourites.map { it.number })
    }

    @Test
    fun collectionsSyncByTheirSharedIdAndKeepTheirHymnsFavourites(): Unit = withRows { repo, rows ->
        val christmas = repo.createCollection("Christmas")!!
        assertEquals(christmas, repo.createCollection(" christmas "))
        repo.addToCollection(christmas, key(4))
        assertTrue(repo.isFavourite(key(4)).first())

        val read = rows.read()
        val c = read.collections.single()
        assertEquals("Christmas", c.name)
        assertEquals(listOf(e(4)), c.entries)

        // Another phone renamed it and added hymn 9: written by shared ID, and 9 is a favourite.
        val changes = SyncMerge.PhoneChanges(collectionsSaved = listOf(c.copy(name = "Advent", entries = listOf(e(4), e(9)))))
        assertTrue(rows.write(read, changes))
        val after = rows.read()
        assertEquals(listOf(c.id), after.collections.map { it.id })
        assertEquals("Advent", after.collections.single().name)
        assertEquals(listOf(4, 9), after.favourites.map { it.number })

        // Un-favouriting leaves every collection; Undo puts it back.
        val removed = repo.removeFavourite(key(9))!!
        assertEquals(listOf(e(4)), rows.read().collections.single().entries)
        repo.restoreFavourite(removed)
        assertEquals(listOf(e(4), e(9)), rows.read().collections.single().entries)

        // Deleting the collection keeps its hymns as favourites; Undo brings back the same collection.
        val deleted = repo.deleteCollection(christmas)!!
        assertTrue(rows.read().collections.isEmpty())
        assertEquals(listOf(4, 9), rows.read().favourites.map { it.number })
        repo.restoreCollection(deleted)
        assertEquals(listOf(c.id), rows.read().collections.map { it.id })

        assertTrue(rows.write(rows.read(), SyncMerge.PhoneChanges(collectionsRemoved = listOf(c.id))))
        assertTrue(rows.read().collections.isEmpty())
    }

    @Test
    fun aSetlistSavedMeanwhileIsReadWholeOrNotAtAll(): Unit = withRows { repo, _ ->
        coroutineScope {
            // Each restore adds one setlist with its two hymns in one transaction.
            val writer = launch(Dispatchers.IO) {
                repeat(40) { i ->
                    repo.restoreRows(
                        Backup.Contents(app = Backup.APP, format = 1, setlists = listOf(Backup.Setlist("List $i", entries = listOf(e(1), e(2))))),
                    )
                }
            }
            var reads = 0
            while (writer.isActive || reads == 0) {
                repo.syncRows().setlists.forEach { assertEquals(it.name, 2, it.entries.size) }
                repo.backupRows(createdAt = 0).setlists.forEach { assertEquals(it.name, 2, it.entries.size) }
                reads++
            }
            assertEquals(40, repo.syncRows().setlists.size)
        }
    }
}
