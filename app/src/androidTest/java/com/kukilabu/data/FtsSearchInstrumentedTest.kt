package com.kukilabu.data

import androidx.room.Room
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
import com.kukilabu.domain.Normalize
import com.kukilabu.domain.SearchRank
import com.kukilabu.domain.model.EntryKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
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

    private fun <T> withRepository(block: suspend (HymnRepository, HymnDb) -> T): T = runBlocking {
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
            block(HymnRepository(hymnDb, userDb, PackImporter(hymnDb, json), json), hymnDb)
        } finally {
            hymnDb.close()
            userDb.close()
        }
    }

    /**
     * Search correctness gate: for every golden query and every book filter (and none),
     * the device's SQL-filtered, uncapped FTS result equals a reference
     * computed directly from the pack — phrase containment within the
     * book, else every loosening word within the book.
     */
    @Test
    fun everyGoldenQueryAndFilterEqualsUncappedReference() = withRepository { repository, _ ->
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val json = Json { ignoreUnknownKeys = true }
        val pack = json.decodeFromString<HymnPack>(
            context.assets.open("hymns-pack.json").bufferedReader().use { it.readText() },
        )
        assertTrue(repository.importIfChanged(pack, null) != null)
        val songs = pack.songs.associateBy { it.id }
        data class Ref(val key: String, val bookId: String, val body: String)
        val corpus = pack.books.flatMap { book ->
            book.entries.mapNotNull { e ->
                val song = songs[e.songId]?.takeIf { it.status == "active" } ?: return@mapNotNull null
                Ref("${book.id}/${e.number}", book.id, PackImporter.normalizedSearchBody(song, pack.normalization))
            }
        }
        fun reference(raw: String, bookId: String?): Set<String> {
            val q = Normalize.text(raw, pack.normalization)
            if (q.length < 3) return emptySet()
            val pool = corpus.filter { bookId == null || it.bookId == bookId }
            val phrase = pool.filter { it.body.contains(q) }
            if (phrase.isNotEmpty()) return phrase.map { it.key }.toSet()
            val tokens = SearchRank.looseningTokens(q)
            if (tokens.size < 2) return emptySet()
            return pool.filter { r -> tokens.all { r.body.contains(it) } }.map { it.key }.toSet()
        }
        val queries = loadGolden().map { it.query } + listOf("jesu", "pakai", "pathen")
        val filters = listOf<String?>(null) + pack.books.map { it.id }
        var sawMoreThanSixty = false
        for (query in queries) {
            for (filter in filters) {
                val hits = repository.search(query, filter)
                val keys = hits.map { "${it.summary.bookId}/${it.summary.number}" }
                val expected = reference(query, filter)
                assertEquals("'$query' filter=$filter: duplicate keys", keys.size, keys.toSet().size)
                assertEquals("'$query' filter=$filter", expected, keys.toSet())
                assertEquals("'$query' filter=$filter tiers", hits.map { it.tier }.sorted(), hits.map { it.tier })
                if (keys.size > 60) sawMoreThanSixty = true
            }
        }
        assertTrue("no query exceeded the old LIMIT 60", sawMoreThanSixty)
    }

    /**
     * Search correctness behaviours on a synthetic corpus: the loosened fallback runs
     * inside the selected book; a phrase still matches across a line
     * break; a writer-only hit ranks in the writer tier with no lyric
     * snippet; more than 60 hits all come back, with the title hit first.
     */
    @Test
    fun filterFallbackLinesWriterAndUncappedOnSyntheticPack() = withRepository { repository, _ ->
        fun song(id: String, title: String, lines: List<String>, writer: String = "Test Writer") = PackSong(
            id = id,
            work = PackWork(title = title, writer = PackPerson(writer)),
            language = "thadou",
            title = title,
            firstLine = lines.first(),
            verses = listOf(lines),
            source = "instrumented-test",
            proofread = 2,
        )
        val a = song("a1", "Morning song", listOf("Pathen lungset ahi", "Ka hinna jousea"))
        val b = song("b1", "Evening song", listOf("Lungset nasa hi", "Pathen ahi tai"))
        val c = song("c1", "Night song", listOf("Hinna kapathen", "lungset ahi tai"), writer = "Ngulhao Thomsong")
        val many = (1..80).map { song("m$it", "Psalm $it", listOf("Hallelujah amen line $it")) }
        val titled = song("m-title", "Hallelujah chorus", listOf("Sing a new song"))
        val pack = HymnPack(
            dataVersion = 1,
            contentHash = "e".repeat(64),
            books = listOf(
                PackBook("book-a", "Book A", rightsStatus = "permission", entries = listOf(PackEntry(1, a.id))),
                PackBook("book-b", "Book B", rightsStatus = "permission", entries = listOf(PackEntry(1, b.id))),
                PackBook("book-c", "Book C", rightsStatus = "permission", entries = listOf(PackEntry(1, c.id))),
                PackBook(
                    "book-m", "Book M", rightsStatus = "permission",
                    entries = many.mapIndexed { i, s -> PackEntry(i + 1, s.id) } + PackEntry(81, titled.id),
                ),
            ),
            songs = listOf(a, b, c, titled) + many,
        )
        assertTrue(repository.importIfChanged(pack, null) != null)

        // All books: the phrase exists (book A; book C across a line
        // break), so no fallback runs and book B is not included.
        assertEquals(
            setOf("book-a", "book-c"),
            repository.search("pathen lungset").map { it.summary.bookId }.toSet(),
        )
        // Book B has no such phrase, but every word: the fallback runs inside B.
        assertEquals(listOf("book-b"), repository.search("pathen lungset", "book-b").map { it.summary.bookId })
        // Book C: "kapathen" ends one line and "lungset" starts the next; the
        // phrase still matches across the break.
        assertEquals(listOf("book-c"), repository.search("kapathen lungset").map { it.summary.bookId })
        // A filter with neither the phrase nor every word returns nothing.
        assertTrue(repository.search("kapathen lungset", "book-a").isEmpty())

        // Writer-only hit: tier 4, no lyric snippet.
        val writerHit = repository.search("thomsong").single()
        assertEquals(SearchRank.TIER_WRITER, writerHit.tier)
        assertEquals(null, writerHit.matchedLine)

        // More than 60 hits, all returned, the title-tier hit first.
        val hallelujah = repository.search("hallelujah", "book-m")
        assertEquals(81, hallelujah.size)
        assertEquals("m-title", hallelujah.first().summary.id)
        assertEquals(SearchRank.TIER_TITLE, hallelujah.first().tier)
        assertEquals(81, repository.search("hallelujah").size)

        // D-42 "Ignoring spaces": the joined spelling finds the split
        // line, with that line as the snippet, only within one line (C's
        // "kapathen" / "lungset" sit on two lines), within the filter,
        // and never repeating a hymn the normal search already found.
        assertTrue(repository.search("pathenlungset").isEmpty())
        val joined = repository.searchIgnoringSpaces("pathenlungset")
        assertEquals(listOf("book-a"), joined.map { it.summary.bookId })
        assertEquals(SearchRank.TIER_NO_SPACE, joined.single().tier)
        assertEquals("Pathen lungset ahi", joined.single().matchedLine)
        assertEquals(listOf(0..13), joined.single().matchedSpans)
        assertTrue(repository.searchIgnoringSpaces("pathenlungset", "book-b").isEmpty())
        val excluded = repository.search("pathen lungset").map { EntryKey(it.summary.bookId, it.summary.number) }.toSet()
        assertTrue(repository.searchIgnoringSpaces("pathen lungset", exclude = excluded).isEmpty())
    }
}

