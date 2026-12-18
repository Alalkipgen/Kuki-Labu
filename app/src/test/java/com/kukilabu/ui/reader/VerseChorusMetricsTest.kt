package com.kukilabu.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The default layout's Drop numeral and Indent chorus sizes. */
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

    @Test fun indentChorusSetsInWithTheTextUpTo28dp() {
        assertEquals(21.6f, VerseChorusMetrics.chorusIndentDp(18f), 0.01f)
        assertEquals(28f, VerseChorusMetrics.chorusIndentDp(34f), 0f)
    }
}
