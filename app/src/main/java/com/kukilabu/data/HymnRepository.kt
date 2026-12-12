package com.kukilabu.data

import androidx.sqlite.db.SimpleSQLiteQuery
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.HymnEntity
import com.kukilabu.data.db.HymnFtsSchema
import com.kukilabu.data.db.UserDb
import com.kukilabu.data.db.FavouriteEntity
import com.kukilabu.data.db.HistoryEntity
import com.kukilabu.data.db.SetlistEntity
import com.kukilabu.data.db.SetlistEntryEntity
import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.pack.PackSong
import com.kukilabu.domain.DidYouMean
import com.kukilabu.domain.EntryRows
import com.kukilabu.domain.Normalize
import com.kukilabu.domain.Candidate
import com.kukilabu.domain.SearchRank
import com.kukilabu.domain.SetlistOrder
import com.kukilabu.domain.Snippet
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.EntryRow
import com.kukilabu.domain.model.HymnEntry
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.HymnText
import com.kukilabu.domain.model.SearchHit
import com.kukilabu.domain.model.Setlist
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

    // The did-you-mean vocabulary, built lazily and cached (see
    // didYouMean): rebuilding it scanned every hymn in the corpus.
    // The cache is keyed by the normalization map instance it was
    // built with and dropped whenever an import lands, so it can
    // never outlive the corpus or the map it came from.
    @Volatile private var vocabulary: Set<String>? = null
    @Volatile private var vocabularyFor: Map<String, String>? = null

    /**
     * Imports [pack] unless the database already holds exactly this content
     * in the current index format (docs/DECISIONS.md D-28). The key compares
     * the pack's content fingerprint, not just its hand-set dataVersion, so a
     * pack with fewer books (for example, a settled-only release replacing a
     * dev build) always replaces the old rows.
     *
     * Returns the key to persist once the import has committed, or null when
     * no import was needed. The import itself is one immediate transaction
     * (clear + insert), so a crash before the key is saved only causes one
     * redundant re-import on the next launch, never mixed content.
     */
    suspend fun importIfChanged(pack: HymnPack, importedKey: String?): String? {
        normalization = pack.normalization
        val key = importKey(pack)
        if (key == importedKey && (pack.songs.isEmpty() || hymnDb.hymns().hymnCount() > 0)) return null
        importer.import(pack)
        vocabulary = null
        vocabularyFor = null
        return key
    }

    companion object {
        /**
         * Version of the derived search data (normalized columns, FTS rows).
         * Bump it whenever PackImporter changes what it derives from a pack,
         * so existing installs re-import even when the pack is unchanged.
         */
        const val INDEX_FORMAT = 1

        /** Search hits whose snippet is decoded from the stored pack JSON. */
        const val SNIPPET_LIMIT = 150

        /** The stored import key: content fingerprint (or dataVersion for old packs) + index format. */
        fun importKey(pack: HymnPack): String =
            "${pack.contentHash ?: "v${pack.dataVersion}"}:$INDEX_FORMAT"
    }

    fun books(): Flow<List<BookInfo>> = hymnDb.hymns().books().map { list ->
        list.map { BookInfo(it.id, it.title, it.edition, it.rightsStatus, it.hymnCount) }
    }

    fun hymnsInBook(bookId: String): Flow<List<HymnSummary>> =
        hymnDb.hymns().hymnsInBook(bookId).map { list -> list.map { it.toSummary() } }

    /** Every entry key in the corpus (the hymn-of-the-day pool). */
    suspend fun allEntryKeys(): List<EntryKey> =
        hymnDb.hymns().entryKeys().map { EntryKey(it.bookId, it.number) }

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

    /**
     * Ranked search, optionally within one book (D-30). The book filter is
     * applied in SQL, so the phrase search and its loosened fallback both
     * run inside the selected book, and nothing is capped before ranking:
     * every FTS match is ranked by tier, then by SQLite's rank. Snippets are
     * decoded only for the first [SNIPPET_LIMIT] hits; later hits show
     * their first line.
     */
    suspend fun search(rawQuery: String, bookId: String? = null): List<SearchHit> {
        val q = Normalize.text(rawQuery, normalization)
        if (q.length < 3) return emptyList() // trigram needs >= 3 chars
        // A search on a fresh database (no import yet) must return empty,
        // not throw: the FTS table is created by the driver-era ensure,
        // because the Support callback does not run on a driver-built
        // database (Room 2.8.5 — see HymnFtsSchema).
        HymnFtsSchema.ensure(hymnDb)
        // Trigram FTS matches substrings when the query is quoted as a phrase.
        var rows = ftsMatch("\"" + q.replace("\"", " ") + "\"", bookId)
        var hits = rankRows(rows, q)
        if (hits.isEmpty()) {
            // Phrase loosening (docs/PLAN.md §3): when the exact
            // phrase occurs nowhere, fall back to hymns containing
            // every query word somewhere in the text — the web
            // search's long-standing behaviour. It runs only when
            // the phrase result is empty, so phrase hits are never
            // reordered or extended (the golden set's exact-top-3
            // gate relies on that).
            val tokens = SearchRank.looseningTokens(q)
            if (tokens.size >= 2) {
                val loosened = ftsMatch(tokens.joinToString(" ") { "\"$it\"" }, bookId)
                if (loosened.isNotEmpty()) {
                    rows = loosened
                    hits = rankRows(loosened, q)
                }
            }
        }
        // Replace the normalized matched line with the real lyric line
        // (original case) plus highlight ranges, decoded from the
        // stored pack JSON — the snippet the search UI shows.
        val rowsByKey = rows.associateBy { EntryKey(it.bookId, it.number) }
        return hits.mapIndexed { index, hit ->
            if (index >= SNIPPET_LIMIT) return@mapIndexed hit.copy(matchedLine = null, matchedSpans = emptyList())
            val row = rowsByKey[EntryKey(hit.summary.bookId, hit.summary.number)]
                ?: return@mapIndexed hit.copy(matchedLine = null, matchedSpans = emptyList())
            val song = runCatching { json.decodeFromString<PackSong>(row.bodyJson) }.getOrNull()
                ?: return@mapIndexed hit.copy(matchedLine = null, matchedSpans = emptyList())
            val lines = listOf(song.title, song.firstLine) +
                song.verses.flatten() + (song.chorus ?: emptyList())
            // No real line to show (for example a writer-only hit): show the
            // first line rather than normalized lyric text.
            val snippet = Snippet.find(lines, rawQuery, normalization)
                ?: return@mapIndexed hit.copy(matchedLine = null, matchedSpans = emptyList())
            hit.copy(matchedLine = snippet.line, matchedSpans = snippet.spans)
        }
    }

    /**
     * One FTS MATCH against the trigram index, best rank first, optionally
     * within one book. No LIMIT: the corpus is a few hundred hymns, and a
     * cap here would cut results before tier ranking (D-30).
     */
    private suspend fun ftsMatch(match: String, bookId: String?): List<HymnEntity> {
        val sql = "SELECT h.* FROM hymns h " +
            "JOIN hymns_fts f ON h.rowid = f.rowid " +
            "WHERE hymns_fts MATCH ?" +
            (if (bookId != null) " AND h.bookId = ?" else "") +
            " ORDER BY rank"
        val args: Array<Any> = if (bookId != null) arrayOf(match, bookId) else arrayOf(match)
        return hymnDb.hymns().search(SimpleSQLiteQuery(sql, args))
    }

    /** Rank FTS rows into hits with the pure domain ranking. */
    private fun rankRows(rows: List<HymnEntity>, q: String): List<SearchHit> =
        SearchRank.rank(
            rows.map { row ->
                Candidate(
                    summary = row.toSummary(),
                    normalizedTitle = Normalize.text(row.title, normalization),
                    normalizedFirstLine = Normalize.text(row.firstLine, normalization),
                    normalizedWriter = Normalize.text(row.writer ?: "", normalization),
                    matchedLine = SearchRank.matchedLyrics(
                        row.normalizedBody, q, Normalize.text(row.writer ?: "", normalization),
                    ),
                    ftsScore = 0.0,
                )
            },
            q,
        )

    /**
     * A corrected query to offer when a search finds nothing, or null.
     * The vocabulary is the normalized words of every title, first
     * line and writer in the corpus. It used to be rebuilt from the
     * whole corpus on every zero-result query (each keystroke of a
     * failing search paid a full scan); it is now built once and
     * cached until an import replaces the corpus.
     */
    suspend fun didYouMean(rawQuery: String): String? {
        val cached = vocabulary
        val vocab = if (cached != null && vocabularyFor === normalization) {
            cached
        } else {
            buildVocabulary().also {
                vocabulary = it
                vocabularyFor = normalization
            }
        }
        return DidYouMean.suggest(rawQuery, vocab, normalization)
    }

    private suspend fun buildVocabulary(): Set<String> {
        val words = mutableSetOf<String>()
        for (row in hymnDb.hymns().allHymns()) {
            words += Normalize.tokens(row.title, normalization)
            words += Normalize.tokens(row.firstLine, normalization)
            row.writer?.let { words += Normalize.tokens(it, normalization) }
        }
        return words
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

    suspend fun removeFromHistory(key: EntryKey) =
        userDb.user().removeHistoryEntry(key.bookId, key.number)

    /** Summaries for [keys] in the order given (missing keys skipped), in one batched query. */
    suspend fun summariesForKeys(keys: List<EntryKey>): List<HymnSummary> {
        if (keys.isEmpty()) return emptyList()
        val byKey = hymnDb.hymns()
            .hymnsByKeys(keys.map { "${it.bookId}:${it.number}" })
            .associate { EntryKey(it.bookId, it.number) to it.toSummary() }
        return keys.mapNotNull { byKey[it] }
    }

    /**
     * Every key resolved to a row, in the caller's order, in one batched query:
     * a key whose hymn is no longer in the corpus (withdrawn hymns are left out
     * at import) keeps its row with a null summary, so favourites and history
     * can show it greyed with a remove action instead of silently vanishing.
     */
    suspend fun entryRows(keys: List<EntryKey>): List<EntryRow> {
        if (keys.isEmpty()) return emptyList()
        val byKey = hymnDb.hymns()
            .hymnsByKeys(keys.map { "${it.bookId}:${it.number}" })
            .associate { EntryKey(it.bookId, it.number) to it.toSummary() }
        return EntryRows.resolve(keys, byKey)
    }

    // ---- setlists (entry-keyed, position-ordered; docs/PLAN.md §5.2) ----

    fun setlists(): Flow<List<Setlist>> =
        userDb.user().setlistsWithCounts().map { rows -> rows.map { Setlist(it.id, it.name, it.entryCount) } }

    fun setlistEntries(setlistId: Long): Flow<List<EntryKey>> =
        userDb.user().setlistEntries(setlistId).map { rows -> rows.map { EntryKey(it.bookId, it.number) } }

    suspend fun createSetlist(name: String): Long =
        userDb.user().createSetlist(SetlistEntity(name = name, createdAt = System.currentTimeMillis()))

    suspend fun renameSetlist(setlistId: Long, name: String) =
        userDb.user().renameSetlist(setlistId, name)

    suspend fun deleteSetlist(setlistId: Long) {
        userDb.user().clearSetlistEntries(setlistId)
        userDb.user().deleteSetlist(setlistId)
    }

    suspend fun addToSetlist(setlistId: Long, key: EntryKey) {
        val dao = userDb.user()
        if (dao.setlistEntriesList(setlistId).any { it.bookId == key.bookId && it.number == key.number }) return
        val position = SetlistOrder.nextPosition(dao.positionsInSetlist(setlistId))
        dao.addSetlistEntry(SetlistEntryEntity(setlistId, key.bookId, key.number, position))
    }

    suspend fun removeFromSetlist(setlistId: Long, key: EntryKey) {
        val dao = userDb.user()
        dao.removeSetlistEntry(setlistId, key.bookId, key.number)
        // Close the position gap so play order stays 0..n-1.
        val remaining = dao.setlistEntriesList(setlistId)
        val resequenced = SetlistOrder.resequenced(remaining.size)
        remaining.forEachIndexed { i, e ->
            if (e.position != resequenced[i]) dao.addSetlistEntry(e.copy(position = resequenced[i]))
        }
    }

    /** Move an entry one step in the play order (delta -1 = up, +1 = down). */
    suspend fun moveInSetlist(setlistId: Long, key: EntryKey, delta: Int) {
        val dao = userDb.user()
        val entries = dao.setlistEntriesList(setlistId)
        val i = entries.indexOfFirst { it.bookId == key.bookId && it.number == key.number }
        val j = i + delta
        if (i < 0 || j < 0 || j >= entries.size) return
        val a = entries[i]
        val b = entries[j]
        dao.addSetlistEntry(a.copy(position = b.position))
        dao.addSetlistEntry(b.copy(position = a.position))
    }

    /** The setlist as shared JSON (domain/SetlistShare), or null if it is gone. */
    suspend fun exportSetlist(setlistId: Long): String? {
        val dao = userDb.user()
        val setlist = dao.setlistsWithCounts().first().firstOrNull { it.id == setlistId } ?: return null
        val keys = dao.setlistEntriesList(setlistId).map { EntryKey(it.bookId, it.number) }
        return com.kukilabu.domain.SetlistShare.encode(setlist.name, keys)
    }

    /**
     * Import a shared setlist: entries are validated against the
     * corpus, unknown keys are reported in the result (never silently
     * dropped), and the known ones land in a new setlist in order.
     * Null when the text is not a shared setlist at all.
     */
    suspend fun importSetlist(text: String): com.kukilabu.domain.model.SetlistImport? {
        val (name, keys) = com.kukilabu.domain.SetlistShare.decode(text) ?: return null
        val known = mutableListOf<EntryKey>()
        val unknown = mutableListOf<EntryKey>()
        for (key in keys) {
            if (hymnDb.hymns().hymnByNumber(key.bookId, key.number) != null) known += key else unknown += key
        }
        val id = createSetlist(name)
        known.forEach { addToSetlist(id, it) }
        return com.kukilabu.domain.model.SetlistImport(id, name, known.size, unknown)
    }

    /** The entries either side of [key] in the setlist's play order. */
    suspend fun setlistNeighbours(setlistId: Long, key: EntryKey): Pair<EntryKey?, EntryKey?> {
        val entries = userDb.user().setlistEntriesList(setlistId)
            .map { EntryKey(it.bookId, it.number) }
        val i = entries.indexOf(key)
        if (i < 0) return null to null
        return entries.getOrNull(i - 1) to entries.getOrNull(i + 1)
    }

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
