package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordPaletteTest {

    @Test
    fun theKeysChordsAreSpeltAsTheKeySpellsThem() {
        assertEquals(listOf("Bb", "Cm", "Dm", "Eb", "F", "Gm", "Adim"), ChordPalette.inKey("Bb"))
        assertEquals(listOf("G", "Am", "Bm", "C", "D", "Em", "F#dim"), ChordPalette.inKey("G"))
        assertEquals(listOf("F", "Gm", "Am", "Bb", "C", "Dm", "Edim"), ChordPalette.inKey("F"))
        assertEquals(listOf("Ab", "Bbm", "Cm", "Db", "Eb", "Fm", "Gdim"), ChordPalette.inKey("Ab"))
        assertEquals(listOf("Db", "Ebm", "Fm", "Gb", "Ab", "Bbm", "Cdim"), ChordPalette.inKey("Db"))
        assertEquals(listOf("E", "F#m", "G#m", "A", "B", "C#m", "D#dim"), ChordPalette.inKey("E"))
        assertEquals(listOf("F#", "G#m", "A#m", "B", "C#", "D#m", "E#dim"), ChordPalette.inKey("F#"))
        // A minor key: i ii° III iv v, the major V, VI VII.
        assertEquals(listOf("Em", "F#dim", "G", "Am", "Bm", "B", "C", "D"), ChordPalette.inKey("Em"))
        assertEquals(listOf("Fm", "Gdim", "Ab", "Bbm", "Cm", "C", "Db", "Eb"), ChordPalette.inKey("Fm"))
        assertEquals(listOf("Am", "Bdim", "C", "Dm", "Em", "E", "F", "G"), ChordPalette.inKey("Am"))
    }

    @Test
    fun everyOfferedChordIsOneTheReaderCanShow() {
        val keys = listOf("C", "G", "D", "A", "E", "B", "F#", "Db", "Ab", "Eb", "Bb", "F", "Am", "Em", "Dm", "Gm", "Cm", "F#m", "D#", "G#")
        for (key in keys) {
            val chords = ChordPalette.inKey(key)
            assertEquals(key, if (key.endsWith("m")) 8 else 7, chords.size)
            assertEquals(key, chords.size, ChordPalette.numerals(key).size)
            chords.forEach { assertTrue("$key: $it", ChordPro.isChord(it)) }
            ChordPalette.endings.forEach { e -> assertTrue("$key + $e", ChordPro.isChord(ChordPalette.withEnding(chords[0], e)!!)) }
        }
        // D# major would need F##; the plain enharmonic note stands in.
        assertEquals("G", ChordPalette.scale("D#")!![2])
        assertTrue(ChordPalette.inKey("H").isEmpty())
        assertNull(ChordPalette.scale("Bbb"))
    }

    @Test
    fun aKeyStartsFromItsTonicChord() {
        assertEquals("G", ChordPalette.tonic("G"))
        assertEquals("Em", ChordPalette.tonic("Em"))
        assertEquals("Bb", ChordPalette.tonic("Bb"))
        assertNull(ChordPalette.tonic("H"))
    }

    @Test
    fun endingsAndBassNotesBuildOnTheRoot() {
        assertEquals("Eb", ChordPalette.root("Ebmaj7"))
        assertEquals("D", ChordPalette.root("D/F#"))
        assertNull(ChordPalette.root("x"))
        assertEquals("Eb7", ChordPalette.withEnding("Eb", "7"))
        assertEquals("Cmaj7", ChordPalette.withEnding("Cm", "maj7"))
        assertEquals("Gsus4", ChordPalette.withEnding("G7", "sus4"))
        assertEquals("C/E", ChordPalette.withBass("C", "Em"))
        assertEquals("C/G", ChordPalette.withBass("C/E", "G"))
        assertTrue(ChordPro.isChord(ChordPalette.withBass("Bb", "F")))
    }

    @Test
    fun theKeySheetNamesEachKeysNumeralsAndSignature() {
        assertEquals(listOf("I", "ii", "iii", "IV", "V", "vi", "vii°"), ChordPalette.numerals("G"))
        assertEquals(listOf("i", "ii°", "III", "iv", "v", "V", "VI", "VII"), ChordPalette.numerals("Em"))
        assertTrue(ChordPalette.numerals("H").isEmpty())
        val major = mapOf("C" to 0, "Db" to -5, "D" to 2, "Eb" to -3, "E" to 4, "F" to -1, "F#" to 6, "G" to 1, "Ab" to -4, "A" to 3, "Bb" to -2, "B" to 5)
        major.forEach { (key, sig) -> assertEquals(key, sig, ChordPalette.signature(key)) }
        val minor = mapOf("Am" to 0, "Em" to 1, "Dm" to -1, "C#m" to 4, "Ebm" to -6, "G#m" to 5, "Bbm" to -5, "Fm" to -4)
        minor.forEach { (key, sig) -> assertEquals(key, sig, ChordPalette.signature(key)) }
        assertEquals("B♭", ChordPalette.display("Bb"))
        assertEquals("F♯m", ChordPalette.display("F#m"))
        assertEquals("E♭m", ChordPalette.display("Ebm"))
        assertEquals("C", ChordPalette.display("C"))
        assertEquals("Bm", ChordPalette.display("Bm"))
    }
}
