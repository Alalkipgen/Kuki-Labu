package com.kukilabu.domain

/**
 * Search normalization for Thadou spelling variation (docs/PLAN.md §4.6).
 * Applied identically to indexed text and to queries. The variant map is
 * data (data/normalization.json), never hardcoded spellings.
 */
object Normalize {

    // Compiled once: text() runs over every song at import and over
    // candidate rows on every search, and constructing the Regex per
    // call was pure overhead. Output is unchanged.
    private val WHITESPACE = Regex("\\s+")

    // The length-sorted variant entries of the map most recently
    // seen, so the sort also happens once instead of per call. In
    // practice there is one map per launch (the pack's). The key is
    // the map's identity on purpose: an equal-but-new map instance
    // costs one re-sort, never a stale result.
    @Volatile private var sortedFor: Map<String, String>? = null
    @Volatile private var sortedEntries: List<Map.Entry<String, String>> = emptyList()

    private fun sortedVariants(variants: Map<String, String>): List<Map.Entry<String, String>> {
        if (variants === sortedFor) return sortedEntries
        val sorted = variants.entries.sortedByDescending { it.key.length }
        sortedFor = variants
        sortedEntries = sorted
        return sorted
    }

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
        for ((from, to) in sortedVariants(variants)) {
            s = s.replace(from, to)
        }
        s = s.map { ch -> if (ch.isLetterOrDigit() || ch == '\'' || ch.isWhitespace()) ch else ' ' }
            .joinToString("")
        return s.replace(WHITESPACE, " ").trim()
    }

    fun tokens(raw: String, variants: Map<String, String>): List<String> =
        text(raw, variants).split(' ').filter { it.isNotEmpty() }
}
