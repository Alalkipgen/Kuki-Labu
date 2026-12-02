package com.kukilabu.domain

/**
 * Search normalization for Thadou spelling variation (docs/PLAN.md §4.6).
 * Applied identically to indexed text and to queries. The variant map is
 * data (data/normalization.json), never hardcoded spellings.
 */
object Normalize {

    fun text(raw: String, variants: Map<String, String>): String {
        // Fold typographic apostrophes to the ASCII one before the
        // character filter: hymn titles in the corpus use ’ (U+2019)
        // while users type ' — without folding, the filter turns ’
        // into a space and an apostrophe query never matches.
        var s = raw.lowercase()
            .replace('’', '\'')
            .replace('‘', '\'')
            .replace('ʼ', '\'')
        // Longest keys first so multi-letter variants win over shorter ones.
        for ((from, to) in variants.entries.sortedByDescending { it.key.length }) {
            s = s.replace(from, to)
        }
        s = s.map { ch -> if (ch.isLetterOrDigit() || ch == '\'' || ch.isWhitespace()) ch else ' ' }
            .joinToString("")
        return s.replace(Regex("\\s+"), " ").trim()
    }

    fun tokens(raw: String, variants: Map<String, String>): List<String> =
        text(raw, variants).split(' ').filter { it.isNotEmpty() }
}
