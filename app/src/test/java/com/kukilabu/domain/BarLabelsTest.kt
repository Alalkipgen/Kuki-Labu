package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BarLabelsTest {

    private val full = listOf("All", "Houbungla", "Ladeilhen", "Lachom")
    private val short = listOf("All", "HBL", "LDL", "LCM")

    /** Fits while the names' total length is at most [room] characters. */
    private fun fitsIn(room: Int): (List<String>) -> Boolean = { names -> names.sumOf { it.length } <= room }

    @Test
    fun fullNamesWhenTheyFit() {
        assertEquals(full, BarLabels.choose(full, short, selectedIndex = 2, fits = fitsIn(100)))
    }

    @Test
    fun selectedInFullAndTheRestShortWhenOnlyThatFits() {
        // All + HBL + Ladeilhen + LCM = 3 + 3 + 9 + 3 = 18 characters.
        assertEquals(
            listOf("All", "HBL", "Ladeilhen", "LCM"),
            BarLabels.choose(full, short, selectedIndex = 2, fits = fitsIn(18)),
        )
    }

    @Test
    fun allShortWhenEvenTheSelectedFullNameDoesNotFit() {
        assertEquals(short, BarLabels.choose(full, short, selectedIndex = 2, fits = fitsIn(17)))
    }

    @Test
    fun allShortWhenNothingFitsSoTheBarScrolls() {
        assertEquals(short, BarLabels.choose(full, short, selectedIndex = 1, fits = fitsIn(0)))
    }

    @Test
    fun knownBooksHaveTheirShortNames() {
        assertEquals("HBL", BookShortName.of("houbungla", "Houbungla"))
        assertEquals("LDL", BookShortName.of("ladeilhen", "Ladeilhen"))
        assertEquals("LCM", BookShortName.of("lachom", "Lachom"))
    }

    @Test
    fun anotherBookIsItsTitlesFirstThreeLetters() {
        assertEquals("ZAI", BookShortName.of("zaideih", "Zaideih"))
        assertEquals("NEW", BookShortName.of("new-book", " "))
    }
}
