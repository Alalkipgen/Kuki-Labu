package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyHymnTest {

    private fun corpus(size: Int): List<EntryKey> =
        (1..size).map { EntryKey("book", it) }

    @Test
    fun emptyCorpusHasNoPick() {
        assertNull(DailyHymn.pick(20_000L, emptyList()))
    }

    @Test
    fun sameDaySamePick() {
        val entries = corpus(755)
        assertEquals(DailyHymn.pick(20_000L, entries), DailyHymn.pick(20_000L, entries))
    }

    @Test
    fun aFullCycleVisitsEveryEntryExactlyOnce() {
        val entries = corpus(755)
        val picks = (0L until 755L).map { DailyHymn.pick(it, entries) }.toSet()
        assertEquals(entries.toSet(), picks)
    }

    @Test
    fun consecutiveDaysDoNotRepeat() {
        val entries = corpus(755)
        for (day in 0L until 100L) {
            assertTrue(DailyHymn.pick(day, entries) != DailyHymn.pick(day + 1, entries))
        }
    }
}
