package com.kukilabu.domain

/**
 * Recent search queries, most recent first (docs/PLAN.md, search).
 * Pure rules so the list behaviour is unit-tested on the JVM; the
 * settings store only persists what these functions return. A query
 * is recorded when the user opens a result for it — a search that
 * found something — never for half-typed prefixes.
 */
object RecentSearches {

    const val MAX = 10

    /**
     * [raw] recorded at the front: whitespace collapsed, blanks
     * dropped, an existing entry for the same query (ignoring case)
     * moves to the front instead of duplicating, capped at [MAX].
     */
    fun record(current: List<String>, raw: String): List<String> {
        val q = raw.trim().replace(Regex("\\s+"), " ")
        if (q.isEmpty()) return current
        return (listOf(q) + current.filterNot { it.equals(q, ignoreCase = true) }).take(MAX)
    }

    fun remove(current: List<String>, query: String): List<String> =
        current.filterNot { it.equals(query, ignoreCase = true) }

    /**
     * Undo of Clear: [previous] comes back below anything recorded
     * since the clear ([current]), without duplicates, capped at [MAX].
     */
    fun restore(current: List<String>, previous: List<String>): List<String> =
        (current + previous.filterNot { p -> current.any { it.equals(p, ignoreCase = true) } }).take(MAX)
}
