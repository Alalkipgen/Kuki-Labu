package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey

/**
 * Pure-Kotlin user collections / mood tags (e.g. "Youth Night", "Acoustic").
 * Serialized into a compact, human-readable line format so it stays free of
 * Android/Room dependencies and survives hymn corpus updates.
 */
data class SongCollection(
    val id: String,
    val name: String,
    val entries: List<EntryKey> = emptyList(),
)

object CollectionsCodec {
    const val MAX_COLLECTIONS = 50

    fun create(existing: List<SongCollection>, name: String, id: String): List<SongCollection> {
        val clean = sanitizeName(name)
        if (clean.isEmpty() || existing.size >= MAX_COLLECTIONS) return existing
        if (existing.any { it.name.equals(clean, ignoreCase = true) }) return existing
        return existing + SongCollection(id = id, name = clean)
    }

    fun delete(existing: List<SongCollection>, id: String): List<SongCollection> =
        existing.filterNot { it.id == id }

    fun toggleEntry(existing: List<SongCollection>, collectionId: String, key: EntryKey): List<SongCollection> =
        existing.map { col ->
            if (col.id != collectionId) {
                col
            } else if (key in col.entries) {
                col.copy(entries = col.entries.filterNot { it == key })
            } else {
                col.copy(entries = col.entries + key)
            }
        }

    fun sanitizeName(raw: String): String =
        raw.replace('\n', ' ').replace('\t', ' ').replace('|', ' ').trim().take(48)

    /** Line format: `id\tname\tbookId:num,bookId:num` */
    fun serialize(collections: List<SongCollection>): String =
        collections.take(MAX_COLLECTIONS).joinToString("\n") { col ->
            val keys = col.entries.joinToString(",") { "${it.bookId}:${it.number}" }
            "${col.id}\t${sanitizeName(col.name)}\t$keys"
        }

    fun parse(raw: String?): List<SongCollection> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 2) return@mapNotNull null
            val id = parts[0].trim()
            val name = sanitizeName(parts[1])
            if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
            val entries = if (parts.size >= 3 && parts[2].isNotBlank()) {
                parts[2].split(',').mapNotNull { token ->
                    val colon = token.lastIndexOf(':')
                    if (colon <= 0 || colon >= token.length - 1) return@mapNotNull null
                    val bookId = token.substring(0, colon).trim()
                    val num = token.substring(colon + 1).trim().toIntOrNull() ?: return@mapNotNull null
                    if (bookId.isEmpty()) null else EntryKey(bookId, num)
                }.distinct()
            } else {
                emptyList()
            }
            SongCollection(id = id, name = name, entries = entries)
        }.toList()
    }
}
