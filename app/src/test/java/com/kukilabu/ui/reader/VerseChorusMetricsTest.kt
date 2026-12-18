package com.kukilabu.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The default layout's Drop numeral sizes and Band chorus text start. */
class VerseChorusMetricsTest {
    @Test fun dropNumeralSpansTwoLinesFromCapTopToBaseline() {
        val sp = VerseChorusMetrics.dropNumeralSp(lyricSp = 18f, lineMultiplier = 1.5f, verseCount = 4)
        // Its figure is as tall as one cap height plus one line.
        assertEquals(18f * (VerseChorusMetrics.LYRIC_CAP + 1.5f), sp * VerseChorusMetrics.NUMERAL_CAP, 0.01f)
    }

    @Test fun dropNumeralStopsGrowingAtLargeText() {
        val sp = VerseChorusMetrics.dropNumeralSp(lyricSp = 34f, lineMultiplier = 1.6f, verseCount = 4)
        assertEquals(VerseChorusMetrics.DROP_MAX_SP, sp, 0f)
    }

    @Test fun twoDigitHymnsSetEveryNumeralSmaller() {
        val one = VerseChorusMetrics.dropNumeralSp(18f, 1.5f, verseCount = 9)
        val two = VerseChorusMetrics.dropNumeralSp(18f, 1.5f, verseCount = 10)
        assertEquals(one * VerseChorusMetrics.TWO_DIGIT_SCALE, two, 0.01f)
        assertTrue(VerseChorusMetrics.dropNumeralSp(34f, 1.6f, 12) <= VerseChorusMetrics.DROP_MAX_SP)
    }

    @Test fun bandChorusLinesStartAt42dpOrInLineWithTheVerses() {
        // Inline and Label verses start at the column's edge (4 dp in): the band's 42 dp column.
        assertEquals(VerseChorusMetrics.BAND_TEXT_MIN_DP, VerseChorusMetrics.bandTextStartDp(verseTextDp = 4f, bleedDp = 6f), 0f)
        // Past wide Drop numerals, the chorus lines start where the verse text does.
        assertEquals(60f, VerseChorusMetrics.bandTextStartDp(verseTextDp = 54f, bleedDp = 6f), 0f)
    }
}
