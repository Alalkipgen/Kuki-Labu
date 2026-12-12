package com.kukilabu.domain

/**
 * Real-line search snippets (docs/DESIGN.md §3): the first original
 * line that matched a query, plus the character ranges in it to
 * highlight. Matching is decided on normalized text — the same
 * normalization the index uses — while the ranges are located in the
 * original line, so the UI highlights without re-implementing the
 * matching.
 */
object Snippet {

    data class Result(val line: String, val spans: List<IntRange>)

    /**
     * Lines are tried in the order given (callers pass title, first
     * line, then lyric lines). A line matches when its normalized form
     * contains the whole normalized query, or any query token of
     * ≥ 3 chars (the trigram minimum).
     */
    fun find(lines: List<String>, rawQuery: String, variants: Map<String, String>): Result? {
        val q = Normalize.text(rawQuery, variants)
        if (q.length < 3) return null
        val tokens = q.split(' ').filter { it.length >= 3 }.distinct()
        if (tokens.isEmpty()) return null
        for (line in lines) {
            val normalizedLine = Normalize.text(line, variants)
            if (normalizedLine.contains(q)) {
                val spans = occurrences(line, q).ifEmpty { tokenSpans(line, tokens) }
                return Result(line, spans)
            }
            val hitTokens = tokens.filter { normalizedLine.contains(it) }
            if (hitTokens.isNotEmpty()) return Result(line, tokenSpans(line, hitTokens))
        }
        return null
    }

    private fun tokenSpans(line: String, tokens: List<String>): List<IntRange> =
        tokens.flatMap { occurrences(line, it) }.distinct().sortedBy { it.first }

    /**
     * All occurrences of needle in the raw line, ignoring case and the
     * apostrophe style. The haystack is folded one char for one char —
     * lowercase plus ’ ‘ ʼ → ' as in [Normalize.text] — so the indices
     * found are indices into the raw line: corpus lines use ’ while the
     * normalized query has ', and an apostrophe word was matched but
     * never highlighted (review F4).
     */
    private fun occurrences(line: String, needle: String): List<IntRange> {
        if (needle.isEmpty()) return emptyList()
        val hay = foldForHighlight(line)
        val spans = mutableListOf<IntRange>()
        var from = 0
        while (true) {
            val i = hay.indexOf(needle, from)
            if (i < 0) break
            spans += i until i + needle.length
            from = i + needle.length
        }
        return spans
    }

    /** Length-preserving fold: same length as [line], so offsets carry over. */
    internal fun foldForHighlight(line: String): String = buildString(line.length) {
        for (ch in line) {
            append(
                when (ch) {
                    '’', '‘', 'ʼ' -> '\''
                    else -> ch.lowercaseChar()
                },
            )
        }
    }
}
