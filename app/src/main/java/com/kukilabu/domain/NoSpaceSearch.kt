package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnSummary

/**
 * "Ignoring spaces" search (D-42). Thadou words are often written apart
 * or together ("kalen na", "ka lenna", "kalenna"), so a phrase typed one
 * way misses hymns printed another way. After the normal search, the
 * query and every line are compared with all spaces (and punctuation)
 * removed; hymns found only that way are listed in their own group,
 * below the normal results, so nothing about normal ranking changes.
 *
 * Matching is per line (title, first line, verse and chorus lines, as
 * in [Snippet]) so two unrelated line ends never join into a false hit.
 * [Normalize] is unchanged: the compact form is simply its output
 * without spaces. Pure Kotlin, tested on the JVM.
 */
object NoSpaceSearch {

    /** Shorter compact queries match too much to be useful. */
    const val MIN_LENGTH = 4

    /** One hymn's lines in compact form; index 0 is the title. */
    class Entry(val summary: HymnSummary, val compactLines: List<String>) {
        val key: EntryKey get() = EntryKey(summary.bookId, summary.number)
    }

    /** [normalized] text without its spaces. */
    fun compact(normalized: String): String = normalized.replace(" ", "")

    /**
     * The compact query, or null when the space-free pass should not run:
     * fewer than [MIN_LENGTH] letters, or a bare number (number jump
     * handles those).
     */
    fun compactQuery(normalizedQuery: String): String? =
        compact(normalizedQuery).takeIf { c -> c.length >= MIN_LENGTH && !c.all { it.isDigit() } }

    /** The searchable lines of a hymn, in the order snippets try them. */
    fun entryOf(summary: HymnSummary, lines: List<String>, variants: Map<String, String>): Entry =
        Entry(summary, lines.map { compact(Normalize.text(it, variants)) }.filter { it.isNotEmpty() })

    /**
     * Entries with a line containing [compactQuery], in [entries] order,
     * within [bookId] when given, skipping keys the normal search
     * already found.
     */
    fun matches(
        entries: List<Entry>,
        compactQuery: String,
        bookId: String? = null,
        exclude: Set<EntryKey> = emptySet(),
    ): List<Entry> = entries.filter { e ->
        (bookId == null || e.summary.bookId == bookId) &&
            e.key !in exclude &&
            e.compactLines.any { it.contains(compactQuery) }
    }

    /**
     * The first line (title first) that matches ignoring spaces, with the
     * stretch to highlight in the original line, spaces and punctuation
     * inside it included ("Ka- lenna" for "kalenna"). Null when no single
     * line matches. Spans are empty when only a spelling variant matched.
     */
    fun snippet(lines: List<String>, rawQuery: String, variants: Map<String, String>): Snippet.Result? {
        val q = compactQuery(Normalize.text(rawQuery, variants)) ?: return null
        val needle = buildString { Snippet.foldForHighlight(rawQuery).forEach { if (keeps(it)) append(it) } }
        for (line in lines) {
            if (!compact(Normalize.text(line, variants)).contains(q)) continue
            return Snippet.Result(line, spans(line, needle))
        }
        return null
    }

    /** Occurrences of [needle] in [line] with spaces and punctuation skipped, as ranges of [line]. */
    internal fun spans(line: String, needle: String): List<IntRange> {
        if (needle.isEmpty()) return emptyList()
        val folded = Snippet.foldForHighlight(line)
        val kept = StringBuilder(folded.length)
        val origin = IntArray(folded.length)
        folded.forEachIndexed { i, ch ->
            if (keeps(ch)) {
                origin[kept.length] = i
                kept.append(ch)
            }
        }
        val hay = kept.toString()
        val spans = mutableListOf<IntRange>()
        var from = 0
        while (true) {
            val i = hay.indexOf(needle, from)
            if (i < 0) break
            spans += origin[i]..origin[i + needle.length - 1]
            from = i + needle.length
        }
        return spans
    }

    /** The characters [Normalize.text] keeps as text (everything else becomes a space). */
    private fun keeps(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '\''
}
