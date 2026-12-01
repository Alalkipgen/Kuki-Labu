package com.kukilabu.domain

/**
 * "Did you mean" suggestions for searches that return nothing
 * (docs/PLAN.md, Phase 3 completion). Pure domain logic: the caller
 * supplies the vocabulary (normalized words from titles, first lines
 * and writers); each unknown query token of ≥ 4 chars is replaced by
 * the closest vocabulary word within edit distance 2, if one exists.
 */
object DidYouMean {

    fun suggest(rawQuery: String, vocabulary: Set<String>, variants: Map<String, String>): String? {
        if (vocabulary.isEmpty()) return null
        val tokens = Normalize.text(rawQuery, variants).split(' ').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null
        var changed = false
        val corrected = tokens.map { token ->
            if (token in vocabulary || token.length < 4) {
                token
            } else {
                val best = vocabulary
                    .filter { kotlin.math.abs(it.length - token.length) <= 2 }
                    .map { it to editDistance(token, it) }
                    .filter { it.second in 1..2 }
                    .minByOrNull { it.second }
                if (best != null) {
                    changed = true
                    best.first
                } else {
                    token
                }
            }
        }
        return if (changed) corrected.joinToString(" ") else null
    }

    /** Levenshtein distance, two-row DP. */
    fun editDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(prev[j] + 1, curr[j - 1] + 1, prev[j - 1] + cost)
            }
            val tmp = prev; prev = curr; curr = tmp
        }
        return prev[b.length]
    }
}
