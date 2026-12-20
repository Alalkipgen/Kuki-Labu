package com.kukilabu.domain

import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.SearchHit

/** A candidate produced by the storage layer (FTS), before ranking. */
data class Candidate(
    val summary: HymnSummary,
    val normalizedTitle: String,
    val normalizedFirstLine: String,
    val normalizedWriter: String,
    val matchedLine: String?,
    val ftsScore: Double,
)

/**
 * Ranking tiers (docs/ARCHITECTURE.md §5): exact number (handled by number-jump,
 * tier 0 at the call site) > title > first line > any lyric line > writer
 * > ignoring spaces.
 * Pure Kotlin so the golden-search harness can test it on the JVM.
 */
object SearchRank {
    const val TIER_TITLE = 1
    const val TIER_FIRST_LINE = 2
    const val TIER_LINE = 3
    const val TIER_WRITER = 4

    /** Found only when spaces are ignored (D-42, [NoSpaceSearch]); listed after every other tier. */
    const val TIER_NO_SPACE = 5

    fun tierOf(candidate: Candidate, normalizedQuery: String): Int {
        val q = normalizedQuery.trim()
        if (q.isEmpty()) return TIER_LINE
        return when {
            candidate.normalizedTitle.contains(q) -> TIER_TITLE
            candidate.normalizedFirstLine.contains(q) -> TIER_FIRST_LINE
            candidate.normalizedWriter.contains(q) && candidate.matchedLine == null -> TIER_WRITER
            else -> TIER_LINE
        }
    }

    /**
     * The lyric part of a normalized body (PackImporter.normalizedSearchBody):
     * title, first line, verses and chorus, without the trailing people
     * text. [normalizedWriter] is that people text, normalized on its own;
     * it is empty when the hymn names no writer or composer.
     */
    fun lyricText(normalizedBody: String, normalizedWriter: String): String =
        if (normalizedWriter.isNotEmpty() && normalizedBody.endsWith(normalizedWriter)) {
            normalizedBody.dropLast(normalizedWriter.length).trimEnd()
        } else {
            normalizedBody
        }

    /**
     * The lyric text when a query token occurs in it, else null. Null for a
     * writer-only hit, so it reaches [TIER_WRITER] (previously the people
     * text counted as lyrics and that tier was unreachable). Only nullness
     * feeds ranking; the snippet shown is a real line found by Snippet.
     * Shared by the repository and the golden-search harness.
     */
    fun matchedLyrics(normalizedBody: String, normalizedQuery: String, normalizedWriter: String = ""): String? {
        val queryTokens = normalizedQuery.split(' ').filter { it.length >= 3 }
        if (queryTokens.isEmpty()) return null
        val lyrics = lyricText(normalizedBody, normalizedWriter)
        return lyrics.takeIf { text -> queryTokens.any { t -> text.contains(t) } }
    }

    /**
     * The words the phrase-loosening fallback requires
     * (docs/ARCHITECTURE.md §5): when an exact-phrase search finds nothing, a hymn still
     * counts if every one of these words appears somewhere in its
     * text. Only words of ≥ 3 chars qualify — the trigram minimum.
     */
    fun looseningTokens(normalizedQuery: String): List<String> =
        normalizedQuery.split(' ').filter { it.length >= 3 }.distinct()

    fun rank(candidates: List<Candidate>, normalizedQuery: String): List<SearchHit> =
        candidates
            .map { c -> SearchHit(c.summary, tierOf(c, normalizedQuery), c.matchedLine) to c.ftsScore }
            .sortedWith(compareBy({ it.first.tier }, { it.second }))
            .map { it.first }
}
