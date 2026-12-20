package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateFormatTest {

    @Test
    fun whatsNewTakesThePlainBulletsOfTheChangelogSection() {
        val notes = """
            ## [0.2.0] - 2026-12-10
            ### Added
            - **Lyric card**: full title, [8 colours](https://example.com), 3 sizes
            * Settings: `Text & spacing` and Auto-scroll sheets

            1. Bug fixes
            - A fourth line
            **Full Changelog**: https://github.com/a/b/compare/v0.1.0...v0.2.0
        """.trimIndent()
        assertEquals(
            listOf(
                "Lyric card: full title, 8 colours, 3 sizes",
                "Settings: Text & spacing and Auto-scroll sheets",
                "Bug fixes",
            ),
            UpdateFormat.whatsNew(notes),
        )
    }

    @Test
    fun whatsNewJoinsWrappedLinesAndKeepsTheFirstSentence() {
        // The 1.0.0 notes: hard-wrapped like the rest of CHANGELOG.md.
        val notes = """
            ## [1.0.0] - 2026-12-20

            The first public release. 0.0.1 was a draft build of the same
            changes, for checking on phones, and was never published.

            ### Added
            - **Collections in Favourites:** group your favourite hymns, such as
              Christmas or Youth night. A hymn's ⋮ › Add to collection ticks the
              collections it is in.
            - **Hymn updates:** Settings › App › Hymn updates checks for new and
              corrected hymns — no app update needed
        """.trimIndent()
        assertEquals(
            listOf(
                "The first public release.",
                "Collections in Favourites: group your favourite hymns, such as Christmas or Youth night.",
                "Hymn updates: Settings › App › Hymn updates checks for new and corrected hymns — no app update needed",
            ),
            UpdateFormat.whatsNew(notes),
        )
    }

    @Test
    fun aVeryLongLineIsCut() {
        val line = UpdateFormat.whatsNew("- " + "word ".repeat(60)).single()
        assertEquals(160, line.length)
        assertEquals('…', line.last())
    }

    @Test
    fun whatsNewOfEmptyOrHeadingOnlyNotesIsEmpty() {
        assertEquals(emptyList<String>(), UpdateFormat.whatsNew(""))
        assertEquals(emptyList<String>(), UpdateFormat.whatsNew("## v0.2.0\n\n### Fixed\n"))
    }

    @Test
    fun megabytesHaveOneDecimal() {
        assertEquals("6.8 MB", UpdateFormat.megabytes(7_130_317))
        assertEquals("0.1 MB", UpdateFormat.megabytes(2_000))
        assertEquals("0.0 MB", UpdateFormat.megabytes(0))
    }

    @Test
    fun progressSaysHowMuchIsDown() {
        assertEquals(Triple(42, "2.9", "6.8 MB"), UpdateFormat.progress(42, 7_130_317))
        assertEquals(Triple(0, "0.0", "6.8 MB"), UpdateFormat.progress(-5, 7_130_317))
        assertEquals(Triple(100, "6.8", "6.8 MB"), UpdateFormat.progress(140, 7_130_317))
    }

    @Test
    fun releaseDateIsDayMonthYear() {
        assertEquals("10 Dec 2026", UpdateFormat.releaseDate("2026-12-10T08:00:00Z"))
        assertEquals("1 Jan 2027", UpdateFormat.releaseDate("2027-01-01"))
        assertNull(UpdateFormat.releaseDate(null))
        assertNull(UpdateFormat.releaseDate("soon"))
        assertNull(UpdateFormat.releaseDate("2026-13-01T00:00:00Z"))
    }
}
