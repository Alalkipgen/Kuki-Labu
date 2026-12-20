package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

/**
 * Everything the reader made, as one JSON file they keep themselves:
 * favourites and their collections, history, setlists, their own chords
 * and their settings.
 * Pure text in, text out — reading and writing the database and the
 * settings is the data layer's job. A restore adds to what the phone
 * has; it never removes a favourite, a setlist, a chord sheet, a saved
 * theme or a hymn's own auto-scroll time. Only the looks and reading
 * settings, which hold one value each, follow the backup.
 */
object Backup {
    const val APP = "kuki-labu"
    const val FORMAT = 2

    /** 2 only when the backup holds collections, so an app that predates them can still restore it. */
    fun formatFor(collections: List<Collection>): Int = if (collections.isEmpty()) 1 else FORMAT

    /** A backup longer than this is refused before parsing. */
    const val MAX_TEXT_CHARS = 8 * 1024 * 1024

    /** A backup with more rows than this (all lists together) is refused. */
    const val MAX_ROWS = 20_000

    /** One chord sheet may hold at most this many characters, as a shared .cho file. */
    const val MAX_CHORD_CHARS = 64 * 1024

    @Serializable
    data class Favourite(val book: String, val number: Int, val addedAt: Long = 0)

    @Serializable
    data class Viewed(val book: String, val number: Int, val viewedAt: Long = 0)

    @Serializable
    data class Entry(val book: String, val number: Int)

    @Serializable
    data class Setlist(val name: String, val createdAt: Long = 0, val entries: List<Entry> = emptyList())

    @Serializable
    data class Chords(val book: String, val number: Int, val chordPro: String, val updatedAt: Long = 0)

    /** A group inside Favourites; its hymns have no order. Format 2. */
    @Serializable
    data class Collection(val name: String, val createdAt: Long = 0, val entries: List<Entry> = emptyList())

    /** The file. `app` and `format` have no defaults, so other JSON is not taken for a backup. */
    @Serializable
    data class Contents(
        val app: String,
        val format: Int,
        val createdAt: Long = 0,
        val favourites: List<Favourite> = emptyList(),
        val history: List<Viewed> = emptyList(),
        val setlists: List<Setlist> = emptyList(),
        val chords: List<Chords> = emptyList(),
        val settings: Map<String, JsonPrimitive> = emptyMap(),
        val collections: List<Collection> = emptyList(),
    )

    /** What a restore added, for the message that follows it; also what a file holds, before restoring it. */
    data class Restored(
        val favourites: Int = 0,
        val history: Int = 0,
        val setlists: Int = 0,
        val chords: Int = 0,
        val settings: Int = 0,
        val collections: Int = 0,
    ) {
        /** Nothing but settings: no favourite, collection, hymn viewed, setlist or chord sheet. */
        val noRows: Boolean get() = favourites == 0 && collections == 0 && history == 0 && setlists == 0 && chords == 0
    }

    /** What [contents] holds, for "Restore this backup?". */
    fun countsOf(contents: Contents) = Restored(
        favourites = contents.favourites.size,
        history = contents.history.size,
        setlists = contents.setlists.size,
        chords = contents.chords.size,
        settings = contents.settings.size,
        collections = contents.collections.size,
    )

    /** What reading a file gave. */
    sealed interface Decoded {
        data class Ok(val contents: Contents) : Decoded
        /** Not a Kuki Labu backup at all. */
        data object NotABackup : Decoded
        /** Written by a newer app in a format this one does not know. */
        data object TooNew : Decoded
        data object TooLarge : Decoded
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(contents: Contents): String = json.encodeToString(Contents.serializer(), contents)

    /** The file's contents with unusable rows dropped, or why it cannot be restored. */
    fun parse(text: String): Decoded {
        if (text.length > MAX_TEXT_CHARS) return Decoded.TooLarge
        val raw = try {
            json.decodeFromString(Contents.serializer(), text.trim().removePrefix("\uFEFF"))
        } catch (e: Exception) {
            return Decoded.NotABackup
        }
        if (raw.app != APP || raw.format < 1) return Decoded.NotABackup
        if (raw.format > FORMAT) return Decoded.TooNew
        val rows = raw.favourites.size + raw.history.size + raw.chords.size +
            raw.setlists.size + raw.setlists.sumOf { it.entries.size } + raw.settings.size +
            raw.collections.size + raw.collections.sumOf { it.entries.size }
        if (rows > MAX_ROWS) return Decoded.TooLarge
        return Decoded.Ok(cleaned(raw))
    }

