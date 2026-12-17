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
        // A minor key: i ii° III iv v VI VII.
        assertEquals(listOf("Em", "F#dim", "G", "Am", "Bm", "C", "D"), ChordPalette.inKey("Em"))
        assertEquals(listOf("Fm", "Gdim", "Ab", "Bbm", "Cm", "Db", "Eb"), ChordPalette.inKey("Fm"))
    }

    @Test
    fun everyOfferedChordIsOneTheReaderCanShow() {
        val keys = listOf("C", "G", "D", "A", "E", "B", "F#", "Db", "Ab", "Eb", "Bb", "F", "Am", "Em", "Dm", "Gm", "Cm", "F#m", "D#", "G#")
        for (key in keys) {
            val chords = ChordPalette.inKey(key)
            assertEquals(key, 7, chords.size)
            chords.forEach { assertTrue("$key: $it", ChordPro.isChord(it)) }
            ChordPalette.endings.forEach { e -> assertTrue("$key + $e", ChordPro.isChord(ChordPalette.withEnding(chords[0], e)!!)) }
        }
        // D# major would need F##; the plain enharmonic note stands in.
        assertEquals("G", ChordPalette.scale("D#")!![2])
        assertTrue(ChordPalette.inKey("H").isEmpty())
        assertNull(ChordPalette.scale("Bbb"))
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
}
