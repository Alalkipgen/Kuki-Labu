package com.kukilabu.data

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import androidx.sqlite.db.SimpleSQLiteQuery
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.HymnEntity
import com.kukilabu.data.db.HymnFtsSchema
import com.kukilabu.data.db.UserDb
import com.kukilabu.data.db.CollectionEntity
import com.kukilabu.data.db.CollectionEntryEntity
import com.kukilabu.data.db.FavouriteEntity
import com.kukilabu.data.db.HistoryEntity
import com.kukilabu.data.db.SetlistEntity
import com.kukilabu.data.db.SetlistEntryEntity
import com.kukilabu.data.db.UserChordsEntity
import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.HymnPackMeta
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.pack.PackSong
import com.kukilabu.domain.Backup
import com.kukilabu.domain.BookOrder
import com.kukilabu.domain.DidYouMean
import com.kukilabu.domain.EntryRows
import com.kukilabu.domain.NoSpaceSearch
import com.kukilabu.domain.Normalize
import com.kukilabu.domain.RepeatMarks
import com.kukilabu.domain.Candidate
import com.kukilabu.domain.CollectionsMove
import com.kukilabu.domain.SearchRank
import com.kukilabu.domain.SetlistOrder
import com.kukilabu.domain.SetlistShare
import com.kukilabu.domain.Snippet
import com.kukilabu.domain.SyncFile
import com.kukilabu.domain.SyncMerge
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.DeletedCollection
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.EntryRow
import com.kukilabu.domain.model.FavouriteCollection
import com.kukilabu.domain.model.HistoryItem
import com.kukilabu.domain.model.HymnEntry
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.HymnText
import com.kukilabu.domain.model.RemovedFavourite
import com.kukilabu.domain.model.SearchHit
import com.kukilabu.domain.model.Setlist
import com.kukilabu.domain.model.SetlistImport
import com.kukilabu.domain.model.SetlistImportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** The only door to storage (AGENTS.md). UI and ViewModels talk to this. */
class HymnRepository(
    private val hymnDb: HymnDb,
    private val userDb: UserDb,
    private val importer: PackImporter,
    private val json: Json,
) {
    @Volatile private var normalization: Map<String, String> = emptyMap()

    /** A search cache with the normalization map it was built with, published as one value. */
    private class Cached<T>(val forMap: Map<String, String>, val value: T)

    // The did-you-mean vocabulary, built lazily and cached (see
    // didYouMean): rebuilding it scanned every hymn in the corpus.
    // The cache is keyed by the normalization map instance it was
    // built with and dropped whenever an import lands, so it can
    // never outlive the corpus or the map it came from.
    @Volatile private var vocabulary: Cached<Set<String>>? = null

    // The compact lines for "Ignoring spaces" (D-42), cached the same way.
    @Volatile private var noSpaceIndex: Cached<List<NoSpaceSearch.Entry>>? = null

    /**
     * The launch fast path (see docs/DECISIONS.md): true when [meta] (the pack's sidecar)
     * says the database already holds this content in the current index
     * format. The repository then adopts the pack's normalization from the
     * sidecar and the caller skips parsing the full pack. Any doubt — a
     * different key, or an empty table where the pack has songs — returns
     * false and the caller falls back to [importIfChanged].
     */
    suspend fun isImported(meta: HymnPackMeta, importedKey: String?): Boolean {
        if (importKey(meta.contentHash, meta.dataVersion) != importedKey) return false
        if (meta.songCount > 0 && hymnDb.hymns().hymnCount() == 0) return false
        normalization = meta.normalization
        return true
    }

    /**
     * Imports [pack] unless the database already holds exactly this content
     * in the current index format (see docs/DECISIONS.md). The key compares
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
        val key = importKey(pack)
        if (key == importedKey && (pack.songs.isEmpty() || hymnDb.hymns().hymnCount() > 0)) {
            normalization = pack.normalization
            return null
        }
        importer.import(pack)
        // Only now are the rows this pack's: a failed import keeps the old rows and their normalization.
        normalization = pack.normalization
        vocabulary = null
        noSpaceIndex = null
        return key
    }

    companion object {
        /**
         * Version of the derived search data (normalized columns, FTS rows).
         * Bump it whenever PackImporter changes what it derives from a pack,
         * so existing installs re-import even when the pack is unchanged.
         */
        const val INDEX_FORMAT = 2

        /** Search hits whose snippet is decoded from the stored pack JSON. */
        const val SNIPPET_LIMIT = 150

        /** Keys per batched IN (...) lookup, under SQLite's 999-parameter limit. */
        const val LOOKUP_BATCH = 900

        /** The stored import key: content fingerprint (or dataVersion for old packs) + index format. */
        fun importKey(pack: HymnPack): String = importKey(pack.contentHash, pack.dataVersion)

        fun importKey(contentHash: String?, dataVersion: Int): String =
            "${contentHash ?: "v$dataVersion"}:$INDEX_FORMAT"
    }

    /** Every book in the order every book bar shows them: Houbungla, Ladeilhen, Lachom, then the rest. */
    fun books(): Flow<List<BookInfo>> = hymnDb.hymns().books().map { list ->
        BookOrder.sorted(list.map { BookInfo(it.id, it.title, it.edition, it.rightsStatus, it.hymnCount) })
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
     * Ranked search, optionally within one book (see docs/DECISIONS.md). The book filter is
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
            // Phrase loosening (docs/ARCHITECTURE.md §5): when the exact
            // phrase occurs nowhere, fall back to hymns containing
            // every query word somewhere in the text. It runs only when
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
            val lines = snippetLines(song)
            // A lyric-tier hit shows a lyric line (D-42): the title is only
            // tried when no lyric line has a query word. No real line to
            // show (for example a writer-only hit): show the first line
            // rather than normalized lyric text.
            val snippet = (if (hit.tier >= SearchRank.TIER_FIRST_LINE) Snippet.find(lines.drop(1), rawQuery, normalization) else null)
                ?: Snippet.find(lines, rawQuery, normalization)
                ?: return@mapIndexed hit.copy(matchedLine = null, matchedSpans = emptyList())
            hit.copy(matchedLine = snippet.line, matchedSpans = snippet.spans)
        }
    }

    /** Title, first line, verse and chorus lines (repeat marks left out, D-199): the lines a snippet may show. */
    private fun snippetLines(song: PackSong): List<String> =
        listOf(song.title, song.firstLine) + (song.verses.flatten() + song.chorus.orEmpty()).map(RepeatMarks::strip)

    /**
     * "Ignoring spaces" (D-42): hymns with a line that contains the query
     * once every space is removed from both ("kalen na" finds "Ka lenna"
     * and "kalenna"), within [bookId] when given, minus [exclude] (the
     * normal results). Tier [SearchRank.TIER_NO_SPACE], in corpus order,
     * each with its matching line as the snippet. Kept apart from
     * [search] so the normal results and their ranking are unchanged.
     */
    suspend fun searchIgnoringSpaces(
        rawQuery: String,
        bookId: String? = null,
        exclude: Set<EntryKey> = emptySet(),
    ): List<SearchHit> {
        val q = NoSpaceSearch.compactQuery(Normalize.text(rawQuery, normalization)) ?: return emptyList()
        val matches = NoSpaceSearch.matches(noSpaceEntries(), q, bookId, exclude)
        if (matches.isEmpty()) return emptyList()
        val rows = hymnsByKeysBatched(matches.take(SNIPPET_LIMIT).map { it.key })
            .associateBy { EntryKey(it.bookId, it.number) }
        return matches.mapIndexed { index, entry ->
            val hit = SearchHit(entry.summary, SearchRank.TIER_NO_SPACE, matchedLine = null)
            if (index >= SNIPPET_LIMIT) return@mapIndexed hit
            val song = rows[entry.key]?.let { row -> runCatching { json.decodeFromString<PackSong>(row.bodyJson) }.getOrNull() }
                ?: return@mapIndexed hit
            val snippet = NoSpaceSearch.snippet(snippetLines(song), rawQuery, normalization)
                ?: return@mapIndexed hit
            hit.copy(matchedLine = snippet.line, matchedSpans = snippet.spans)
        }
    }

    /** The compact lines of every hymn, built once per corpus off the main thread. */
    private suspend fun noSpaceEntries(): List<NoSpaceSearch.Entry> {
        val variants = normalization
        noSpaceIndex?.let { if (it.forMap === variants) return it.value }
        val rows = hymnDb.hymns().allHymns()
        val built = withContext(Dispatchers.Default) {
            rows.sortedBy { it.rowid }.mapNotNull { row ->
                val song = runCatching { json.decodeFromString<PackSong>(row.bodyJson) }.getOrNull()
                    ?: return@mapNotNull null
                NoSpaceSearch.entryOf(row.toSummary(), snippetLines(song), variants)
            }
        }
        noSpaceIndex = Cached(variants, built)
        return built
    }

    /**
     * One FTS MATCH against the trigram index, best rank first, optionally
     * within one book. No LIMIT: the corpus is a few hundred hymns, and a
     * cap here would cut results before tier ranking (see docs/DECISIONS.md).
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
        // One map for the whole call: an import that lands meanwhile
        // can't tag words built with one map as the other's.
        val variants = normalization
        val vocab = vocabulary?.takeIf { it.forMap === variants }?.value
            ?: buildVocabulary(variants).also { vocabulary = Cached(variants, it) }
        return DidYouMean.suggest(rawQuery, vocab, variants)
    }

    private suspend fun buildVocabulary(variants: Map<String, String>): Set<String> {
        val words = mutableSetOf<String>()
        for (row in hymnDb.hymns().allHymns()) {
            words += Normalize.tokens(row.title, variants)
            words += Normalize.tokens(row.firstLine, variants)
            row.writer?.let { words += Normalize.tokens(it, variants) }
        }
        return words
    }

    // ---- user data (keyed by entry: book + number) ----
    fun favouriteKeys(): Flow<List<EntryKey>> =
        userDb.user().favouriteKeys().map { rows -> rows.map { EntryKey(it.bookId, it.number) } }

    fun historyKeys(): Flow<List<EntryKey>> =
        userDb.user().historyKeys().map { rows -> rows.map { EntryKey(it.bookId, it.number) } }

    fun isFavourite(key: EntryKey): Flow<Boolean> = userDb.user().isFavourite(key.bookId, key.number)

    /** Turning a favourite off also takes the hymn out of every collection (see [removeFavourite]). */
    suspend fun setFavourite(key: EntryKey, on: Boolean) {
        if (on) userDb.user().addFavourite(FavouriteEntity(key.bookId, key.number, System.currentTimeMillis()))
        else removeFavourite(key)
    }

    /**
     * Un-favourites [key] and takes it out of every collection, in one
     * transaction (every hymn in a collection is a favourite). Null when it
     * was not a favourite; otherwise what [restoreFavourite] puts back.
     */
    suspend fun removeFavourite(key: EntryKey): RemovedFavourite? = userTransaction {
        val dao = userDb.user()
        val addedAt = dao.favouriteAddedAt(key.bookId, key.number) ?: return@userTransaction null
        val collectionIds = dao.collectionIdsOfNow(key.bookId, key.number)
        dao.removeFromAllCollections(key.bookId, key.number)
        dao.removeFavourite(key.bookId, key.number)
        RemovedFavourite(key, addedAt, collectionIds)
    }

    /** Undo of [removeFavourite]: the favourite with its old time, back in the collections that still exist. */
    suspend fun restoreFavourite(removed: RemovedFavourite) = userTransaction {
        val dao = userDb.user()
        val key = removed.key
        dao.restoreFavourites(listOf(FavouriteEntity(key.bookId, key.number, removed.addedAt)))
        val existing = dao.collectionsList().map { it.id }.toSet()
        dao.addCollectionEntries(
            removed.collectionIds.filter { it in existing }.map { CollectionEntryEntity(it, key.bookId, key.number) },
        )
    }

    suspend fun recordView(key: EntryKey) {
        userDb.user().recordView(HistoryEntity(key.bookId, key.number, System.currentTimeMillis()))
        userDb.user().pruneHistory()
    }

    /** History with the time each hymn was last opened, newest first (the Saved tab's day groups). */
    fun history(): Flow<List<HistoryItem>> =
        userDb.user().historyEntries().map { rows ->
            rows.map { HistoryItem(EntryKey(it.bookId, it.number), it.viewedAt) }
        }

    suspend fun clearHistory() = userDb.user().clearHistory()

    /**
     * Undo of Clear history: puts [items] back with their original times.
     * A hymn opened again in between keeps its newer time.
     */
    suspend fun restoreHistory(items: List<HistoryItem>) {
        if (items.isEmpty()) return
        userDb.user().restoreHistory(items.map { HistoryEntity(it.key.bookId, it.key.number, it.viewedAt) })
        userDb.user().pruneHistory()
    }

    suspend fun removeFromHistory(key: EntryKey) =
        userDb.user().removeHistoryEntry(key.bookId, key.number)

    /** Summaries for [keys] in the order given (missing keys skipped), in one batched query. */
    suspend fun summariesForKeys(keys: List<EntryKey>): List<HymnSummary> {
        if (keys.isEmpty()) return emptyList()
        val byKey = hymnsByKeysBatched(keys)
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
        val byKey = hymnsByKeysBatched(keys)
            .associate { EntryKey(it.bookId, it.number) to it.toSummary() }
        return EntryRows.resolve(keys, byKey)
    }

    /**
     * hymnsByKeys in chunks of [LOOKUP_BATCH] keys, under SQLite's
     * classic 999-parameter limit whatever the list length (see docs/DECISIONS.md).
     */
    private suspend fun hymnsByKeysBatched(keys: List<EntryKey>): List<HymnEntity> =
        keys.distinct().chunked(LOOKUP_BATCH).flatMap { chunk ->
            hymnDb.hymns().hymnsByKeys(chunk.map { "${it.bookId}:${it.number}" })
        }

    /**
     * Runs a multi-statement user-data change as one immediate transaction
     * (see docs/DECISIONS.md): a failure part-way leaves the setlist exactly as it was.
     * DAO calls inside the block run on the transaction's connection.
     */
    private suspend fun <R> userTransaction(block: suspend () -> R): R =
        userDb.useWriterConnection { transactor -> transactor.immediateTransaction { block() } }

    // ---- the reader's own chords (a ChordPro document per entry; domain/ChordSheet) ----

    fun userChords(key: EntryKey): Flow<String?> = userDb.user().userChords(key.bookId, key.number)

    suspend fun saveUserChords(key: EntryKey, chordPro: String) =
        userDb.user().saveUserChords(UserChordsEntity(key.bookId, key.number, chordPro, System.currentTimeMillis()))

    suspend fun removeUserChords(key: EntryKey) = userDb.user().removeUserChords(key.bookId, key.number)

    // ---- collections: groups inside Favourites; every hymn in one is a favourite ----

    fun collections(): Flow<List<FavouriteCollection>> =
        userDb.user().collectionsWithCounts().map { rows -> rows.map { FavouriteCollection(it.id, it.name, it.entryCount) } }

    /** A collection's hymns in book + number order, like Favourites. */
    fun collectionEntries(collectionId: Long): Flow<List<EntryKey>> =
        userDb.user().collectionEntryKeys(collectionId).map { rows -> rows.map { EntryKey(it.bookId, it.number) } }

    /** The collections [key] is in. */
    fun collectionIdsOf(key: EntryKey): Flow<Set<Long>> =
        userDb.user().collectionIdsOf(key.bookId, key.number).map { it.toSet() }

    /** A new collection named [name], or the one already named so (ignoring case); null for a blank name. */
    suspend fun createCollection(name: String): Long? = userTransaction {
        val dao = userDb.user()
        val bounded = SetlistShare.boundedName(name)
        if (bounded.isEmpty()) return@userTransaction null
        CollectionsMove.targetFor(bounded, dao.collectionsList().map { it.id to it.name })
            ?: dao.createCollection(CollectionEntity(name = bounded, createdAt = System.currentTimeMillis()))
    }

    /** False when the name is blank or another collection has it (ignoring case). */
    suspend fun renameCollection(collectionId: Long, name: String): Boolean = userTransaction {
        val dao = userDb.user()
        val bounded = SetlistShare.boundedName(name)
        val other = CollectionsMove.targetFor(bounded, dao.collectionsList().map { it.id to it.name })
        if (bounded.isEmpty() || (other != null && other != collectionId)) return@userTransaction false
        dao.renameCollection(collectionId, bounded)
        true
    }

    /** Deletes the collection; its hymns stay favourites. What [restoreCollection] puts back. */
    suspend fun deleteCollection(collectionId: Long): DeletedCollection? = userTransaction {
        val dao = userDb.user()
        val c = dao.collection(collectionId) ?: return@userTransaction null
        val entries = dao.collectionEntriesList(collectionId).map { EntryKey(it.bookId, it.number) }
        dao.clearCollectionEntries(collectionId)
        dao.deleteCollection(collectionId)
        DeletedCollection(c.name, c.createdAt, c.syncId, entries)
    }

    /** Undo of [deleteCollection]: the same collection (same shared ID), its hymns favourited again if needed. */
    suspend fun restoreCollection(deleted: DeletedCollection): Long = userTransaction {
        val dao = userDb.user()
        val id = dao.collectionBySyncId(deleted.syncId)?.id
            ?: dao.createCollection(CollectionEntity(name = deleted.name, createdAt = deleted.createdAt, syncId = deleted.syncId))
        dao.addCollectionEntries(deleted.entries.map { CollectionEntryEntity(id, it.bookId, it.number) })
        dao.favouriteCollectionEntries(System.currentTimeMillis())
        id
    }

    /** Adds [key] to the collection, and to Favourites when it is not one yet. */
    suspend fun addToCollection(collectionId: Long, key: EntryKey) = userTransaction {
        val dao = userDb.user()
        if (dao.collection(collectionId) == null) return@userTransaction
        dao.restoreFavourites(listOf(FavouriteEntity(key.bookId, key.number, System.currentTimeMillis())))
        dao.addCollectionEntries(listOf(CollectionEntryEntity(collectionId, key.bookId, key.number)))
    }

    /** Takes [key] out of the collection only; it stays a favourite. */
    suspend fun removeFromCollection(collectionId: Long, key: EntryKey) =
        userDb.user().removeCollectionEntry(collectionId, key.bookId, key.number)

    // ---- backup (domain/Backup): the user's rows out, and added back ----

    /**
     * Favourites, collections, history, setlists and chords as a backup's
     * lists (no settings), read in one transaction: a change made
     * meanwhile is in the backup whole or not at all.
     */
    suspend fun backupRows(createdAt: Long): Backup.Contents = userTransaction {
        val dao = userDb.user()
        val collections = backupCollections()
        Backup.Contents(
            app = Backup.APP,
            format = Backup.formatFor(collections),
            createdAt = createdAt,
            favourites = dao.allFavourites().map { Backup.Favourite(it.bookId, it.number, it.addedAt) },
            history = dao.allHistory().map { Backup.Viewed(it.bookId, it.number, it.viewedAt) },
            setlists = backupSetlists(),
            chords = dao.allUserChords().map { Backup.Chords(it.bookId, it.number, it.chordPro, it.updatedAt) },
            collections = collections,
        )
    }

    private suspend fun backupCollections(): List<Backup.Collection> {
        val dao = userDb.user()
        val entries = dao.allCollectionEntries().groupBy { it.collectionId }
        return dao.collectionsList().map { c ->
            Backup.Collection(c.name, c.createdAt, entries[c.id].orEmpty().map { Backup.Entry(it.bookId, it.number) })
        }
    }

    private suspend fun backupSetlists(): List<Backup.Setlist> {
        val dao = userDb.user()
        return dao.setlistsList().map { s ->
            Backup.Setlist(s.name, s.createdAt, dao.setlistEntriesList(s.id).map { Backup.Entry(it.bookId, it.number) })
        }
    }

    /**
     * Adds a backup's rows in one transaction: favourites and history the
     * phone lacks, setlists it does not already have, and chord sheets
     * newer than the phone's. A collection goes into the phone's one with
     * the same name (ignoring case), or a new one, and its hymns become
     * favourites too. Nothing is removed. Hymns not in this
     * corpus are kept, like a favourite whose hymn was withdrawn.
     */
    suspend fun restoreRows(contents: Backup.Contents): Backup.Restored = userTransaction {
        val dao = userDb.user()
        val favourites = dao.allFavourites().map { EntryKey(it.bookId, it.number) }.toSet()
        val newFavourites = contents.favourites.filter { EntryKey(it.book, it.number) !in favourites }
        dao.restoreFavourites(newFavourites.map { FavouriteEntity(it.book, it.number, it.addedAt) })
        val viewed = dao.allHistory().map { EntryKey(it.bookId, it.number) }.toSet()
        val newHistory = contents.history.filter { EntryKey(it.book, it.number) !in viewed }
        dao.restoreHistory(newHistory.map { HistoryEntity(it.book, it.number, it.viewedAt) })
        dao.pruneHistory()
        val newSetlists = Backup.setlistsToAdd(backupSetlists(), contents.setlists)
        newSetlists.forEach { s ->
            val id = dao.createSetlist(SetlistEntity(name = s.name, createdAt = s.createdAt))
            s.entries.forEachIndexed { position, e ->
                dao.addSetlistEntry(SetlistEntryEntity(id, e.book, e.number, position))
            }
        }
        val chordsAt = dao.allUserChords().associate { EntryKey(it.bookId, it.number) to it.updatedAt }
        val newChords = Backup.chordsToSave(chordsAt, contents.chords)
        newChords.forEach { dao.saveUserChords(UserChordsEntity(it.book, it.number, it.chordPro, it.updatedAt)) }
        val favouritesBefore = dao.allFavourites().size
        var collectionsAdded = 0
        contents.collections.forEach { c ->
            val existing = CollectionsMove.targetFor(c.name, dao.collectionsList().map { it.id to it.name })
            val id = existing ?: dao.createCollection(CollectionEntity(name = c.name, createdAt = c.createdAt))
            val had = dao.collectionEntriesList(id).map { EntryKey(it.bookId, it.number) }.toSet()
            val add = c.entries.filter { EntryKey(it.book, it.number) !in had }
            dao.addCollectionEntries(add.map { CollectionEntryEntity(id, it.book, it.number) })
            if (existing == null || add.isNotEmpty()) collectionsAdded++
        }
        dao.favouriteCollectionEntries(System.currentTimeMillis())
        Backup.Restored(
            favourites = newFavourites.size + (dao.allFavourites().size - favouritesBefore),
            collections = collectionsAdded,
            history = newHistory.size,
            setlists = newSetlists.size,
            chords = newChords.size,
        )
    }

    // ---- Drive sync (domain/SyncMerge): the phone's rows out, a merge's changes in ----

    /**
     * Favourites, collections, setlists and chords as the sync file holds
     * them; per-hymn times live in the settings. Read in one transaction,
     * so a setlist saved meanwhile is never read without its hymns.
     */
    suspend fun syncRows(): SyncFile.Contents = userTransaction { readSyncRows() }

    private suspend fun readSyncRows(): SyncFile.Contents {
        val dao = userDb.user()
        val entries = dao.allSetlistEntries().groupBy { it.setlistId }
        val inCollections = dao.allCollectionEntries().groupBy { it.collectionId }
        return SyncFile.of(
            favourites = dao.allFavourites().map { SyncFile.Favourite(it.bookId, it.number, it.addedAt) },
            setlists = dao.setlistsList().map { s ->
                SyncFile.Setlist(s.syncId, s.name, s.createdAt, entries[s.id].orEmpty().map { Backup.Entry(it.bookId, it.number) })
            },
            chords = dao.allUserChords().map { SyncFile.Chords(it.bookId, it.number, it.chordPro, it.updatedAt) },
            collections = dao.collectionsList().map { c ->
                SyncFile.Collection(c.syncId, c.name, c.createdAt, inCollections[c.id].orEmpty().map { Backup.Entry(it.bookId, it.number) })
            },
        )
    }

    /**
     * Writes a sync's [changes] in one transaction, unless the rows are no
     * longer what [read] held (the reader changed something while the sync
     * was out): then nothing is written, and false says to sync again.
     * A setlist or collection is found by its shared ID; a setlist's
     * hymns are written in order. Afterwards every hymn in a collection
     * is a favourite, as the merge left it.
     */
    suspend fun applySyncChanges(read: SyncFile.Contents, changes: SyncMerge.PhoneChanges): Boolean = userTransaction {
        val was = SyncFile.clean(read)
        val now = SyncFile.clean(readSyncRows())
        if (now.favourites != was.favourites || now.setlists != was.setlists || now.chords != was.chords ||
            now.collections != was.collections
        ) {
            return@userTransaction false
        }
        val dao = userDb.user()
        changes.favouritesRemoved.forEach { dao.removeFavourite(it.bookId, it.number) }
        dao.restoreFavourites(changes.favouritesAdded.map { FavouriteEntity(it.book, it.number, it.addedAt) })
        changes.setlistsRemoved.forEach { syncId ->
            dao.setlistBySyncId(syncId)?.let {
                dao.clearSetlistEntries(it.id)
                dao.deleteSetlist(it.id)
            }
        }
        changes.setlistsSaved.forEach { s ->
            val id = dao.setlistBySyncId(s.id)?.also { dao.renameSetlist(it.id, s.name) }?.id
                ?: dao.createSetlist(SetlistEntity(name = s.name, createdAt = s.createdAt, syncId = s.id))
            dao.clearSetlistEntries(id)
            s.entries.forEachIndexed { position, e -> dao.addSetlistEntry(SetlistEntryEntity(id, e.book, e.number, position)) }
        }
        changes.collectionsRemoved.forEach { syncId ->
            dao.collectionBySyncId(syncId)?.let {
                dao.clearCollectionEntries(it.id)
                dao.deleteCollection(it.id)
            }
        }
        changes.collectionsSaved.forEach { c ->
            val id = dao.collectionBySyncId(c.id)?.also { dao.renameCollection(it.id, c.name) }?.id
                ?: dao.createCollection(CollectionEntity(name = c.name, createdAt = c.createdAt, syncId = c.id))
            dao.clearCollectionEntries(id)
            dao.addCollectionEntries(c.entries.map { CollectionEntryEntity(id, it.book, it.number) })
        }
        dao.favouriteCollectionEntries(System.currentTimeMillis())
        changes.chordsRemoved.forEach { dao.removeUserChords(it.bookId, it.number) }
        changes.chordsSaved.forEach { dao.saveUserChords(UserChordsEntity(it.book, it.number, it.chordPro, it.updatedAt)) }
        true
    }

    // ---- setlists (entry-keyed, position-ordered) ----

    fun setlists(): Flow<List<Setlist>> =
        userDb.user().setlistsWithCounts().map { rows -> rows.map { Setlist(it.id, it.name, it.entryCount) } }

    fun setlistEntries(setlistId: Long): Flow<List<EntryKey>> =
        userDb.user().setlistEntries(setlistId).map { rows -> rows.map { EntryKey(it.bookId, it.number) } }

    /** The setlists this hymn is already in. */
    fun setlistIdsOf(key: EntryKey): Flow<Set<Long>> =
        userDb.user().setlistIdsOf(key.bookId, key.number).map { it.toSet() }

    suspend fun createSetlist(name: String): Long =
        userDb.user().createSetlist(
            SetlistEntity(name = SetlistShare.boundedName(name), createdAt = System.currentTimeMillis()),
        )

    suspend fun renameSetlist(setlistId: Long, name: String) =
        userDb.user().renameSetlist(setlistId, SetlistShare.boundedName(name))

    suspend fun deleteSetlist(setlistId: Long) = userTransaction {
        userDb.user().clearSetlistEntries(setlistId)
        userDb.user().deleteSetlist(setlistId)
    }

    suspend fun addToSetlist(setlistId: Long, key: EntryKey) = userTransaction {
        val dao = userDb.user()
        if (dao.setlistEntriesList(setlistId).any { it.bookId == key.bookId && it.number == key.number }) {
            return@userTransaction
        }
        val position = SetlistOrder.nextPosition(dao.positionsInSetlist(setlistId))
        dao.addSetlistEntry(SetlistEntryEntity(setlistId, key.bookId, key.number, position))
    }

    suspend fun removeFromSetlist(setlistId: Long, key: EntryKey) = userTransaction {
        val dao = userDb.user()
        dao.removeSetlistEntry(setlistId, key.bookId, key.number)
        // Close the position gap so play order stays 0..n-1.
        val remaining = dao.setlistEntriesList(setlistId)
        val resequenced = SetlistOrder.resequenced(remaining.size)
        remaining.forEachIndexed { i, e ->
            if (e.position != resequenced[i]) dao.addSetlistEntry(e.copy(position = resequenced[i]))
        }
    }

    /**
     * Undo of [removeFromSetlist]: [key] back at [index] of the play order
     * (domain/SetlistOrder.restored). Nothing happens when the setlist is
     * gone or already holds the hymn.
     */
    suspend fun restoreToSetlist(setlistId: Long, key: EntryKey, index: Int) = userTransaction {
        val dao = userDb.user()
        if (dao.setlistsList().none { it.id == setlistId }) return@userTransaction
        val entries = dao.setlistEntriesList(setlistId)
        val byKey = entries.associateBy { EntryKey(it.bookId, it.number) }
        if (key in byKey) return@userTransaction
        SetlistOrder.restored(entries.map { EntryKey(it.bookId, it.number) }, key, index)
            .forEachIndexed { position, k ->
                val entry = byKey[k]
                if (entry == null) {
                    dao.addSetlistEntry(SetlistEntryEntity(setlistId, k.bookId, k.number, position))
                } else if (entry.position != position) {
                    dao.addSetlistEntry(entry.copy(position = position))
                }
            }
    }

    /**
     * Adds [keys] to the setlist named [name] — created when there is none —
     * skipping hymns it already holds, in one transaction (domain/CollectionsMove).
     * Used to fold the old collections into setlists; safe to repeat.
     */
    suspend fun mergeIntoSetlist(name: String, keys: List<EntryKey>): Long = userTransaction {
        val dao = userDb.user()
        val existing = dao.setlistsList().map { it.id to it.name }
        val id = CollectionsMove.targetFor(name, existing)
            ?: dao.createSetlist(
                SetlistEntity(name = SetlistShare.boundedName(name), createdAt = System.currentTimeMillis()),
            )
        val entries = dao.setlistEntriesList(id)
        val positions = entries.map { it.position }.toMutableList()
        val toAdd = CollectionsMove.entriesToAdd(entries.map { EntryKey(it.bookId, it.number) }, keys)
        toAdd.forEach { key ->
            val position = SetlistOrder.nextPosition(positions)
            dao.addSetlistEntry(SetlistEntryEntity(id, key.bookId, key.number, position))
            positions += position
        }
        id
    }

    /** Move an entry one step in the play order (delta -1 = up, +1 = down). */
    suspend fun moveInSetlist(setlistId: Long, key: EntryKey, delta: Int) = userTransaction {
        val dao = userDb.user()
        val entries = dao.setlistEntriesList(setlistId)
        val i = entries.indexOfFirst { it.bookId == key.bookId && it.number == key.number }
        val j = i + delta
        if (i < 0 || j < 0 || j >= entries.size) return@userTransaction
        val a = entries[i]
        val b = entries[j]
        dao.addSetlistEntry(a.copy(position = b.position))
        dao.addSetlistEntry(b.copy(position = a.position))
    }

    /**
     * The setlist in the order a drag left it (D-61): positions 0..n-1 in
     * [order] (domain/SetlistOrder.reordered), written in one transaction.
     */
    suspend fun reorderSetlist(setlistId: Long, order: List<EntryKey>) = userTransaction {
        val dao = userDb.user()
        val entries = dao.setlistEntriesList(setlistId)
        val byKey = entries.associateBy { EntryKey(it.bookId, it.number) }
        SetlistOrder.reordered(entries.map { EntryKey(it.bookId, it.number) }, order)
            .forEachIndexed { position, key ->
                val entry = byKey.getValue(key)
                if (entry.position != position) dao.addSetlistEntry(entry.copy(position = position))
            }
    }

    /** The setlist as shared JSON (domain/SetlistShare), or null if it is gone. */
    suspend fun exportSetlist(setlistId: Long): String? {
        val dao = userDb.user()
        val setlist = dao.setlistsWithCounts().first().firstOrNull { it.id == setlistId } ?: return null
        val keys = dao.setlistEntriesList(setlistId).map { EntryKey(it.bookId, it.number) }
        return com.kukilabu.domain.SetlistShare.encode(setlist.name, keys)
    }

    /**
     * Import a shared setlist: the text is bounded before parsing
     * (domain/SetlistShare), entries are validated against the corpus in
     * batched lookups, unknown keys are reported in the result (never
     * silently dropped), and the setlist plus its known entries are
     * written in one transaction, in order (see docs/DECISIONS.md).
     */
    suspend fun importSetlist(text: String): SetlistImportResult {
        val decoded = when (val d = SetlistShare.parse(text)) {
            is SetlistShare.Decoded.Ok -> d
            SetlistShare.Decoded.NotASetlist -> return SetlistImportResult.NotASetlist
            SetlistShare.Decoded.TooLarge -> return SetlistImportResult.TooLarge
        }
        val existing = hymnsByKeysBatched(decoded.keys).map { EntryKey(it.bookId, it.number) }.toSet()
        val (known, unknown) = decoded.keys.partition { it in existing }
        val id = userTransaction {
            val dao = userDb.user()
            val newId = dao.createSetlist(SetlistEntity(name = decoded.name, createdAt = System.currentTimeMillis()))
            known.forEachIndexed { position, key ->
                dao.addSetlistEntry(SetlistEntryEntity(newId, key.bookId, key.number, position))
            }
            newId
        }
        return SetlistImportResult.Imported(SetlistImport(id, decoded.name, known.size, unknown))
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
                title = song.title,
                firstLine = song.firstLine,
                verses = song.verses,
                chorus = song.chorus,
                chorusAfterEachVerse = song.chorusAfterEachVerse,
                solfa = song.solfa,
                source = song.source,
                proofread = song.proofread,
                status = song.status,
                key = song.key,
                chords = song.chords,
                chorusChords = song.chorusChords,
            ),
        )
    }
}
