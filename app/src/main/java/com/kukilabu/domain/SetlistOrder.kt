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

    /** [list] with the item at [from] taken out and put back at [to] (a drag step, D-61). */
    fun <T> moved(list: List<T>, from: Int, to: Int): List<T> {
        if (from !in list.indices || to !in list.indices || from == to) return list
        val out = list.toMutableList()
        out.add(to, out.removeAt(from))
        return out
    }

    /**
     * The play order after a drag (D-61): [wanted] as far as it names
     * entries still in [current], then any entries [wanted] missed (added
     * while dragging) in their old order. Unknown or repeated keys are
     * ignored, so a stale drag never adds or drops a hymn.
     */
    fun <T> reordered(current: List<T>, wanted: List<T>): List<T> {
        val present = current.toSet()
        val head = wanted.filter { it in present }.distinct()
        val placed = head.toSet()
        return head + current.filter { it !in placed }
    }

    /**
     * Undo of a removal: [item] back at [index] of [current], clamped to
     * the ends (the list may have changed meanwhile). A list that already
     * holds [item] is returned as it is, so an Undo never adds a duplicate.
     */
    fun <T> restored(current: List<T>, item: T, index: Int): List<T> {
        if (item in current) return current
        val out = current.toMutableList()
        out.add(index.coerceIn(0, out.size), item)
        return out
    }
}
