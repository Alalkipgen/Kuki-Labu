package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey

/**
 * The hymn of the day (docs/PLAN.md, library): one hymn per day,
 * the same for every user, with no server and no notification — a
 * pure function of the day number and the entry list, so the web
 * version computes the identical pick.
 *
 * The daily step is the first number from [BASE_STEP] up that is
 * coprime with the corpus size, so over `size` consecutive days the
 * pick visits every entry exactly once before repeating — for every
 * size, not only the 755 entries the corpus had when 264 was chosen
 * (a fixed 264 covered only size / gcd(264, size) entries: a third of
 * a 756-entry corpus). For 755 the step is still 264, so today's picks
 * do not change.
 */
object DailyHymn {

    const val BASE_STEP = 264L

    fun pick(epochDay: Long, entries: List<EntryKey>): EntryKey? {
        if (entries.isEmpty()) return null
        val sorted = entries.sortedWith(compareBy({ it.bookId }, { it.number }))
        val size = sorted.size.toLong()
        val index = Math.floorMod(Math.floorMod(epochDay, size) * stepFor(size), size).toInt()
        return sorted[index]
    }

    /** The first step from [BASE_STEP] up that shares no factor with [size]. */
    fun stepFor(size: Long): Long {
        var step = BASE_STEP
        while (gcd(step, size) != 1L) step++
        return step
    }

    private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)
}
