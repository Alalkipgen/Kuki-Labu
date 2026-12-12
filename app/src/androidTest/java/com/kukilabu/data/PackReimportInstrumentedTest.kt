package com.kukilabu.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.UserDb
import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.HymnPackMeta
import com.kukilabu.data.pack.PackBook
import com.kukilabu.data.pack.PackEntry
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.pack.PackPerson
import com.kukilabu.data.pack.PackSong
import com.kukilabu.data.pack.PackWork
import com.kukilabu.domain.model.EntryKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Re-import on content change: the bundled pack is re-imported whenever its content changes, even
 * when the hand-set dataVersion does not. The case that matters is a
 * settled-only release pack (fewer books) installed over a dev build that
 * imported every book: the old rows must disappear from the library and
 * from search, and user data (favourites, setlists) must survive untouched.
 */
@RunWith(AndroidJUnit4::class)
class PackReimportInstrumentedTest {

    @Test
    fun smallerPackWithSameDataVersion_replacesRows_keepsUserData() = runBlocking {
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

            // Dev-style pack: three books.
            val devPack = pack(
                hash = "a".repeat(64),
                mode = "dev",
                "kept-book" to "Morning gladness song",
                "gone-book-one" to "Vanishing riverside chorus",
                "gone-book-two" to "Hidden mountain anthem",
            )
            val devKey = repository.importIfChanged(devPack, importedKey = null)
            assertNotNull("first import must run", devKey)
            assertEquals(3, hymnDb.hymns().hymnCount())

            // User data pointing at a book the release pack will not carry.
            val goneKey = EntryKey("gone-book-one", 1)
            repository.setFavourite(goneKey, true)
            val setlistId = repository.createSetlist("Sunday")
            repository.addToSetlist(setlistId, goneKey)
            repository.addToSetlist(setlistId, EntryKey("kept-book", 1))

            // Same content again: no import.
            assertNull("unchanged pack must not re-import", repository.importIfChanged(devPack, devKey))

            // Release-style pack: SAME dataVersion, fewer books, new hash.
            val releasePack = pack(
                hash = "b".repeat(64),
                mode = "release",
                "kept-book" to "Morning gladness song",
            )
            assertEquals(devPack.dataVersion, releasePack.dataVersion)
            val releaseKey = repository.importIfChanged(releasePack, devKey)
            assertNotNull("changed content must re-import despite equal dataVersion", releaseKey)
            assertNotEquals(devKey, releaseKey)

            assertEquals(1, hymnDb.hymns().hymnCount())
            assertEquals(listOf("kept-book"), repository.books().first().map { it.id })
            assertNull(repository.hymnByNumber("gone-book-one", 1))
            assertTrue(
                "search still finds a removed book",
                repository.search("riverside").isEmpty() && repository.search("mountain").isEmpty(),
            )
            assertEquals(
                listOf("kept-book"),
                repository.search("gladness").map { it.summary.bookId },
            )

            // User data is untouched; the missing entry resolves to a null summary.
            assertTrue(repository.isFavourite(goneKey).first())
            assertEquals(2, repository.setlistEntries(setlistId).first().size)
            val rows = repository.entryRows(listOf(goneKey))
            assertEquals(1, rows.size)
            assertNull(rows.single().summary)

            // Settled again: the stored key now matches.
            assertNull(repository.importIfChanged(releasePack, releaseKey))
        } finally {
            hymnDb.close()
            userDb.close()
        }
    }

    @Test
    fun emptyReleasePack_clearsOldRows_andThenStaysQuiet() = runBlocking {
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
            val devKey = repository.importIfChanged(
                pack(hash = "c".repeat(64), mode = "dev", "old-book" to "Old unsettled words"),
                importedKey = null,
            )
            val empty = HymnPack(dataVersion = 1, contentHash = "d".repeat(64), packMode = "release")
            val emptyKey = repository.importIfChanged(empty, devKey)
            assertNotNull(emptyKey)
            assertEquals(0, hymnDb.hymns().hymnCount())
            assertTrue(repository.books().first().isEmpty())
            // An empty pack with a matching key must not loop on re-import.
            assertNull(repository.importIfChanged(empty, emptyKey))
        } finally {
            hymnDb.close()
            userDb.close()
        }
    }

    /**
     * The startup import: the launch fast path. A sidecar whose hash matches the stored
     * key skips the import and hands the repository the pack's
     * normalization; a different hash, or an emptied table, falls back.
     */
    @Test
    fun metaSidecar_skipsOnlyWhenTheStoredKeyAndRowsMatch() = runBlocking {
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
            val hash = "e".repeat(64)
            val pack = pack(hash = hash, mode = "dev", "meta-book" to "Colour of the morning")
                .copy(normalization = mapOf("colour" to "color"))
            val meta = HymnPackMeta(
                dataVersion = pack.dataVersion,
                contentHash = hash,
                packMode = "dev",
                normalization = pack.normalization,
                songCount = pack.songs.size,
            )
            // Nothing imported yet: the sidecar alone cannot vouch for the rows.
            assertFalse(repository.isImported(meta, importedKey = null))
            val key = repository.importIfChanged(pack, importedKey = null)
            assertNotNull(key)

            // A fresh repository (a new process) over the same rows.
            val relaunched = HymnRepository(hymnDb, userDb, PackImporter(hymnDb, json), json)
            assertTrue("matching sidecar must skip the import", relaunched.isImported(meta, key))
            // ...and the normalization came from the sidecar: the folded spelling still matches.
            assertEquals(listOf("meta-book"), relaunched.search("colour").map { it.summary.bookId })

            assertFalse(
                "a different hash must fall back to the full pack",
                relaunched.isImported(meta.copy(contentHash = "f".repeat(64)), key),
            )
            hymnDb.hymns().clearHymns()
            assertFalse("rows gone: the sidecar must not vouch for them", relaunched.isImported(meta, key))
        } finally {
            hymnDb.close()
            userDb.close()
        }
    }

    @Test
    fun legacyPackWithoutHash_fallsBackToDataVersionKey() {
        val legacy = HymnPack(dataVersion = 7)
        assertEquals("v7:${HymnRepository.INDEX_FORMAT}", HymnRepository.importKey(legacy))
    }

    private fun pack(hash: String, mode: String, vararg books: Pair<String, String>): HymnPack {
        val songs = books.map { (bookId, line) ->
            PackSong(
                id = "$bookId-song-1",
                work = PackWork(title = line, writer = PackPerson("Test Writer")),
                language = "thadou",
                title = line,
                firstLine = line,
                verses = listOf(listOf(line)),
                source = "instrumented-test",
                proofread = 2,
            )
        }
        return HymnPack(
            dataVersion = 1,
            contentHash = hash,
            packMode = mode,
            books = books.mapIndexed { i, (bookId, _) ->
                PackBook(
                    id = bookId,
                    title = "Book $bookId",
                    rightsStatus = "permission",
                    entries = listOf(PackEntry(1, songs[i].id)),
                )
            },
            songs = songs,
        )
    }
}
