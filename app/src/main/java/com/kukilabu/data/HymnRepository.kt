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
import com.kukilabu.domain.Normalize
import com.kukilabu.domain.Candidate
import com.kukilabu.domain.SearchRank
import com.kukilabu.domain.model.BookInfo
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

    suspend fun hymnById(id: String): HymnEntry? = hymnDb.hymns().hymnById(id)?.toEntry()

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
        val queryTokens = q.split(' ')
        val candidates = rows.map { row ->
            val matchedLine = row.normalizedBody.lineSequence()
                .firstOrNull { line -> queryTokens.any { t -> t.length >= 3 && line.contains(t) } }
            Candidate(
                summary = row.toSummary(),
                normalizedTitle = Normalize.text(row.title, normalization),
                normalizedFirstLine = Normalize.text(row.firstLine, normalization),
                normalizedWriter = Normalize.text(row.writer ?: "", normalization),
                matchedLine = matchedLine,
                ftsScore = 0.0,
            )
        }
        return SearchRank.rank(candidates, q)
    }

    // ---- user data ----
    fun favouriteIds(): Flow<List<String>> = userDb.user().favouriteIds()
    fun historyIds(): Flow<List<String>> = userDb.user().historyIds()
    fun isFavourite(id: String): Flow<Boolean> = userDb.user().isFavourite(id)

    suspend fun setFavourite(id: String, on: Boolean) {
        if (on) userDb.user().addFavourite(FavouriteEntity(id, System.currentTimeMillis()))
        else userDb.user().removeFavourite(id)
    }

    suspend fun recordView(id: String) {
        userDb.user().recordView(HistoryEntity(id, System.currentTimeMillis()))
        userDb.user().pruneHistory()
    }

    suspend fun clearHistory() = userDb.user().clearHistory()

    suspend fun summariesByIds(ids: List<String>): List<HymnSummary> =
        ids.mapNotNull { hymnDb.hymns().hymnById(it)?.toSummary() }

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
                writer = song.work.writer,
                composer = song.work.composer,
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
