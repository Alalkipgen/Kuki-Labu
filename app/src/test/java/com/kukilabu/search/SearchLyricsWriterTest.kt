package com.kukilabu.search

import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.pack.PackPerson
import com.kukilabu.data.pack.PackSong
import com.kukilabu.data.pack.PackWork
import com.kukilabu.domain.Candidate
import com.kukilabu.domain.Normalize
import com.kukilabu.domain.SearchRank
import com.kukilabu.domain.model.HymnSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Search correctness: writer/composer names are not lyrics. Converted from the
 * 2026-12-12 review finding F2: the people text was appended to the
 * indexed body and counted as a lyric match, so a writer-only hit could
 * never reach the writer tier. Phrases still match across line breaks.
 */
class SearchLyricsWriterTest {

    private val song = PackSong(
        id = "t9001",
        work = PackWork(title = "Pathen lungset", writer = PackPerson("Ngulhao Thomsong")),
        language = "tdh",
        title = "Pathen lungset",
        firstLine = "Pathen lungset ahi",
        verses = listOf(listOf("Pathen lungset ahi", "Ka hinna jousea")),
        source = "review-fixture",
    )

    private val body = PackImporter.normalizedSearchBody(song, emptyMap())
    private val writer = Normalize.text(PackImporter.searchPeopleText(song), emptyMap())

    private fun candidate(q: String) = Candidate(
        summary = HymnSummary(song.id, "houbungla", 1, song.title, song.firstLine),
        normalizedTitle = Normalize.text(song.title, emptyMap()),
        normalizedFirstLine = Normalize.text(song.firstLine, emptyMap()),
        normalizedWriter = writer,
        matchedLine = SearchRank.matchedLyrics(body, q, writer),
        ftsScore = 0.0,
    )

    @Test
    fun lyricTextDropsOnlyTheTrailingPeopleText() {
        assertTrue(body.endsWith("ngulhao thomsong"))
        assertEquals(
            "pathen lungset pathen lungset ahi pathen lungset ahi ka hinna jousea",
            SearchRank.lyricText(body, writer),
        )
    }

    @Test
    fun writerOnlyMatchRanksInWriterTier() {
        val q = Normalize.text("Thomsong", emptyMap())
        val c = candidate(q)
        assertNull(c.matchedLine)
        assertEquals(SearchRank.TIER_WRITER, SearchRank.tierOf(c, q))
    }

    @Test
    fun lyricMatchStillRanksAsLine() {
        val q = Normalize.text("jousea", emptyMap())
        val c = candidate(q)
        assertNotNull(c.matchedLine)
        assertEquals(SearchRank.TIER_LINE, SearchRank.tierOf(c, q))
    }

    @Test
    fun songWithoutPeople_keepsAllItsLyrics() {
        val anonymous = song.copy(work = PackWork(title = "Pathen lungset"))
        val anonBody = PackImporter.normalizedSearchBody(anonymous, emptyMap())
        assertEquals(anonBody, SearchRank.lyricText(anonBody, ""))
        assertNotNull(SearchRank.matchedLyrics(anonBody, "jousea", ""))
    }

    @Test
    fun phraseStillMatchesAcrossALineBreak() {
        // "ahi ka" spans the end of one lyric line and the start of the next;
        // users remember phrases, not line breaks.
        assertTrue(body.contains("ahi ka"))
    }
}
