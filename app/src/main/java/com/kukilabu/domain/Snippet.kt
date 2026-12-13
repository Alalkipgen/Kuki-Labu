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
     * line, then lyric lines). The first line whose normalized form
     * contains the whole normalized query wins; only when no line has
     * the whole phrase does the first line with any query token of
     * ≥ 3 chars (the trigram minimum) win, so "ka lenna" shows the line
     * with "ka lenna", not an earlier line that only has "lenna" (D-42).
     */
    fun find(lines: List<String>, rawQuery: String, variants: Map<String, String>): Result? {
        val q = Normalize.text(rawQuery, variants)
        if (q.length < 3) return null
        val tokens = q.split(' ').filter { it.length >= 3 }.distinct()
        if (tokens.isEmpty()) return null
        val normalized = lines.map { Normalize.text(it, variants) }
        lines.indices.firstOrNull { normalized[it].contains(q) }?.let { i ->
            val line = lines[i]
            return Result(line, occurrences(line, q).ifEmpty { tokenSpans(line, tokens) })
        }
        for (i in lines.indices) {
            val hitTokens = tokens.filter { normalized[i].contains(it) }
            if (hitTokens.isNotEmpty()) return Result(lines[i], tokenSpans(lines[i], hitTokens))
        }
        return null
    }

    /**
     * [line] cut to start shortly before its first highlight ("…ka lenna
     * gamthip"), at a word start, so a one-line snippet still shows the
     * match when it sits late in a long line; [spans] are shifted to the
     * cut text. Lines whose first match is near the start are unchanged.
     */
    fun window(line: String, spans: List<IntRange>, lead: Int = 18): Result {
        val first = spans.minOfOrNull { it.first } ?: return Result(line, spans)
        if (first <= lead + 6) return Result(line, spans)
        val space = line.lastIndexOf(' ', first - lead)
        val cut = if (space > 0) space + 1 else first - lead
        val shift = cut - 1 // one char for the ellipsis
        return Result("…" + line.substring(cut), spans.map { (it.first - shift)..(it.last - shift) })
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
