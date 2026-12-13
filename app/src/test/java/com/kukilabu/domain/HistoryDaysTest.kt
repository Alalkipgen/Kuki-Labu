package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HistoryItem
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryDaysTest {
    private val hour = 3_600_000L
    private val today = 100 * 24 * hour
    private val yesterday = today - 24 * hour

    private fun item(n: Int, at: Long) = HistoryItem(EntryKey("houbungla", n), at)

    @Test fun midnightBelongsToTheNewDay() {
        assertEquals(HistoryDay.TODAY, HistoryDays.dayOf(today, today, yesterday))
        assertEquals(HistoryDay.YESTERDAY, HistoryDays.dayOf(today - 1, today, yesterday))
        assertEquals(HistoryDay.YESTERDAY, HistoryDays.dayOf(yesterday, today, yesterday))
        assertEquals(HistoryDay.EARLIER, HistoryDays.dayOf(yesterday - 1, today, yesterday))
    }

    @Test fun groupsKeepOrderAndSkipEmptyDays() {
        val items = listOf(item(93, today + 9 * hour), item(8, today + 1), item(2, yesterday - 5 * hour))
        val groups = HistoryDays.group(items, today, yesterday)
        assertEquals(listOf(HistoryDay.TODAY, HistoryDay.EARLIER), groups.map { it.first })
        assertEquals(listOf(93, 8), groups[0].second.map { it.key.number })
        assertEquals(listOf(2), groups[1].second.map { it.key.number })
    }

    @Test fun aShortDaylightSavingDayIsStillOneDay() {
        // A 23-hour "yesterday": the caller's midnights decide, not a fixed 24 h.
        val shortYesterday = today - 23 * hour
        assertEquals(HistoryDay.YESTERDAY, HistoryDays.dayOf(shortYesterday, today, shortYesterday))
        assertEquals(HistoryDay.EARLIER, HistoryDays.dayOf(shortYesterday - 1, today, shortYesterday))
    }

    @Test fun emptyHistoryHasNoGroups() {
        assertEquals(emptyList<Pair<HistoryDay, List<HistoryItem>>>(), HistoryDays.group(emptyList(), today, yesterday))
    }
}
