package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FastScrollMarksTest {

    @Test
    fun longBookIsMarkedEveryHundred() {
        val marks = FastScrollMarks.forNumbers((1..517).toList())
        assertEquals(listOf("1", "100", "200", "300", "400", "500"), marks.map { it.text })
        assertEquals(listOf(0, 99, 199, 299, 399, 499), marks.map { it.row })
    }

    @Test
    fun midSizeBookIsMarkedEveryFifty() {
        val marks = FastScrollMarks.forNumbers((1..219).toList())
        assertEquals(listOf("1", "50", "100", "150", "200"), marks.map { it.text })
    }

    @Test
    fun shortBookGetsNoRail() {
        assertTrue(FastScrollMarks.forNumbers((1..19).toList()).isEmpty())
        assertTrue(FastScrollMarks.forTitles(List(19) { "Title $it" }).isEmpty())
    }

    @Test
    fun gapsInNumberingPointAtTheNextHymn() {
        // 100 is missing: its mark lands on the first hymn after it.
        val numbers = (1..99).toList() + (101..160).toList()
        val marks = FastScrollMarks.forNumbers(numbers)
        assertEquals(RailMark(99, "100"), marks.first { it.text == "100" })
    }

    @Test
    fun titlesAreMarkedByInitialLetter() {
        val titles = List(20) { "Aw $it" } + List(15) { "Ba $it" } + List(10) { "'Na $it" }
        val marks = FastScrollMarks.forTitles(titles)
        assertEquals(listOf(RailMark(0, "A"), RailMark(20, "B"), RailMark(35, "N")), marks)
    }

    @Test
    fun letterOfSkipsLeadingPunctuation() {
        assertEquals("K", FastScrollMarks.letterOf("\"ka pathen\""))
        assertEquals("#", FastScrollMarks.letterOf("123"))
    }
}
