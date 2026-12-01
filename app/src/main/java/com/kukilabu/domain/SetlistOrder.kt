package com.kukilabu.domain

/**
 * Setlist ordering rules (docs/PLAN.md §5.2). Entries carry an
 * explicit position; play order is position order. Pure functions so
 * the rules are unit-tested on the JVM — the Room DAO itself only
 * stores and reads rows.
 */
object SetlistOrder {

    /** Position for an entry appended after the existing ones. */
    fun nextPosition(existingPositions: List<Int>): Int =
        (existingPositions.maxOrNull() ?: -1) + 1

    /**
     * The position assignment after entries are added or removed:
     * [count] entries in play order get positions 0..count-1, closing
     * any gaps a removal left.
     */
    fun resequenced(count: Int): List<Int> = (0 until count).toList()
}
