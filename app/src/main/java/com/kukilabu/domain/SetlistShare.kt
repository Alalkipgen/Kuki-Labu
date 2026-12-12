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

    /** Shared text longer than this is rejected before parsing (see docs/DECISIONS.md). */
    const val MAX_TEXT_CHARS = 64 * 1024

    /** A shared setlist with more distinct entries than this is rejected. */
    const val MAX_ENTRIES = 500

    /** Setlist names are trimmed and cut to this many characters. */
    const val MAX_NAME_CHARS = 100

    /** The outcome of reading shared text. */
    sealed interface Decoded {
        data class Ok(val name: String, val keys: List<EntryKey>) : Decoded
        /** Not a shared setlist at all (malformed, wrong shape, blank name). */
        data object NotASetlist : Decoded
        /** Larger than [MAX_TEXT_CHARS] or with more than [MAX_ENTRIES] entries. */
        data object TooLarge : Decoded
    }

    /** A user- or file-supplied setlist name, trimmed and bounded. */
    fun boundedName(raw: String): String = raw.trim().take(MAX_NAME_CHARS).trim()

    /**
     * Parse shared JSON. The size is checked before parsing, so pasting a
     * huge text fails fast. Entries with a blank book or a non-positive
     * number are dropped and duplicates collapse — the caller still checks
     * every key against the corpus and reports the ones it does not know.
     */
    fun parse(text: String): Decoded {
        if (text.length > MAX_TEXT_CHARS) return Decoded.TooLarge
        val parsed = try {
            json.decodeFromString(SharedSetlist.serializer(), text.trim())
        } catch (e: Exception) {
            return Decoded.NotASetlist
        }
        val name = boundedName(parsed.name)
        if (name.isEmpty()) return Decoded.NotASetlist
        val keys = parsed.entries
            .filter { it.book.isNotBlank() && it.number > 0 }
            .map { EntryKey(it.book.trim(), it.number) }
            .distinct()
        if (keys.size > MAX_ENTRIES) return Decoded.TooLarge
        return Decoded.Ok(name, keys)
    }

    /** (name, entry keys), or null when the text is not an acceptable shared setlist. */
    fun decode(text: String): Pair<String, List<EntryKey>>? =
        (parse(text) as? Decoded.Ok)?.let { it.name to it.keys }
}
