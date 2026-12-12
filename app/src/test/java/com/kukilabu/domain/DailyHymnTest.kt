package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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

    /** Hymn-of-the-day coverage: a full cycle covers every entry for any corpus size, not only 755. */
    @Test
    fun aFullCycleVisitsEveryEntryForOtherSizesToo() {
        for (size in listOf(1, 2, 264, 528, 754, 756, 760, 800, 1000)) {
            val entries = corpus(size)
            val picks = (0L until size.toLong()).map { DailyHymn.pick(20_000L + it, entries) }.toSet()
            assertEquals("size $size", size, picks.size)
        }
    }

    /** The current 755-entry corpus keeps the picks it had with the fixed step 264. */
    @Test
    fun currentCorpusSizeKeepsItsPicks() {
        val entries = corpus(755)
        assertEquals(264L, DailyHymn.stepFor(755))
        for (day in 19_000L until 21_000L) {
            val legacy = entries[Math.floorMod(day * 264L, 755L).toInt()]
            assertEquals(legacy, DailyHymn.pick(day, entries))
        }
    }

    /** Fixed picks from test-data/daily-hymn.tsv: a change to the step rule shows up here. */
    @Test
    fun matchesTheSharedParityFixture() {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null && !File(dir, "test-data/daily-hymn.tsv").isFile) dir = dir.parentFile
        val fixture = File(requireNotNull(dir) { "test-data/daily-hymn.tsv not found" }, "test-data/daily-hymn.tsv")
        val rows = fixture.readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") && !it.startsWith("size\t") }
        assertTrue("fixture has rows", rows.isNotEmpty())
        for (row in rows) {
            val (size, day, step, number) = row.split('\t').map { it.trim().toLong() }
            assertEquals("step for $size", step, DailyHymn.stepFor(size))
            assertEquals("pick for size $size day $day", EntryKey("book", number.toInt()), DailyHymn.pick(day, corpus(size.toInt())))
        }
    }

    @Test
    fun consecutiveDaysDoNotRepeat() {
        val entries = corpus(755)
        for (day in 0L until 100L) {
            assertTrue(DailyHymn.pick(day, entries) != DailyHymn.pick(day + 1, entries))
        }
    }
}