    private fun usable(book: String, number: Int) = book.isNotBlank() && number > 0

    private fun cleaned(raw: Contents) = raw.copy(
        favourites = raw.favourites.filter { usable(it.book, it.number) }.distinctBy { it.book to it.number },
        history = raw.history.filter { usable(it.book, it.number) }.distinctBy { it.book to it.number },
        setlists = raw.setlists.mapNotNull { s ->
            val name = SetlistShare.boundedName(s.name)
            val entries = s.entries.filter { usable(it.book, it.number) }.distinct().take(SetlistShare.MAX_ENTRIES)
            if (name.isEmpty()) null else s.copy(name = name, entries = entries)
        },
        chords = raw.chords
            .filter { usable(it.book, it.number) && it.chordPro.isNotBlank() && it.chordPro.length <= MAX_CHORD_CHARS }
            .distinctBy { it.book to it.number },
        collections = raw.collections.mapNotNull { c ->
            val name = SetlistShare.boundedName(c.name)
            if (name.isEmpty()) null else c.copy(name = name, entries = c.entries.filter { usable(it.book, it.number) }.distinct())
        },
    )

    /** Settings as stored (true/false, whole numbers, text) to JSON values; anything else is left out. */
    fun settingsOf(values: Map<String, Any>): Map<String, JsonPrimitive> =
        values.mapNotNull { (name, value) ->
            when (value) {
                is Boolean -> JsonPrimitive(value)
                is Int -> JsonPrimitive(value)
                is String -> JsonPrimitive(value)
                else -> null
            }?.let { name to it }
        }.toMap()

    /** JSON values back to what the settings store keeps; the store still checks each against its key. */
    fun settingValues(settings: Map<String, JsonPrimitive>): Map<String, Any> =
        settings.mapNotNull { (name, value) ->
            val stored: Any? = when {
                value.isString -> value.content
                value.booleanOrNull != null -> value.booleanOrNull
                else -> value.intOrNull
            }
            stored?.let { name to it }
        }.toMap()

    /**
     * The setlists to create: one the phone already has, with the same
     * name and the same hymns in the same order, is skipped, so a backup
     * restored twice adds nothing the second time.
     */
    fun setlistsToAdd(existing: List<Setlist>, incoming: List<Setlist>): List<Setlist> {
        val have = existing.map { it.name to it.entries }.toSet()
        return incoming.filter { (it.name to it.entries) !in have }.distinctBy { it.name to it.entries }
    }

    /** The chord sheets to write: where the phone has none for that hymn, or an older one. */
    fun chordsToSave(existingUpdatedAt: Map<EntryKey, Long>, incoming: List<Chords>): List<Chords> =
        incoming.filter { c ->
            val at = existingUpdatedAt[EntryKey(c.book, c.number)]
            at == null || c.updatedAt > at
        }

    /**
     * Per-hymn auto-scroll times after a restore: the phone's stay as they
     * are, and the backup adds the hymns the phone has none for, ahead of
     * the phone's so the phone's own count as the most recent.
     */
    fun mergedPerSong(phone: Map<String, Int>, backup: Map<String, Int>): Map<String, Int> {
        val out = LinkedHashMap<String, Int>()
        backup.forEach { (song, sec) -> if (song !in phone) out[song] = sec }
        out.putAll(phone)
        return out
    }

    /**
     * Saved themes after a restore: the phone's first, then the backup's
     * whose name (in any case) the phone does not use, up to [max].
     */
    fun mergedThemes(phone: List<SavedCustomTheme>, backup: List<SavedCustomTheme>, max: Int): List<SavedCustomTheme> =
        (phone + backup).distinctBy { it.name.trim().lowercase() }.take(max)

    /** Recent searches after a restore: the phone's first, then the backup's it lacks, up to [max]. */
    fun mergedSearches(phone: List<String>, backup: List<String>, max: Int): List<String> =
        (phone + backup).filter { it.isNotBlank() }.distinct().take(max)

    /** "Kuki Labu backup 2026-12-17.json", for [isoDate] such as "2026-12-17". */
    fun fileName(isoDate: String): String = "Kuki Labu backup $isoDate.json"
}
