package com.kukilabu.search

import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.domain.Candidate
import com.kukilabu.domain.NoSpaceSearch
import com.kukilabu.domain.Normalize
import com.kukilabu.domain.SearchRank
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnSummary
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * The golden-search harness (docs/ARCHITECTURE.md §8): loads the data root's
 * test-data/golden-search.tsv (query → expected top-3 entry keys; the
 * private set with the real hymns, else the public fixture's) and
 * runs each query through the same Normalize + candidate + SearchRank
 * path the app uses, against a fixture corpus built from the committed
 * pack exactly as PackImporter builds it.
 *
 * The one step that cannot run on the JVM is SQLite's FTS5 trigram
 * MATCH itself. For a quoted phrase — the only query shape the
 * repository issues — trigram MATCH is substring containment over the
 * normalized body, so the harness selects candidates that way. Within
 * a ranking tier the app orders by SQLite's rank; golden rows are
 * therefore written so the expected order is fixed by tiers (see
 * docs/ARCHITECTURE.md §8).
 */
class GoldenSearchTest {

    private data class FixtureEntry(
        val summary: HymnSummary,
        val normalizedBody: String,
        val normalizedTitle: String,
        val normalizedFirstLine: String,
        val normalizedWriter: String,
    )

    private data class GoldenRow(val query: String, val expected: List<String>)

    private fun repoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "settings.gradle.kts").isFile) return dir
            dir = dir.parentFile
        }
        throw AssertionError("repo root not found from ${System.getProperty("user.dir")}")
    }

    private fun loadPack(root: File): HymnPack {
        // The dev pack is generated per variant (packDebugHymns); Gradle passes its path.
        val packFile = System.getProperty("kukilabu.devPack")?.let(::File)
            ?: File(root, "app/build/generated/hymnpack-plain/debug/hymns-pack.json")
        assertTrue("dev pack missing: ${packFile.path} (run gradle packDebugHymns)", packFile.isFile)
        return Json { ignoreUnknownKeys = true }.decodeFromString<HymnPack>(packFile.readText())
    }

    /** Mirrors PackImporter's corpus construction (active songs only). */
    private fun fixtureCorpus(pack: HymnPack): List<FixtureEntry> {
        val songsById = pack.songs.associateBy { it.id }
        return pack.books.flatMap { book ->
            book.entries.mapNotNull { entry ->
                val song = songsById[entry.songId] ?: return@mapNotNull null
                if (song.status != "active") return@mapNotNull null
                FixtureEntry(
                    summary = HymnSummary(song.id, book.id, entry.number, song.title, song.firstLine),
                    normalizedBody = PackImporter.normalizedSearchBody(song, pack.normalization),
                    normalizedTitle = Normalize.text(song.title, pack.normalization),
                    normalizedFirstLine = Normalize.text(song.firstLine, pack.normalization),
                    normalizedWriter = Normalize.text(PackImporter.searchPeopleText(song), pack.normalization),
                )
            }
        }
    }

    /**
     * Mirrors HymnRepository.search, with FTS selection as containment: the
     * optional book filter applies before the phrase search and before its
     * loosened fallback, and nothing is capped before ranking (see docs/DECISIONS.md).
     */
    private fun searchHits(
        corpus: List<FixtureEntry>,
        pack: HymnPack,
        rawQuery: String,
        bookId: String? = null,
    ): List<com.kukilabu.domain.model.SearchHit> {
        val q = Normalize.text(rawQuery, pack.normalization)
        if (q.length < 3) return emptyList() // trigram needs >= 3 chars
        val pool = if (bookId == null) corpus else corpus.filter { it.summary.bookId == bookId }
        fun candidatesOf(entries: List<FixtureEntry>) = entries.map { e ->
            Candidate(
                summary = e.summary,
                normalizedTitle = e.normalizedTitle,
                normalizedFirstLine = e.normalizedFirstLine,
                normalizedWriter = e.normalizedWriter,
                matchedLine = SearchRank.matchedLyrics(e.normalizedBody, q, e.normalizedWriter),
                ftsScore = 0.0,
            )
        }
        var hits = SearchRank.rank(
            candidatesOf(pool.filter { it.normalizedBody.contains(q) }), q,
        )
        if (hits.isEmpty()) {
            // The repository's phrase loosening, mirrored: every
            // loosening token somewhere in the text.
            val tokens = SearchRank.looseningTokens(q)
            if (tokens.size >= 2) {
                hits = SearchRank.rank(
                    candidatesOf(pool.filter { e -> tokens.all { e.normalizedBody.contains(it) } }), q,
                )
            }
        }
        return hits
    }

    private fun search(corpus: List<FixtureEntry>, pack: HymnPack, rawQuery: String): List<String> =
        searchHits(corpus, pack, rawQuery)
            .take(3)
            .map { "${it.summary.bookId}/${it.summary.number}" }

    /** The golden set that belongs to the packed corpus; Gradle passes its path. */
    private fun goldenFile(root: File): File =
        System.getProperty("kukilabu.goldenSearch")?.let(::File)
            ?: File(root, "fixtures/test-data/golden-search.tsv")

    private fun loadGolden(root: File): List<GoldenRow> =
        goldenFile(root).readLines()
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

    @Test
    fun goldenSearchTop3MeetsGate() {
        val root = repoRoot()
        val pack = loadPack(root)
        val corpus = fixtureCorpus(pack)
        assertTrue("fixture corpus is empty — the harness would pass vacuously", corpus.isNotEmpty())

        val rows = loadGolden(root)
        assertTrue("golden set is empty", rows.isNotEmpty())

        // Every expected key must name a real corpus entry; a typo in
        // the TSV must fail here, not masquerade as a ranking miss.
        val corpusKeys = corpus.map { "${it.summary.bookId}/${it.summary.number}" }.toSet()
        for (row in rows) {
            for (key in row.expected) {
                if (key !in corpusKeys) fail("golden row '${row.query}' expects unknown entry $key")
            }
        }

        val misses = mutableListOf<String>()
        for (row in rows) {
            val actual = search(corpus, pack, row.query)
            if (actual != row.expected) {
                misses += "query '${row.query}': expected ${row.expected}, got $actual"
            }
        }
        misses.forEach { println("GOLDEN MISS: $it") }
        val accuracy = (rows.size - misses.size).toDouble() / rows.size
        assertTrue(
            "golden-search top-3 accuracy ${accuracy * 100}% is below the 90% gate:\n" +
                misses.joinToString("\n"),
            accuracy >= 0.90,
        )
    }

    /**
     * Search correctness: broad queries are not capped before ranking, and a book filter
     * returns every match in that book (the old screen filtered the first
     * 60 FTS rows after the query, so "jesu" in Ladeilhen lost most hits).
     */
    @Test
    fun broadQueriesAreUncappedAndFilterWithinTheBook() {
        val root = repoRoot()
        val pack = loadPack(root)
        val corpus = fixtureCorpus(pack)
        val bookIds = corpus.map { it.summary.bookId }.distinct()
        var sawMoreThanSixty = false
        for (raw in listOf("jesu", "pakai", "pathen")) {
            val q = Normalize.text(raw, pack.normalization)
            val all = searchHits(corpus, pack, raw)
            val reference = corpus.count { it.normalizedBody.contains(q) }
            assertEquals("'$raw' all books", reference, all.size)
            if (all.size > 60) sawMoreThanSixty = true
            // Tiers never go backwards: ranking ran over the whole set.
            assertEquals("'$raw' tiers sorted", all.map { it.tier }.sorted(), all.map { it.tier })
            for (book in bookIds) {
                val filtered = searchHits(corpus, pack, raw, book)
                val bookRef = corpus.count { it.summary.bookId == book && it.normalizedBody.contains(q) }
                assertEquals("'$raw' in $book", bookRef, filtered.size)
                assertTrue("'$raw' in $book leaked another book", filtered.all { it.summary.bookId == book })
                // Same order as the unfiltered list restricted to the book.
                assertEquals(
                    all.filter { it.summary.bookId == book }.map { it.summary },
                    filtered.map { it.summary },
                )
            }
        }
        assertTrue("no broad query exceeded the old LIMIT 60; the regression is untested", sawMoreThanSixty)
        if ("ladeilhen" in bookIds) {
            val jesu = searchHits(corpus, pack, "jesu", "ladeilhen")
            println("jesu in ladeilhen: ${jesu.size} hits")
            assertTrue("jesu in ladeilhen: ${jesu.size}", jesu.size > 3)
        }
    }

    /** Search correctness: the title tier stays on top however many lyric hits follow. */
    @Test
    fun titleTierHitsSurviveBroadQueries() {
        val root = repoRoot()
        val pack = loadPack(root)
        val corpus = fixtureCorpus(pack)
        val q = Normalize.text("jesu", pack.normalization)
        val titleHits = corpus.count { it.normalizedTitle.contains(q) }
        val hits = searchHits(corpus, pack, "jesu")
        assertEquals(titleHits, hits.count { it.tier == SearchRank.TIER_TITLE })
        assertTrue(hits.take(titleHits).all { it.tier == SearchRank.TIER_TITLE })
    }

    /**
     * D-42 "Ignoring spaces": however the phrase is split ("kalen na",
     * "ka lenna", "kalenna"), every hymn with that phrase in a line, in
     * any spelling, is found: by the normal search or by the space-free
     * group (which mirrors HymnRepository.searchIgnoringSpaces). Any
     * extra hit comes from the normal search alone (a phrase across a
     * line break, or inside a longer word), never from the new group.
     */
    @Test
    fun ignoringSpacesFindsTheSameHymnsForEverySpelling() {
        val root = repoRoot()
        val pack = loadPack(root)
        val corpus = fixtureCorpus(pack)
        val songsById = pack.songs.associateBy { it.id }
        val entries = corpus.map { e ->
            val song = songsById.getValue(e.summary.id)
            NoSpaceSearch.entryOf(
                e.summary,
                listOf(song.title, song.firstLine) + song.verses.flatten() + (song.chorus ?: emptyList()),
                pack.normalization,
            )
        }
        fun key(bookId: String, number: Int) = "$bookId/$number"
        val spellings = listOf("kalen na", "ka lenna", "kalenna")
        for (book in listOf<String?>(null) + corpus.map { it.summary.bookId }.distinct()) {
            val core = NoSpaceSearch.matches(entries, "kalenna", book).map { key(it.summary.bookId, it.summary.number) }.toSet()
            if (book == null) assertTrue("no hymn has 'kalenna' in any spelling", core.size >= 2)
            for (raw in spellings) {
                val normal = searchHits(corpus, pack, raw, book)
                val normalKeys = normal.map { key(it.summary.bookId, it.summary.number) }.toSet()
                val compact = NoSpaceSearch.compactQuery(Normalize.text(raw, pack.normalization))!!
                val extra = NoSpaceSearch.matches(
                    entries, compact, book, normal.map { EntryKey(it.summary.bookId, it.summary.number) }.toSet(),
                ).map { key(it.summary.bookId, it.summary.number) }
                println("'$raw' (book=$book): normal ${normal.size} + ignoring spaces ${extra.size}; core ${core.size}")
                assertTrue("'$raw': the space-free group repeats a normal hit", extra.none { it in normalKeys })
                val all = normalKeys + extra
                assertTrue("'$raw' (book=$book) misses ${core - all}", all.containsAll(core))
                assertTrue("'$raw': extras must come from the normal search", (all - core).all { it in normalKeys })
            }
        }
    }
}

