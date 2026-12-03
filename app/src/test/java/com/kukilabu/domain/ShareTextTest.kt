package com.kukilabu.domain

import com.kukilabu.domain.model.HymnEntry
import com.kukilabu.domain.model.HymnText
import org.junit.Assert.assertEquals
import org.junit.Test

class ShareTextTest {
    private fun entry(verses: List<List<String>>) = HymnEntry(
        bookId = "sample",
        number = 3,
        text = HymnText(
            id = "sample-t003",
            workTitle = "River Song (Sample)",
            tune = null, meter = null, scripture = null,
            topics = emptyList(), writer = null, composer = null,
            language = "en",
            title = "River Song (Sample)",
            firstLine = "Like a river running free",
            verses = verses,
            chorus = listOf("Flow on, flow on, evermore,"),
            chorusAfterEachVerse = false,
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
}
