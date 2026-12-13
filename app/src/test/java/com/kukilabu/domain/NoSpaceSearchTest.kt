package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.domain.model.SearchHit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** D-42: "Ignoring spaces" matching, snippets and the result groups. */
class NoSpaceSearchTest {

    private fun summary(book: String, n: Int, title: String) = HymnSummary("s$book$n", book, n, title, title)

    @Test
    fun compactQueryNeedsFourLettersAndIsNeverABareNumber() {
        assertEquals("kalenna", NoSpaceSearch.compactQuery("kalen na"))
        assertEquals("kalenna", NoSpaceSearch.compactQuery("ka lenna"))
        assertNull(NoSpaceSearch.compactQuery("ka l"))
        assertNull(NoSpaceSearch.compactQuery("1234"))
        assertEquals("ka12", NoSpaceSearch.compactQuery("ka 12"))
    }

    @Test
    fun everySpellingMatchesTheSameLinesAndExcludesNormalHits() {
        val entries = listOf(
            NoSpaceSearch.entryOf(summary("a", 1, "KALENNA GAMTHIP"), listOf("KALENNA GAMTHIP", "Pathen hi"), emptyMap()),
            NoSpaceSearch.entryOf(summary("a", 2, "Other"), listOf("Other", "Ka lenna gamthip"), emptyMap()),
            NoSpaceSearch.entryOf(summary("b", 3, "Third"), listOf("Third", "Pakai vetan ka- lennau gam,"), emptyMap()),
            // Two line ends never join: "...ka" + "lenna..." is not a hit.
            NoSpaceSearch.entryOf(summary("b", 4, "Fourth"), listOf("Fourth", "Hinna ka", "lenna ahi"), emptyMap()),
        )
        for (q in listOf("kalen na", "ka lenna", "kalenna", "KA-LENNA")) {
            val c = NoSpaceSearch.compactQuery(Normalize.text(q, emptyMap()))!!
            assertEquals(q, listOf(1, 2, 3), NoSpaceSearch.matches(entries, c).map { it.summary.number })
        }
        assertEquals(listOf(3), NoSpaceSearch.matches(entries, "kalenna", bookId = "b").map { it.summary.number })
        assertEquals(
            listOf(2, 3),
            NoSpaceSearch.matches(entries, "kalenna", exclude = setOf(EntryKey("a", 1))).map { it.summary.number },
        )
    }

    @Test
    fun snippetHighlightsTheStretchInTheOriginalLine() {
        val lines = listOf("O! Pakai Vannoi", "Lhandampu le ka- lenna.", "Ka lenna gamthip")
        val s = NoSpaceSearch.snippet(lines, "kalenna", emptyMap())!!
        assertEquals("Lhandampu le ka- lenna.", s.line)
        assertEquals(listOf(13..21), s.spans)
        assertEquals("ka- lenna", s.line.substring(s.spans[0]))

        val title = NoSpaceSearch.snippet(listOf("Kalenna Gamthip Hin Dalhan", "x"), "kalen na", emptyMap())!!
        assertEquals("Kalenna", title.line.substring(title.spans.single()))

        // Typographic apostrophes fold like the normal snippet.
        val apos = NoSpaceSearch.snippet(listOf("Ka’n lenna"), "ka'nlenna", emptyMap())!!
        assertEquals("Ka’n lenna", apos.line.substring(apos.spans.single()))

        assertNull(NoSpaceSearch.snippet(listOf("Hinna ka", "lenna ahi"), "kalenna", emptyMap()))
    }

    @Test
    fun aVariantOnlyMatchStillReturnsTheLineWithoutSpans() {
        val variants = mapOf("awgin" to "ogin")
        val s = NoSpaceSearch.snippet(listOf("Ka awgin na"), "kaog inna", variants)!!
        assertEquals("Ka awgin na", s.line)
        assertTrue(s.spans.isEmpty())
    }

    @Test
    fun groupsFollowTheTiersInScreenOrder() {
        fun hit(n: Int, tier: Int) = SearchHit(summary("a", n, "T$n"), tier, null)
        val hits = listOf(
            hit(1, 0), hit(2, SearchRank.TIER_TITLE), hit(3, SearchRank.TIER_FIRST_LINE),
            hit(4, SearchRank.TIER_LINE), hit(5, SearchRank.TIER_WRITER), hit(6, SearchRank.TIER_NO_SPACE),
        )
        val groups = SearchGroups.of(hits.shuffled(java.util.Random(4)).sortedBy { it.tier })
        assertEquals(
            listOf(SearchGroup.NUMBER, SearchGroup.TITLES, SearchGroup.LYRICS, SearchGroup.WRITER, SearchGroup.NO_SPACE),
            groups.map { it.first },
        )
        assertEquals(listOf(3, 4), groups[2].second.map { it.summary.number })
        assertEquals(SearchGroups.CAP, SearchGroups.visible((1..40).toList(), expanded = false).size)
        assertEquals(40, SearchGroups.visible((1..40).toList(), expanded = true).size)
        assertEquals(25, SearchGroups.visible((1..25).toList(), expanded = false).size)
    }
}
