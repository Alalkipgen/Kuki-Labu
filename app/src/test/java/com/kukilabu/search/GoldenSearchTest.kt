package com.kukilabu.search

import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.domain.Candidate
import com.kukilabu.domain.Normalize
import com.kukilabu.domain.SearchRank
import com.kukilabu.domain.model.HymnSummary
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * The golden-search harness (docs/HARNESS.md §2): loads
 * test-data/golden-search.tsv (query → expected top-3 entry keys) and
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
 * docs/HARNESS.md).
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
            if (File(dir, "test-data/golden-search.tsv").isFile) return dir
            dir = dir.parentFile
        }
        throw AssertionError("repo root not found from ${System.getProperty("user.dir")}")
    }

    private fun loadPack(root: File): HymnPack {
        // The dev pack is generated per variant (packDebugHymns); Gradle passes its path.
        val packFile = System.getProperty("kukilabu.devPack")?.let(::File)
            ?: File(root, "app/build/generated/hymnpack/debug/hymns-pack.json")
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
                    normalizedBody = Normalize.text(PackImporter.searchBodyText(song), pack.normalization),
                    normalizedTitle = Normalize.text(song.title, pack.normalization),
                    normalizedFirstLine = Normalize.text(song.firstLine, pack.normalization),
                    normalizedWriter = Normalize.text(PackImporter.searchPeopleText(song), pack.normalization),
                )
            }
        }
    }

    /** Mirrors HymnRepository.search, with FTS selection as containment. */
    private fun search(corpus: List<FixtureEntry>, pack: HymnPack, rawQuery: String): List<String> {
        val q = Normalize.text(rawQuery, pack.normalization)
        if (q.length < 3) return emptyList() // trigram needs >= 3 chars
        fun candidatesOf(entries: List<FixtureEntry>) = entries.map { e ->
            Candidate(
                summary = e.summary,
                normalizedTitle = e.normalizedTitle,
                normalizedFirstLine = e.normalizedFirstLine,
                normalizedWriter = e.normalizedWriter,
                matchedLine = SearchRank.matchedLine(e.normalizedBody, q),
                ftsScore = 0.0,
            )
        }
        var hits = SearchRank.rank(
            candidatesOf(corpus.filter { it.normalizedBody.contains(q) }), q,
        )
        if (hits.isEmpty()) {
            // The repository's phrase loosening, mirrored: every
            // loosening token somewhere in the text.
            val tokens = SearchRank.looseningTokens(q)
            if (tokens.size >= 2) {
                hits = SearchRank.rank(
                    candidatesOf(corpus.filter { e -> tokens.all { e.normalizedBody.contains(it) } }), q,
                )
            }
        }
        return hits
            .take(3)
            .map { "${it.summary.bookId}/${it.summary.number}" }
    }

    private fun loadGolden(root: File): List<GoldenRow> =
        File(root, "test-data/golden-search.tsv").readLines()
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
}
