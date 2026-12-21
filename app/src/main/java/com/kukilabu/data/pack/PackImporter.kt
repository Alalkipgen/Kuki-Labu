package com.kukilabu.data.pack

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.kukilabu.data.db.BookEntity
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.HymnEntity
import com.kukilabu.data.db.HymnFtsSchema
import com.kukilabu.domain.Normalize
import com.kukilabu.domain.RepeatMarks
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Imports a hymn pack into the content database. The replace happens in
 * one transaction: a failed import leaves the previous data untouched.
 *
 * The transaction uses the driver-era API: the legacy
 * androidx.room.withTransaction calls beginTransaction(), which throws
 * on a database built with a SQLiteDriver (Room 2.8.5 — caught by the
 * on-device FTS test before any device pass). See docs/ARCHITECTURE.md §8.
 */
class PackImporter(private val db: HymnDb, private val json: Json) {

    suspend fun import(pack: HymnPack) {
        val songsById = pack.songs.associateBy { it.id }
        val hymns = mutableListOf<HymnEntity>()
        val books = mutableListOf<BookEntity>()
        for (book in pack.books) {
            var count = 0
            for (entry in book.entries) {
                val song = songsById[entry.songId] ?: continue
                if (song.status != "active") continue
                count++
                hymns += HymnEntity(
                    id = song.id,
                    bookId = book.id,
                    number = entry.number,
                    title = song.title,
                    firstLine = song.firstLine,
                    writer = searchPeopleText(song).ifBlank { null },
                    normalizedBody = normalizedSearchBody(song, pack.normalization),
                    bodyJson = json.encodeToString(song),
                )
            }
            books += BookEntity(book.id, book.title, book.edition, book.rightsStatus, count)
        }
        // The FTS table and its sync triggers must exist before the first
        // hymn lands — triggers only fire on future writes, so a table
        // created after the import would index nothing. The Support
        // callback cannot be relied on here: Room 2.8.5 does not invoke
        // it on a driver-built database (see HymnFtsSchema).
        HymnFtsSchema.ensure(db)
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val dao = db.hymns()
                dao.clearHymns()
                dao.clearBooks()
                dao.insertBooks(books)
                dao.insertHymns(hymns)
            }
        }
    }

    companion object {
        /**
         * The text indexed for search, before normalization: title, first
         * line, every lyric line without its repeat marks (D-199), then
         * writer/composer names and aliases.
         * Shared with the golden-search harness so its fixture corpus is
         * built exactly as the importer builds it (docs/ARCHITECTURE.md §8).
         */
        fun searchBodyText(song: PackSong): String = buildString {
            append(song.title).append('\n')
            append(song.firstLine).append('\n')
            song.verses.forEach { stanza -> stanza.forEach { append(RepeatMarks.strip(it)).append('\n') } }
            song.chorus?.forEach { append(RepeatMarks.strip(it)).append('\n') }
            append(searchPeopleText(song))
        }

        /**
         * The indexed column: [searchBodyText] normalized as one string, so
         * line breaks become spaces and a phrase still matches across them
         * (users remember "hihen Pakai", not where the line breaks). The
         * people text stays last; SearchRank.lyricText strips it, so a
         * writer-only hit ranks in the writer tier (see docs/DECISIONS.md). Shared with the
         * golden-search harness. Changing it changes the derived index:
         * bump HymnRepository.INDEX_FORMAT.
         */
        fun normalizedSearchBody(song: PackSong, normalization: Map<String, String>): String =
            Normalize.text(searchBodyText(song), normalization)

        /** Writer/composer metadata used for the SearchRank metadata tier. */
        fun searchPeopleText(song: PackSong): String =
            listOfNotNull(song.work.writer, song.work.composer)
                .flatMap { person -> listOf(person.name) + person.alsoKnownAs }
                .joinToString(" ")
    }
}
