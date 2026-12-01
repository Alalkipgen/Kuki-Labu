package com.kukilabu.data.pack

import androidx.room.withTransaction
import com.kukilabu.data.db.BookEntity
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.HymnEntity
import com.kukilabu.domain.Normalize
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Imports a hymn pack into the content database. The replace happens in
 * one transaction: a failed import leaves the previous data untouched
 * (docs/PLAN.md §6.3; staging-file swap is the import-spike hardening).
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
                val bodyText = buildString {
                    append(song.title).append('\n')
                    append(song.firstLine).append('\n')
                    song.verses.forEach { stanza -> stanza.forEach { append(it).append('\n') } }
                    song.chorus?.forEach { append(it).append('\n') }
                    song.work.writer?.let { append(it) }
                }
                hymns += HymnEntity(
                    id = song.id,
                    bookId = book.id,
                    number = entry.number,
                    title = song.title,
                    firstLine = song.firstLine,
                    writer = song.work.writer,
                    normalizedBody = Normalize.text(bodyText, pack.normalization),
                    bodyJson = json.encodeToString(song),
                )
            }
            books += BookEntity(book.id, book.title, book.edition, book.rightsStatus, count)
        }
        db.withTransaction {
            val dao = db.hymns()
            dao.clearHymns()
            dao.clearBooks()
            dao.insertBooks(books)
            dao.insertHymns(hymns)
        }
    }
}
