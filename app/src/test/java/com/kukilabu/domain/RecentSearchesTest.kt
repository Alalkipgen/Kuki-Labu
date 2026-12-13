package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentSearchesTest {

    @Test
    fun newestFirst() {
        val list = RecentSearches.record(RecentSearches.record(emptyList(), "first"), "second")
        assertEquals(listOf("second", "first"), list)
    }

    @Test
    fun reRecordingMovesToFrontWithoutDuplicating() {
        val list = RecentSearches.record(listOf("alpha", "beta", "gamma"), "GAMMA")
        assertEquals(listOf("GAMMA", "alpha", "beta"), list)
    }

    @Test
    fun blanksAreIgnoredAndWhitespaceCollapses() {
        assertEquals(emptyList<String>(), RecentSearches.record(emptyList(), "   "))
        assertEquals(listOf("a b"), RecentSearches.record(emptyList(), "  a \n b  "))
    }

    @Test
    fun cappedAtMax() {
        var list = emptyList<String>()
        for (i in 1..(RecentSearches.MAX + 3)) list = RecentSearches.record(list, "q$i")
        assertEquals(RecentSearches.MAX, list.size)
        assertEquals("q${RecentSearches.MAX + 3}", list.first())
    }

    @Test
    fun removeDropsOnlyTheNamedQuery() {
        assertEquals(
            listOf("alpha", "gamma"),
            RecentSearches.remove(listOf("alpha", "Beta", "gamma"), "beta"),
        )
    }

    @Test
    fun restorePutsTheClearedListBackBelowNewQueries() {
        val before = listOf("kalen na", "ka lenna", "93")
        assertEquals(before, RecentSearches.restore(emptyList(), before))
        assertEquals(
            listOf("pathen", "kalen na", "ka lenna", "93"),
            RecentSearches.restore(listOf("pathen"), before),
        )
        assertEquals(listOf("93", "kalen na", "ka lenna"), RecentSearches.restore(listOf("93"), before))
        val many = (1..RecentSearches.MAX).map { "q$it" }
        assertEquals(RecentSearches.MAX, RecentSearches.restore(listOf("new"), many).size)
    }
}
