package com.kukilabu.domain

import com.kukilabu.domain.model.HymnSummary
import org.junit.Test
import org.junit.Assert.assertEquals

class SearchRankTest {
    private fun candidate(id: String, title: String, first: String, writer: String = "", line: String? = "x") =
        Candidate(
            summary = HymnSummary(id, "sample", 1, title, first),
            normalizedTitle = title,
            normalizedFirstLine = first,
            normalizedWriter = writer,
            matchedLine = line,
            ftsScore = 0.0,
        )

    @Test fun titleBeatsFirstLineBeatsLine() {
        val hits = SearchRank.rank(
            listOf(
                candidate("line-hit", "other song", "another line", line = "morning has come"),
                candidate("first-hit", "other song", "morning has come"),
                candidate("title-hit", "morning praise", "wake now"),
            ),
            "morning",
        )
        assertEquals(listOf("title-hit", "first-hit", "line-hit"), hits.map { it.summary.id })
        assertEquals(
            listOf(SearchRank.TIER_TITLE, SearchRank.TIER_FIRST_LINE, SearchRank.TIER_LINE),
            hits.map { it.tier },
        )
    }
}
