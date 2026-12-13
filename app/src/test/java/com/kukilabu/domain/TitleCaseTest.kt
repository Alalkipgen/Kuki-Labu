package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TitleCaseTest {

    @Test
    fun capitalisesEachWord() {
        assertEquals("Leiset Chunga Cheng Mijousen", TitleCase.of("LEISET CHUNGA CHENG MIJOUSEN"))
    }

    @Test
    fun keepsApostrophesInsideWords() {
        assertEquals("Eisem'a Eihuhhing Pau Chu Vahchoijun", TitleCase.of("EISEM'A EIHUHHING PAU CHU VAHCHOIJUN"))
    }

    @Test
    fun capitalisesEachHyphenPart() {
        assertEquals("I-Lhagao", TitleCase.of("I-LHAGAO"))
        assertEquals("Ikai-Jun", TitleCase.of("IKAI-JUN"))
    }

    @Test
    fun skipsLeadingPunctuationAndKeepsTrailingPunctuation() {
        assertEquals("Ta!", TitleCase.of("TA!"))
        assertEquals("(Jesu)", TitleCase.of("(JESU)"))
        assertEquals("Nantem?", TitleCase.of("NANTEM?"))
    }

    @Test
    fun collapsesRunsOfWhitespaceAndTrims() {
        assertEquals("Pathen Chungnung", TitleCase.of("  PATHEN \t CHUNGNUNG "))
    }

    @Test
    fun leavesDigitsAndEmptyAlone() {
        assertEquals("", TitleCase.of(""))
        assertEquals("23", TitleCase.of("23"))
    }

    @Test
    fun displayKeepsTitlesThatAreAlreadyMixedCase() {
        assertEquals("Wake the morning with a song", TitleCase.display("Wake the morning with a song"))
        assertEquals("Lapi", TitleCase.display("LAPI"))
    }
}
