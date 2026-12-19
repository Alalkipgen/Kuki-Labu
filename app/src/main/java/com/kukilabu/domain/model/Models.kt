package com.kukilabu.domain.model

/** A singable text of a hymn (one language version). See docs/PLAN.md §4.3. */
data class HymnText(
    val id: String,
    val workTitle: String,
    val tune: String?,
    val meter: String?,
    val scripture: String?,
    val topics: List<String>,
    val writer: String?,
    val composer: String?,
    val language: String,
    val title: String,
    val firstLine: String,
    val verses: List<List<String>>,
    val chorus: List<String>?,
    val chorusAfterEachVerse: Boolean,
    val solfa: String?,
    val source: String,
    val proofread: Int,
    val status: String,
    /** The song key for musicians ("G"), when the data has one (D-64). */
    val key: String? = null,
    /** ChordPro lines parallel to [verses]; see domain/ChordPro. */
    val chords: List<List<String>>? = null,
    /** ChordPro lines parallel to [chorus]. */
    val chorusChords: List<String>? = null,
) {
    /** Every lyric line, verses and chorus flattened, in singing order. */
    fun allLines(): List<String> = verses.flatten() + (chorus ?: emptyList())
}

/** A hymn as it appears in one book: the printed number plus its text. */
data class HymnEntry(
    val bookId: String,
    val number: Int,
    val text: HymnText,
)

/**
 * Identity of one entry: a text placed in a book at a number. Navigation
 * and user data key on this, never on the bare text ID — the same text can
 * appear in several books, and rarely twice in one book.
 */
data class EntryKey(
    val bookId: String,
    val number: Int,
)

data class BookInfo(
    val id: String,
    val title: String,
    val edition: String?,
    val rightsStatus: String,
    val hymnCount: Int,
)

/** One History entry: the hymn and when it was last opened (epoch millis). */
data class HistoryItem(
    val key: EntryKey,
    val viewedAt: Long,
)

/** A named group inside Favourites; every hymn in it is a favourite. */
data class FavouriteCollection(
    val id: Long,
    val name: String,
    val entryCount: Int = 0,
)

/** What un-favouriting a hymn removed, for Undo: when it was added and the collections it left. */
data class RemovedFavourite(
    val key: EntryKey,
    val addedAt: Long,
    val collectionIds: List<Long>,
)

/** A deleted collection, for Undo. */
data class DeletedCollection(
    val name: String,
    val createdAt: Long,
    val syncId: String,
    val entries: List<EntryKey>,
)

/** A named, ordered list of entries for a service (docs/PLAN.md §5.2). */
data class Setlist(
    val id: Long,
    val name: String,
    val entryCount: Int = 0,
)

/** The outcome of importing a shared setlist (domain/SetlistShare). */
data class SetlistImport(
    val setlistId: Long,
    val name: String,
    val added: Int,
    /** Keys the corpus does not know — reported to the user, never silently dropped. */
    val unknown: List<EntryKey>,
)

/** What importing shared setlist text produced (see docs/DECISIONS.md). */
sealed interface SetlistImportResult {
    data class Imported(val import: SetlistImport) : SetlistImportResult
    /** The text is not a shared setlist. */
    data object NotASetlist : SetlistImportResult
    /** Over the size bounds in domain/SetlistShare; rejected before any write. */
    data object TooLarge : SetlistImportResult
}

data class HymnSummary(
    val id: String,
    val bookId: String,
    val number: Int,
    val title: String,
    val firstLine: String,
)

/**
 * One user-data row (a favourite or a history entry) resolved against
 * the corpus. [summary] is null when the hymn is no longer in the
 * book data — a withdrawn hymn is left out at import — so the row can
 * be shown greyed with a remove action instead of silently vanishing.
 */
data class EntryRow(
    val key: EntryKey,
    val summary: HymnSummary?,
)

/** One ranked search result; tier 0 is best. See domain/SearchRank.kt. */
data class SearchHit(
    val summary: HymnSummary,
    val tier: Int,
    /**
     * The real (original-case) line to show as the snippet, when the
     * repository could compute one; [matchedSpans] are the character
     * ranges in it to highlight. Null means: show the first line.
     */
    val matchedLine: String?,
    val matchedSpans: List<IntRange> = emptyList(),
)
