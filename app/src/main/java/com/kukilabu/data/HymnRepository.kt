package com.kukilabu.data

import androidx.sqlite.db.SimpleSQLiteQuery
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.HymnEntity
import com.kukilabu.data.db.UserDb
import com.kukilabu.data.db.FavouriteEntity
import com.kukilabu.data.db.HistoryEntity
import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.pack.PackSong
import com.kukilabu.domain.DidYouMean
import com.kukilabu.domain.Normalize
import com.kukilabu.domain.Candidate
import com.kukilabu.domain.SearchRank
import com.kukilabu.domain.Snippet
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnEntry
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.HymnText
import com.kukilabu.domain.model.SearchHit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/** The only door to storage (AGENTS.md). UI and ViewModels talk to this. */
class HymnRepository(
    private val hymnDb: HymnDb,
    private val userDb: UserDb,
    private val importer: PackImporter,
    private val json: Json,
) {
    @Volatile private var normalization: Map<String, String> = emptyMap()

    suspend fun importIfNewer(pack: HymnPack, alreadyImportedVersion: Int): Boolean {
        normalization = pack.normalization
        if (pack.dataVersion <= alreadyImportedVersion && hymnDb.hymns().hymnCount() > 0) return false
        importer.import(pack)
        return true
    }

    fun books(): Flow<List<BookInfo>> = hymnDb.hymns().books().map { list ->
        list.map { BookInfo(it.id, it.title, it.edition, it.rightsStatus, it.hymnCount) }
    }

    fun hymnsInBook(bookId: String): Flow<List<HymnSummary>> =
        hymnDb.hymns().hymnsInBook(bookId).map { list -> list.map { it.toSummary() } }

    suspend fun hymnByNumber(bookId: String, number: Int): HymnEntry? =
        hymnDb.hymns().hymnByNumber(bookId, number)?.toEntry()

    /**
     * The entries either side of (bookId, number) in the book's own number
     * order, so Prev/Next step over numbering gaps to the adjacent existing
     * hymn instead of dead-ending at a missing number.
     */
    suspend fun neighbours(bookId: String, number: Int): Pair<HymnEntry?, HymnEntry?> {
        val numbers = hymnDb.hymns().numbersInBook(bookId)
        val i = numbers.indexOf(number)
        if (i < 0) return null to null
        val prev = numbers.getOrNull(i - 1)?.let { hymnByNumber(bookId, it) }
        val next = numbers.getOrNull(i + 1)?.let { hymnByNumber(bookId, it) }
        return prev to next
    }

    suspend fun search(rawQuery: String): List<SearchHit> {
        val q = Normalize.text(rawQuery, normalization)
        if (q.length < 3) return emptyList() // trigram needs >= 3 chars
        // Trigram FTS matches substrings when the query is quoted as a phrase.
        val match = "\"" + q.replace("\"", " ") + "\""
        val rows = hymnDb.hymns().search(
            SimpleSQLiteQuery(
                "SELECT h.* FROM hymns h " +
                    "JOIN hymns_fts f ON h.rowid = f.rowid " +
                    "WHERE hymns_fts MATCH ? ORDER BY rank LIMIT 60",
                arrayOf<Any>(match),
            )
        )
        val candidates = rows.map { row ->
            Candidate(
                summary = row.toSummary(),
                normalizedTitle = Normalize.text(row.title, normalization),
                normalizedFirstLine = Normalize.text(row.firstLine, normalization),
                normalizedWriter = Normalize.text(row.writer ?: "", normalization),
                matchedLine = SearchRank.matchedLine(row.normalizedBody, q),
                ftsScore = 0.0,
            )
        }
        val hits = SearchRank.rank(candidates, q)
        // Replace the normalized matched line with the real lyric line
        // (original case) plus highlight ranges, decoded from the
        // stored pack JSON — the snippet the search UI shows.
        val rowsByKey = rows.associateBy { EntryKey(it.bookId, it.number) }
        return hits.map { hit ->
            val row = rowsByKey[EntryKey(hit.summary.bookId, hit.summary.number)] ?: return@map hit
            val song = runCatching { json.decodeFromString<PackSong>(row.bodyJson) }.getOrNull()
                ?: return@map hit
            val lines = listOf(song.title, song.firstLine) +
                song.verses.flatten() + (song.chorus ?: emptyList())
            val snippet = Snippet.find(lines, rawQuery, normalization) ?: return@map hit
            hit.copy(matchedLine = snippet.line, matchedSpans = snippet.spans)
        }
    }

    /**
     * A corrected query to offer when a search finds nothing, or null.
     * The vocabulary is the normalized words of every title, first
     * line and writer in the corpus; built per call, which is fine on
     * the zero-result path at v1.0 corpus sizes.
     */
    suspend fun didYouMean(rawQuery: String): String? {
        val vocabulary = mutableSetOf<String>()
        for (row in hymnDb.hymns().allHymns()) {
            vocabulary += Normalize.tokens(row.title, normalization)
            vocabulary += Normalize.tokens(row.firstLine, normalization)
            row.writer?.let { vocabulary += Normalize.tokens(it, normalization) }
        }
        return DidYouMean.suggest(rawQuery, vocabulary, normalization)
    }

    // ---- user data (keyed by entry: book + number) ----
    fun favouriteKeys(): Flow<List<EntryKey>> =
        userDb.user().favouriteKeys().map { rows -> rows.map { EntryKey(it.bookId, it.number) } }

    fun historyKeys(): Flow<List<EntryKey>> =
        userDb.user().historyKeys().map { rows -> rows.map { EntryKey(it.bookId, it.number) } }

    fun isFavourite(key: EntryKey): Flow<Boolean> = userDb.user().isFavourite(key.bookId, key.number)

    suspend fun setFavourite(key: EntryKey, on: Boolean) {
        if (on) userDb.user().addFavourite(FavouriteEntity(key.bookId, key.number, System.currentTimeMillis()))
        else userDb.user().removeFavourite(key.bookId, key.number)
    }

    suspend fun recordView(key: EntryKey) {
        userDb.user().recordView(HistoryEntity(key.bookId, key.number, System.currentTimeMillis()))
        userDb.user().pruneHistory()
    }

    suspend fun clearHistory() = userDb.user().clearHistory()

    suspend fun summariesForKeys(keys: List<EntryKey>): List<HymnSummary> =
        keys.mapNotNull { hymnDb.hymns().hymnByNumber(it.bookId, it.number)?.toSummary() }

    private fun HymnEntity.toSummary() = HymnSummary(id, bookId, number, title, firstLine)

    private fun HymnEntity.toEntry(): HymnEntry {
        val song = json.decodeFromString<PackSong>(bodyJson)
        return HymnEntry(
            bookId = bookId,
            number = number,
            text = HymnText(
                id = song.id,
                workTitle = song.work.title,
                tune = song.work.tune,
                meter = song.work.meter,
                scripture = song.work.scripture,
                topics = song.work.topics,
                writer = song.work.writer?.name,
                composer = song.work.composer?.name,
                language = song.language,
                title = song.title,
                firstLine = song.firstLine,
                verses = song.verses,
                chorus = song.chorus,
                chorusAfterEachVerse = song.chorusAfterEachVerse,
                solfa = song.solfa,
                source = song.source,
                proofread = song.proofread,
                status = song.status,
            ),
        )
    }
}
