package com.kukilabu.data

import androidx.room.Room
import androidx.room.execSQL
import androidx.room.useWriterConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.UserDb
import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.PackBook
import com.kukilabu.data.pack.PackEntry
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.pack.PackPerson
import com.kukilabu.data.pack.PackSong
import com.kukilabu.data.pack.PackWork
import com.kukilabu.domain.SetlistShare
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.SetlistImportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Setlist integrity: multi-statement setlist writes are atomic. A fault is injected
 * part-way through each write with a TEMP trigger that aborts one specific
 * statement; the setlist must then be exactly as it was before the call.
 * Also which setlists already hold a hymn (Add to setlist's ✓ Added).
 */
@RunWith(AndroidJUnit4::class)
class SetlistTransactionsInstrumentedTest {

    private fun <T> withRepository(block: suspend (HymnRepository, UserDb) -> T): T = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val json = Json { ignoreUnknownKeys = true }
        val hymnDb = Room.inMemoryDatabaseBuilder(context, HymnDb::class.java)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        val userDb = Room.inMemoryDatabaseBuilder(context, UserDb::class.java)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        try {
            val repository = HymnRepository(hymnDb, userDb, PackImporter(hymnDb, json), json)
            repository.importIfChanged(pack(), importedKey = null)
            block(repository, userDb)
        } finally {
            hymnDb.close()
            userDb.close()
        }
    }

    private fun pack(): HymnPack {
        val songs = (1..5).map { n ->
            PackSong(
                id = "s$n",
                work = PackWork(title = "Song $n", writer = PackPerson("Writer")),
                language = "thadou",
                title = "Song $n",
                firstLine = "Line $n",
                verses = listOf(listOf("Line $n")),
                source = "instrumented-test",
                proofread = 2,
            )
        }
        return HymnPack(
            dataVersion = 1,
            contentHash = "f".repeat(64),
            books = listOf(
                PackBook("b", "Book", rightsStatus = "permission", entries = songs.mapIndexed { i, s -> PackEntry(i + 1, s.id) }),
            ),
            songs = songs,
        )
    }

    private suspend fun injectFault(userDb: UserDb, trigger: String) {
        userDb.useWriterConnection { it.execSQL(trigger) }
    }

    private suspend fun clearFault(userDb: UserDb) {
        userDb.useWriterConnection { it.execSQL("DROP TRIGGER IF EXISTS fault") }
    }

    private suspend fun expectFailure(block: suspend () -> Unit) {
        try {
            block()
            fail("the injected fault did not fire")
        } catch (e: Exception) {
            assertTrue("unexpected failure: $e", e.message.orEmpty().contains("injected"))
        }
    }

    private val a = EntryKey("b", 1)
    private val b = EntryKey("b", 2)
    private val c = EntryKey("b", 3)

    @Test
    fun removeWithResequence_isAtomic() = withRepository { repo, userDb ->
        val id = repo.createSetlist("Sunday")
        listOf(a, b, c).forEach { repo.addToSetlist(id, it) }
        // Removing a closes the gap: b -> 0, then c -> 1. Fail on c -> 1.
        injectFault(
            userDb,
            "CREATE TEMP TRIGGER fault BEFORE INSERT ON setlist_entries " +
                "WHEN NEW.number = 3 AND NEW.position = 1 BEGIN SELECT RAISE(ABORT, 'injected'); END",
        )
        expectFailure { repo.removeFromSetlist(id, a) }
        clearFault(userDb)
        assertEquals(listOf(a, b, c), repo.setlistEntries(id).first())
        repo.removeFromSetlist(id, a)
        assertEquals(listOf(b, c), repo.setlistEntries(id).first())
    }

    @Test
    fun move_isAtomic() = withRepository { repo, userDb ->
        val id = repo.createSetlist("Sunday")
        listOf(a, b, c).forEach { repo.addToSetlist(id, it) }
        // Moving b up writes b -> 0, then a -> 1. Fail on the second write.
        injectFault(
            userDb,
            "CREATE TEMP TRIGGER fault BEFORE INSERT ON setlist_entries " +
                "WHEN NEW.number = 1 AND NEW.position = 1 BEGIN SELECT RAISE(ABORT, 'injected'); END",
        )
        expectFailure { repo.moveInSetlist(id, b, -1) }
        clearFault(userDb)
        assertEquals(listOf(a, b, c), repo.setlistEntries(id).first())
    }

    @Test
    fun delete_isAtomic() = withRepository { repo, userDb ->
        val id = repo.createSetlist("Sunday")
        listOf(a, b).forEach { repo.addToSetlist(id, it) }
        // Entries are cleared first, then the setlist row; fail on the row.
        injectFault(
            userDb,
            "CREATE TEMP TRIGGER fault BEFORE DELETE ON setlists BEGIN SELECT RAISE(ABORT, 'injected'); END",
        )
        expectFailure { repo.deleteSetlist(id) }
        clearFault(userDb)
        assertEquals(listOf(a, b), repo.setlistEntries(id).first())
        assertEquals(listOf("Sunday"), repo.setlists().first().map { it.name })
    }

    @Test
    fun import_isAtomic_andReportsUnknownKeys() = withRepository { repo, userDb ->
        val text = SetlistShare.encode("Shared", listOf(a, EntryKey("b", 99), b, c))
        // The third known entry fails: neither the setlist nor any entry may remain.
        injectFault(
            userDb,
            "CREATE TEMP TRIGGER fault BEFORE INSERT ON setlist_entries " +
                "WHEN NEW.number = 3 BEGIN SELECT RAISE(ABORT, 'injected'); END",
        )
        expectFailure { repo.importSetlist(text) }
        clearFault(userDb)
        assertTrue(repo.setlists().first().isEmpty())

        val result = repo.importSetlist(text)
        assertTrue(result is SetlistImportResult.Imported)
        val imported = (result as SetlistImportResult.Imported).import
        assertEquals(3, imported.added)
        assertEquals(listOf(EntryKey("b", 99)), imported.unknown)
        assertEquals(listOf(a, b, c), repo.setlistEntries(imported.setlistId).first())
    }

    @Test
    fun oversizedImport_isRejectedWithoutWriting() = withRepository { repo, _ ->
        val keys = (1..SetlistShare.MAX_ENTRIES + 1).map { EntryKey("b", it) }
        assertEquals(SetlistImportResult.TooLarge, repo.importSetlist(SetlistShare.encode("Big", keys)))
        assertEquals(SetlistImportResult.NotASetlist, repo.importSetlist("not a setlist"))
        assertTrue(repo.setlists().first().isEmpty())
    }

    @Test
    fun setlistIdsOf_namesEverySetlistThatHoldsTheHymn() = withRepository { repo, _ ->
        val sunday = repo.createSetlist("Sunday")
        val youth = repo.createSetlist("Youth")
        repo.addToSetlist(sunday, a)
        repo.addToSetlist(youth, b)
        assertEquals(setOf(sunday), repo.setlistIdsOf(a).first())
        repo.addToSetlist(youth, a)
        assertEquals(setOf(sunday, youth), repo.setlistIdsOf(a).first())
        assertEquals(emptySet<Long>(), repo.setlistIdsOf(c).first())
    }
}
