package com.kukilabu.domain

import com.kukilabu.domain.model.HymnEntry
import com.kukilabu.domain.model.HymnText
import org.junit.Assert.assertEquals
import org.junit.Test

class ShareTextTest {
    private fun entry(
        verses: List<List<String>>,
        chorus: List<String>? = listOf("Flow on, flow on, evermore,"),
        chorusAfterEachVerse: Boolean = false,
    ) = HymnEntry(
        bookId = "sample",
        number = 3,
        text = HymnText(
            id = "sample-t003",
            workTitle = "River Song (Sample)",
            tune = null, meter = null, scripture = null,
            topics = emptyList(), writer = null, composer = null,
            title = "River Song (Sample)",
            firstLine = "Like a river running free",
            verses = verses,
            chorus = chorus,
            chorusAfterEachVerse = chorusAfterEachVerse,
            solfa = null,
            source = "test",
            proofread = 2,
            status = "active",
        ),
    )

    @Test fun numberTitleAndFirstVerseOnly() {
        val text = ShareText.hymn(
            entry(
                listOf(
                    listOf("Like a river running free,", "Flowing to the endless sea,"),
                    listOf("Second verse must not appear,"),
                )
            )
        )
        assertEquals(
            "3. River Song (Sample)\n\nLike a river running free,\nFlowing to the endless sea,",
            text,
        )
    }

    @Test fun noVersesYieldsJustTheHeading() {
        assertEquals("3. River Song (Sample)", ShareText.hymn(entry(emptyList())))
    }

    @Test fun fullHymnIncludesAllVersesAndChorusOnce() {
        val text = ShareText.fullHymn(
            entry(
                verses = listOf(
                    listOf("Like a river running free,", "Flowing to the endless sea,"),
                    listOf("Second verse appears too,"),
                ),
                chorus = listOf("Flow on, flow on, evermore,"),
                chorusAfterEachVerse = false,
            ),
            chorusLabel = "Chorus",
        )
        assertEquals(
            "3. River Song (Sample)\n\n" +
                "1\nLike a river running free,\nFlowing to the endless sea,\n\n" +
                "Chorus\nFlow on, flow on, evermore,\n\n" +
                "2\nSecond verse appears too,",
            text,
        )
    }

    @Test fun fullHymnRepeatsChorusWhenChorusAfterEachVerse() {
        val text = ShareText.fullHymn(
            entry(
                verses = listOf(listOf("Verse one"), listOf("Verse two")),
                chorus = listOf("Refrain"),
                chorusAfterEachVerse = true,
            ),
            chorusLabel = "Chorus",
        )
        assertEquals(
            "3. River Song (Sample)\n\n" +
                "1\nVerse one\n\nChorus\nRefrain\n\n" +
                "2\nVerse two\n\nChorus\nRefrain",
            text,
        )
    }

    @Test fun sectionCarriesHeadingBookLabelAndVerbatimLines() {
        val text = ShareText.section(
            entry(listOf(listOf("Like a river running free,"))),
            bookTitle = "Sample Book",
            label = "Verse 2",
            lines = listOf("Second verse must appear,", "Word for word,"),
        )
        assertEquals(
            "3. River Song (Sample) — Sample Book\n\nVerse 2\n\nSecond verse must appear,\nWord for word,",
            text,
        )
    }

    @Test fun sectionWithoutBookOrLabelIsHeadingAndLines() {
        val text = ShareText.section(
            entry(listOf(listOf("Like a river running free,"))),
            bookTitle = null,
            label = null,
            lines = listOf("Flow on, flow on, evermore,"),
        )
        assertEquals("3. River Song (Sample)\n\nFlow on, flow on, evermore,", text)
    }

    @Test fun sectionsListVerseOneThenChorusThenTheRestOnce() {
        val sections = ShareText.sections(
            entry(
                listOf(listOf("One a", "One b"), emptyList(), listOf("Three")),
                chorusAfterEachVerse = true,
            ),
        )
        assertEquals(
            listOf(
                ShareText.Section(1, listOf("One a", "One b")),
                ShareText.Section(null, listOf("Flow on, flow on, evermore,")),
                ShareText.Section(3, listOf("Three")),
            ),
            sections,
        )
    }

    @Test fun sectionsWithoutChorusAreTheVerses() {
        assertEquals(
            listOf(ShareText.Section(1, listOf("A")), ShareText.Section(2, listOf("B"))),
            ShareText.sections(entry(listOf(listOf("A"), listOf("B")), chorus = null)),
        )
    }

    @Test fun copiedTextKeepsRepeatMarksAsWritten() {
        // Copy and share keep "(n)" and the group braces (D-199); only the reader draws badges.
        val lines = listOf("{Like a river (2) running free,", "Flowing to the sea.} (2)")
        val e = entry(listOf(lines), chorus = listOf("Flow on (3)"))
        assertEquals("3. River Song (Sample)\n\n${lines.joinToString("\n")}", ShareText.hymn(e))
        assertEquals(
            "3. River Song (Sample)\n\n1\n${lines.joinToString("\n")}\n\nFlow on (3)",
            ShareText.fullHymn(e),
        )
    }
}
