package com.kukilabu.domain

import com.kukilabu.domain.model.SearchHit

/** Where a search hit was found; the result groups, top to bottom (D-42). */
enum class SearchGroup {
    NUMBER,
    TITLES,
    LYRICS,
    WRITER,
    NO_SPACE,
}

/**
 * Splits ranked hits into the groups the Search screen shows under a
 * header with a count ("In titles 65"), so the reader sees why each hymn
 * came up. Order inside a group is the ranked order. Pure Kotlin.
 */
object SearchGroups {

    /** Rows shown per group before "Show all N". */
    const val CAP = 25

    fun groupOf(tier: Int): SearchGroup = when (tier) {
        SearchRank.TIER_TITLE -> SearchGroup.TITLES
        SearchRank.TIER_FIRST_LINE, SearchRank.TIER_LINE -> SearchGroup.LYRICS
        SearchRank.TIER_WRITER -> SearchGroup.WRITER
        SearchRank.TIER_NO_SPACE -> SearchGroup.NO_SPACE
        else -> if (tier <= 0) SearchGroup.NUMBER else SearchGroup.LYRICS
    }

    /** Non-empty groups in [SearchGroup] order. */
    fun of(hits: List<SearchHit>): List<Pair<SearchGroup, List<SearchHit>>> {
        val byGroup = hits.groupBy { groupOf(it.tier) }
        return SearchGroup.entries.mapNotNull { g -> byGroup[g]?.let { g to it } }
    }

    /** The rows to draw for a group: all when [expanded], else the first [CAP]. */
    fun <T> visible(rows: List<T>, expanded: Boolean): List<T> =
        if (expanded || rows.size <= CAP) rows else rows.take(CAP)
}
