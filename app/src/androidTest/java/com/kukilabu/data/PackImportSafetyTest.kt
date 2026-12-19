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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Import safety gate: a truncated or malformed bundled pack is rejected
 * before import, so the last-known-good content remains readable. This is
 * the on-device form of the import-spike acceptance rule in PLAN.md.
 */
@RunWith(AndroidJUnit4::class)
class PackImportSafetyTest {

    @Test
    fun malformedPack_keepsLastKnownGoodContent() = runBlocking {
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
            val goodPack = samplePack(dataVersion = 1)
            repository.importIfChanged(goodPack, importedKey = null)

            try {
                // This is the same decode boundary used before the app's
                // startup importer is called. A truncation must not reach
                // PackImporter and must not clear the current database.
                json.decodeFromString<HymnPack>("{\"dataVersion\":2,\"books\":[")
                fail("malformed pack unexpectedly decoded")
            } catch (_: SerializationException) {
                // Expected: startup surfaces this failure and keeps old data.
            }

            val existing = repository.hymnByNumber("test-book", 1)
            assertNotNull("last-known-good hymn was lost", existing)
            assertEquals("Keep Me", existing?.text?.title)
            assertEquals(1, hymnDb.hymns().hymnCount())
        } finally {
            hymnDb.close()
            userDb.close()
        }
    }

    /**
     * A hymn update whose import fails (here: its importer cannot write, as
     * on a full disk) leaves the rows as they were, and search keeps the
     * normalization those rows were indexed with — not the failed pack's.
     */
    @Test
    fun failedImport_keepsRowsAndTheirSearchNormalization() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val json = Json { ignoreUnknownKeys = true }
        fun memoryHymnDb() = Room.inMemoryDatabaseBuilder(context, HymnDb::class.java)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        val hymnDb = memoryHymnDb()
        val closedDb = memoryHymnDb().also { it.close() }
        val userDb = Room.inMemoryDatabaseBuilder(context, UserDb::class.java)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        try {
            val good = samplePack(dataVersion = 1).copy(contentHash = "a".repeat(64), normalization = mapOf("z" to "s"))
            val key = HymnRepository(hymnDb, userDb, PackImporter(hymnDb, json), json).importIfChanged(good, null)

            val repository = HymnRepository(hymnDb, userDb, PackImporter(closedDb, json), json)
            assertTrue(repository.isImported(HymnPackMeta(1, "a".repeat(64), null, good.normalization, 1), key))
            assertTrue("the normalization maps z to s", repository.search("zafe").isNotEmpty())

            val update = good.copy(dataVersion = 2, contentHash = "b".repeat(64), normalization = emptyMap())
            try {
                repository.importIfChanged(update, key)
                fail("an import into a closed database unexpectedly succeeded")
            } catch (_: Exception) {
                // Expected: the update is not imported.
            }

            assertEquals("Keep Me", repository.hymnByNumber("test-book", 1)?.text?.title)
            assertTrue("search lost the rows' normalization", repository.search("zafe").isNotEmpty())
        } finally {
            hymnDb.close()
            userDb.close()
        }
    }

    private fun samplePack(dataVersion: Int): HymnPack {
        val song = PackSong(
            id = "test-song-1",
            work = PackWork(
                title = "Keep Me",
                writer = PackPerson("Test Writer"),
            ),
            language = "thadou",
            title = "Keep Me",
            firstLine = "Keep me safe",
            verses = listOf(listOf("Keep me safe")),
            source = "instrumented-test",
            proofread = 2,
        )
        return HymnPack(
            dataVersion = dataVersion,
            books = listOf(
                PackBook(
                    id = "test-book",
                    title = "Test Book",
                    rightsStatus = "permission",
                    entries = listOf(PackEntry(1, song.id)),
                ),
            ),
            songs = listOf(song),
        )
    }
}
