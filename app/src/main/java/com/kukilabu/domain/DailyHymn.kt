package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey

/**
 * The hymn of the day (docs/PLAN.md, library): one hymn per day,
 * the same for every user, with no server and no notification — a
 * pure function of the day number and the entry list, so the web
 * version computes the identical pick. The step is coprime with
 * 755 (5 × 151), the current corpus size, so over 755 consecutive
 * days the pick visits every entry exactly once before repeating;
 * for other sizes it still spreads picks across the books instead
 * of walking neighbours day after day.
 */
object DailyHymn {

    private const val STEP = 264L

    fun pick(epochDay: Long, entries: List<EntryKey>): EntryKey? {
        if (entries.isEmpty()) return null
        val sorted = entries.sortedWith(compareBy({ it.bookId }, { it.number }))
        val index = Math.floorMod(epochDay * STEP, sorted.size.toLong()).toInt()
        return sorted[index]
    }
}
