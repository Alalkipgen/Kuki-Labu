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
 * Ranking tiers (docs/PLAN.md §6.4): exact number (handled by number-jump,
 * tier -1 at the call site) > title > first line > any lyric line > writer.
 * Pure Kotlin so the golden-search harness can test it on the JVM.
 */
object SearchRank {
    const val TIER_TITLE = 1
    const val TIER_FIRST_LINE = 2
    const val TIER_LINE = 3
    const val TIER_WRITER = 4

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
     * The first body line containing a query token — the snippet source
     * for a hit. Shared by the repository and the golden-search harness
     * so both compute it identically.
     */
    fun matchedLine(normalizedBody: String, normalizedQuery: String): String? {
        val queryTokens = normalizedQuery.split(' ')
        return normalizedBody.lineSequence()
            .firstOrNull { line -> queryTokens.any { t -> t.length >= 3 && line.contains(t) } }
    }

    /**
     * The words the phrase-loosening fallback requires (docs/PLAN.md
     * §3): when an exact-phrase search finds nothing, a hymn still
     * counts if every one of these words appears somewhere in its
     * text. Only words of ≥ 3 chars qualify — the trigram minimum,
     * the same rule the web search's fallback uses.
     */
    fun looseningTokens(normalizedQuery: String): List<String> =
        normalizedQuery.split(' ').filter { it.length >= 3 }.distinct()

    fun rank(candidates: List<Candidate>, normalizedQuery: String): List<SearchHit> =
        candidates
            .map { c -> SearchHit(c.summary, tierOf(c, normalizedQuery), c.matchedLine) to c.ftsScore }
            .sortedWith(compareBy({ it.first.tier }, { it.second }))
            .map { it.first }
}
