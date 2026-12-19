package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The one file the reader's phones share in their own Google Drive app
 * folder (Drive sync; see docs/DECISIONS.md): favourites, their
 * collections, setlists, their own chords and per-hymn auto-scroll times. History and the looks and
 * reading settings stay on each phone. Pure text in, text out — Drive,
 * the database and the settings are the data layer's job.
 *
 * A setlist and a collection carry an ID every phone shares. The times a
 * value last changed (a setlist's or collection's `nameAt` and `entriesAt`, a chord sheet's
 * `updatedAt`, an auto-scroll time's `at`) only decide between two
 * phones that changed the same thing (domain/SyncMerge).
 */
object SyncFile {
    const val APP = "kuki-labu-sync"
    const val FORMAT = 2

    /**
     * The format a file is written in: 2 only when it holds collections,
     * so an app that predates them keeps syncing until the reader makes one.
     */
    fun formatFor(collections: List<Collection>): Int = if (collections.isEmpty()) 1 else FORMAT

    /** The file's name in the Drive app folder. */
    const val NAME = "kuki-labu-sync.json"

    /** A setlist or collection ID longer than this is not one the app made. */
    const val MAX_ID_CHARS = 64

    @Serializable
    data class Favourite(val book: String, val number: Int, val addedAt: Long = 0)

    @Serializable
    data class Setlist(
        val id: String,
        val name: String,
        val createdAt: Long = 0,
        val entries: List<Backup.Entry> = emptyList(),
        val nameAt: Long = 0,
        val entriesAt: Long = 0,
    )

    @Serializable
    data class Chords(val book: String, val number: Int, val chordPro: String, val updatedAt: Long = 0)

    /** A group inside Favourites: its hymns have no order (kept in book + number order). Format 2. */
    @Serializable
    data class Collection(
        val id: String,
        val name: String,
        val createdAt: Long = 0,
        val entries: List<Backup.Entry> = emptyList(),
        val nameAt: Long = 0,
        val entriesAt: Long = 0,
    )

    @Serializable
    data class AutoScroll(val book: String, val number: Int, val seconds: Int, val at: Long = 0)

    /**
     * The file. `app` and `format` have no defaults, so other JSON — a
     * backup file, a shared setlist — is never taken for it. [wipedAt] is
     * set, and every list empty, when the reader deleted the Drive copy:
     * their other phones stop syncing instead of writing it back.
     */
    @Serializable
    data class Contents(
        val app: String,
        val format: Int,
        val wipedAt: Long? = null,
        val favourites: List<Favourite> = emptyList(),
        val setlists: List<Setlist> = emptyList(),
        val chords: List<Chords> = emptyList(),
        val autoScroll: List<AutoScroll> = emptyList(),
        val collections: List<Collection> = emptyList(),
    ) {
        val isWiped: Boolean get() = wipedAt != null

        /** Whether there is anything to sync: a favourite, collection, setlist, chord or per-hymn time. */
        val hasRows: Boolean
            get() = favourites.isNotEmpty() || collections.isNotEmpty() || setlists.isNotEmpty() ||
                chords.isNotEmpty() || autoScroll.isNotEmpty()
    }

    fun of(
        favourites: List<Favourite> = emptyList(),
        setlists: List<Setlist> = emptyList(),
        chords: List<Chords> = emptyList(),
        autoScroll: List<AutoScroll> = emptyList(),
        collections: List<Collection> = emptyList(),
    ) = Contents(APP, formatFor(collections), null, favourites, setlists, chords, autoScroll, collections)

    /** What the Drive copy becomes when the reader deletes it. */
    fun wiped(at: Long) = Contents(APP, formatFor(emptyList()), wipedAt = at)

    /** What reading the file gave. */
    sealed interface Decoded {
        data class Ok(val contents: Contents) : Decoded
        data object NotASyncFile : Decoded
        /** Written by a newer app: this one neither reads nor overwrites it. */
        data object TooNew : Decoded
        data object TooLarge : Decoded
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(contents: Contents): String = json.encodeToString(Contents.serializer(), contents)

    /** The file's contents, [clean]ed, or why it cannot be used. Bounded like a backup file. */
    fun parse(text: String): Decoded {
        if (text.length > Backup.MAX_TEXT_CHARS) return Decoded.TooLarge
        val raw = try {
            json.decodeFromString(Contents.serializer(), text.trim().removePrefix("\uFEFF"))
        } catch (e: Exception) {
            return Decoded.NotASyncFile
        }
        if (raw.app != APP || raw.format < 1) return Decoded.NotASyncFile
        if (raw.format > FORMAT) return Decoded.TooNew
        val rows = raw.favourites.size + raw.chords.size + raw.autoScroll.size +
            raw.setlists.size + raw.setlists.sumOf { it.entries.size } +
            raw.collections.size + raw.collections.sumOf { it.entries.size }
        if (rows > Backup.MAX_ROWS) return Decoded.TooLarge
        return Decoded.Ok(clean(raw))
    }

    private fun usable(book: String, number: Int) = book.isNotBlank() && number > 0

    private val entryOrder = compareBy<Backup.Entry>({ it.book }, { it.number })

    /**
     * Unusable rows and repeats dropped, names bounded, times clamped and
     * every list in one order, so two copies holding the same are equal.
     * The phone's own rows go through this too: a row the file cannot
     * carry is then neither sent nor ever removed from the phone.
     */
    fun clean(raw: Contents): Contents = raw.copy(
        favourites = raw.favourites.filter { usable(it.book, it.number) }
            .distinctBy { it.book to it.number }.sortedWith(compareBy({ it.book }, { it.number })),
        setlists = raw.setlists.filter { it.id.isNotBlank() && it.id.length <= MAX_ID_CHARS }
            .distinctBy { it.id }
            .map { s -> s.copy(name = SetlistShare.boundedName(s.name), entries = s.entries.filter { usable(it.book, it.number) }.distinct()) }
            .sortedWith(compareBy({ it.createdAt }, { it.id })),
        collections = raw.collections.filter { it.id.isNotBlank() && it.id.length <= MAX_ID_CHARS }
            .distinctBy { it.id }
            .map { c ->
                c.copy(
                    name = SetlistShare.boundedName(c.name),
                    entries = c.entries.filter { usable(it.book, it.number) }.distinct().sortedWith(entryOrder),
                )
            }
            .sortedWith(compareBy({ it.createdAt }, { it.id })),
        chords = raw.chords
            .filter { usable(it.book, it.number) && it.chordPro.isNotBlank() && it.chordPro.length <= Backup.MAX_CHORD_CHARS }
            .distinctBy { it.book to it.number }.sortedWith(compareBy({ it.book }, { it.number })),
        autoScroll = raw.autoScroll.filter { usable(it.book, it.number) }
            .distinctBy { it.book to it.number }
            .map { it.copy(seconds = AutoScrollMath.clampDurationSec(it.seconds)) }
            .sortedWith(compareBy({ it.book }, { it.number })),
    )

    /** Per-hymn auto-scroll times as the settings keep them (`book:number` → seconds), as the file's rows. */
    fun autoScrollRows(perSong: Map<String, Int>): List<AutoScroll> = perSong.mapNotNull { (song, seconds) ->
        val book = song.substringBeforeLast(':', missingDelimiterValue = "")
        val number = song.substringAfterLast(':').toIntOrNull()
        if (number == null || !usable(book, number)) null else AutoScroll(book, number, seconds)
    }

    val Favourite.key get() = EntryKey(book, number)
    val Chords.key get() = EntryKey(book, number)
    val AutoScroll.key get() = EntryKey(book, number)
}