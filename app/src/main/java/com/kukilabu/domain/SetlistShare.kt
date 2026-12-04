package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A setlist as shared JSON (docs/PLAN.md §5.2): the list's name and
 * its entries by key — book plus number, the same identity the app
 * uses everywhere — so a worship leader can send the file over any
 * messenger and whoever leads next week imports it. Pure text in,
 * text out; validating the entries against the corpus is the
 * repository's job.
 */
object SetlistShare {

    @Serializable
    data class SharedEntry(val book: String, val number: Int)

    @Serializable
    data class SharedSetlist(val name: String, val entries: List<SharedEntry>)

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun encode(name: String, keys: List<EntryKey>): String =
        json.encodeToString(
            SharedSetlist.serializer(),
            SharedSetlist(name, keys.map { SharedEntry(it.bookId, it.number) }),
        )

    /**
     * Parse shared JSON into (name, entry keys); null when the text
     * is not a shared setlist. Entries with a blank book or a
     * non-positive number are dropped, duplicates collapse — the
     * caller still checks every key against the corpus and reports
     * the ones it does not know.
     */
    fun decode(text: String): Pair<String, List<EntryKey>>? = try {
        val parsed = json.decodeFromString(SharedSetlist.serializer(), text.trim())
        if (parsed.name.isBlank()) {
            null
        } else {
            parsed.name.trim() to parsed.entries
                .filter { it.book.isNotBlank() && it.number > 0 }
                .map { EntryKey(it.book.trim(), it.number) }
                .distinct()
        }
    } catch (e: Exception) {
        null
    }
}
