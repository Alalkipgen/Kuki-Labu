package com.kukilabu.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.HymnFtsSchema
import com.kukilabu.data.db.UserDb
import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.PackImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The on-device half of the golden-search gate (docs/HARNESS.md §2).
 * The JVM harness cannot run SQLite's FTS5 trigram MATCH, so it selects
 * candidates by substring containment and says so. This test closes
 * that gap: it imports the committed pack through the real
 * PackImporter into a real HymnDb and runs every golden query through
 * HymnRepository.search — the real FTS5 MATCH — asserting each expected
 * entry key appears in the top 3. (Membership, not sequence: within a
 * ranking tier the device orders by SQLite's rank.)
 */
@RunWith(AndroidJUnit4::class)
class FtsSearchInstrumentedTest {

    private data class GoldenRow(val query: String, val expected: List<String>)

    /** Same TSV the JVM harness reads; shipped as a test-APK asset. */
    private fun loadGolden(): List<GoldenRow> {
        val text = InstrumentationRegistry.getInstrumentation().context.assets
            .open("golden-search.tsv").bufferedReader().use { it.readText() }
        return text.lines()
            .filter { it.isNotBlank() && !it.startsWith("#") && !it.startsWith("query\t") }
            .map { line ->
                val cols = line.split('\t')
                val expected = cols.getOrNull(1)
                    ?.split(',')
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?: emptyList()
                GoldenRow(cols[0], expected)
            }
    }

    @Test
    fun goldenQueriesMatchThroughRealFts() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val json = Json { ignoreUnknownKeys = true }
        val hymnDb = Room.inMemoryDatabaseBuilder(context, HymnDb::class.java)
            .setDriver(BundledSQLiteDriver())
            .addCallback(HymnFtsSchema.callback)
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        val userDb = Room.inMemoryDatabaseBuilder(context, UserDb::class.java)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        try {
            val repository = HymnRepository(hymnDb, userDb, PackImporter(hymnDb, json), json)
            val packText = context.assets.open("hymns-pack.json").bufferedReader().use { it.readText() }
            val pack = json.decodeFromString<HymnPack>(packText)
            assertTrue("pack import failed", repository.importIfChanged(pack, null) != null)

            val rows = loadGolden()
            assertTrue("golden set is empty — the test would pass vacuously", rows.isNotEmpty())
            for (row in rows) {
                val top3 = repository.search(row.query)
                    .take(3)
                    .map { "${it.summary.bookId}/${it.summary.number}" }
                if (row.expected.isEmpty()) {
                    assertTrue("query '${row.query}': expected no hits, got $top3", top3.isEmpty())
                } else {
                    for (key in row.expected) {
                        assertTrue(
                            "query '${row.query}': expected $key in top-3, got $top3",
                            key in top3,
                        )
                    }
                }
            }
        } finally {
            hymnDb.close()
            userDb.close()
        }
    }
}
