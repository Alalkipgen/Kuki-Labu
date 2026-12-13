package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SolfaLineTest {

    @Test
    fun keyAndStartingNoteAreShownApart() {
        assertEquals("Doh is C · m", SolfaLine.display("Doh is C m"))
        assertEquals("Doh is E♭ · m", SolfaLine.display("Doh is E♭. m"))
        assertEquals("Doh is G · sₗ", SolfaLine.display("Doh is G.sₗ"))
        assertEquals("Doh is B♭ · sₗ", SolfaLine.display("Doh is B♭, sₗ"))
        assertEquals("Doh is E♭ · s", SolfaLine.display("Doh is E♭. s."))
        assertEquals("Doh is A♭ · d", SolfaLine.display("Doh is A♭ d"))
    }

    @Test
    fun aKeyWithoutAStartingNoteShowsTheKeyAlone() {
        assertEquals("Doh is B", SolfaLine.display("Doh is B."))
        assertEquals("Doh is A", SolfaLine.display("Doh is A"))
        assertNull(SolfaLine.parse("Doh is G.")!!.start)
    }

    @Test
    fun writtenVariantsAreNormalised() {
        // A lower-case key letter and ASCII flats or sharps.
        assertEquals("Doh is G · sₗ", SolfaLine.display("Doh is g. sₗ"))
        assertEquals("Doh is B♭ · d", SolfaLine.display("Doh is Bb d"))
        assertEquals("Doh is F♯ · m", SolfaLine.display("Doh is F# m"))
        // A "b" that starts a word is not a flat.
        assertEquals(SolfaLine.Key("B", "bass"), SolfaLine.parse("Doh is B bass"))
    }

    @Test
    fun textBeforeTheKeyIsDropped() {
        assertEquals("Doh is G · d", SolfaLine.display("G. Frane, Doh is G.d."))
    }

    @Test
    fun linesThatAreNotAKeyStayAsWritten() {
        assertEquals("L.T. No. 70", SolfaLine.display("L.T. No. 70"))
        assertEquals("John 9:25", SolfaLine.display(" John 9:25 "))
        assertEquals("Dod is G.", SolfaLine.display("Dod is G."))
        assertNull(SolfaLine.parse("PATE LAPI"))
    }
}
