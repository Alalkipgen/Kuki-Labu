package com.kukilabu.domain

import com.kukilabu.domain.model.HistoryItem

/** The day groups of the Saved tab's History list, newest first. */
enum class HistoryDay { TODAY, YESTERDAY, EARLIER }

/**
 * Splits History into Today · Yesterday · Earlier. The caller passes the
 * local midnights (computed with the device calendar, so a daylight-saving
 * day is still one calendar day); this stays pure and testable. Items keep
 * their order inside a group, and empty groups are left out.
 */
object HistoryDays {
    fun dayOf(viewedAt: Long, startOfToday: Long, startOfYesterday: Long): HistoryDay = when {
        viewedAt >= startOfToday -> HistoryDay.TODAY
        viewedAt >= startOfYesterday -> HistoryDay.YESTERDAY
        else -> HistoryDay.EARLIER
    }

    fun group(
        items: List<HistoryItem>,
        startOfToday: Long,
        startOfYesterday: Long,
    ): List<Pair<HistoryDay, List<HistoryItem>>> {
        val byDay = items.groupBy { dayOf(it.viewedAt, startOfToday, startOfYesterday) }
        return HistoryDay.entries.mapNotNull { day -> byDay[day]?.let { day to it } }
    }
}
