package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordSheetTest {

    private val verses = listOf(
        listOf("Vo Pathen chungnung pen", "kahinvah choije,"),
        listOf("Hingjing Pathen le imajouse", "bolthei,"),
    )
    private val chorus = listOf("Chagate genthei te(3) Pakai le", "Pathen.")

    private fun hymn(): ChordPro.Hymn = ChordPro.Hymn(
        verses = listOf(
            listOf(ChordPro.parse("[Bb]Vo Pathen [Eb]chungnung pen")!!, ChordPro.parse("[Bb]kahinvah [F]choije,")!!),
            listOf(ChordPro.Line("Hingjing Pathen le imajouse", emptyList()), ChordPro.Line("bolthei,", emptyList())),
        ),
        chorus = listOf(ChordPro.parse("[Bb]Chagate genthei te(3) [F]Pakai le")!!, ChordPro.Line("Pathen.", emptyList())),
    )

    @Test
    fun theKeyComesFromTheSolfaLine() {
        assertEquals("Bb", ChordSheet.keyFromSolfa("Doh is B♭. sₗ"))
        assertEquals("Ab", ChordSheet.keyFromSolfa("Doh is A♭ sₗ"))
        assertEquals("G", ChordSheet.keyFromSolfa("Doh is G.d"))
        assertEquals("C", ChordSheet.keyFromSolfa("Doh is C, s"))
        assertEquals("F#", ChordSheet.keyFromSolfa("Doh is F♯. m"))
        assertEquals("Eb", ChordSheet.keyFromSolfa("Doh is Eb. d"))
        assertEquals("G", ChordSheet.keyFromSolfa("G. Frane, Doh is G.d."))
        assertEquals("G", ChordSheet.keyFromSolfa("Doh is g. sₗ"))
        // "d" after the letter is the starting note, not a flat.
        assertEquals("D", ChordSheet.keyFromSolfa("Doh is D d"))
        assertNull(ChordSheet.keyFromSolfa("L.T. No. 70"))
        assertNull(ChordSheet.keyFromSolfa(null))
    }

    @Test
    fun aSheetReadsBackAsWritten() {
        val text = ChordSheet.write("Bb", hymn())
        assertTrue(text.startsWith("{key: Bb}\n"))
        assertTrue(text.contains("[Bb]Vo Pathen [Eb]chungnung pen\n"))
        // A line without chords is its plain lyric.
        assertTrue(text.contains("\nbolthei,\n"))
        assertEquals(ChordSheet.Parsed("Bb", hymn()), ChordSheet.read(text, verses, chorus))
        // The title in a shared file is skipped on the way back in.
        assertEquals(ChordSheet.Parsed(null, hymn()), ChordSheet.read(ChordSheet.write(null, hymn(), "Vo Pathen"), verses, chorus))
    }

    @Test
    fun aSheetThatDoesNotFitTheWordsIsRefused() {
        val text = ChordSheet.write("Bb", hymn())
        assertNull("edited words", ChordSheet.read(text.replace("bolthei,", "bolthei."), verses, chorus))
        assertNull("a verse short", ChordSheet.read(text, verses + listOf(listOf("Amen")), chorus))
        assertNull("no chorus in the hymn", ChordSheet.read(text, verses, null))
        assertNull("unclosed verse", ChordSheet.read(text.substringBeforeLast("{end_of_chorus}"), verses, chorus))
        assertNull("a broken chord", ChordSheet.read(text.replace("[Eb]", "[Verse]"), verses, chorus))
        assertNull("words outside a section", ChordSheet.read("Vo Pathen\n" + text, verses, chorus))
    }

    @Test
    fun shortDirectivesAndAWrongKeyAreTolerated() {
        val text = "{key: H}\r\n{sov}\r\n[Bb]Vo Pathen chungnung pen\r\nkahinvah choije,\r\n{eov}\r\n" +
            "{comment: second verse}\n{sov: 2}\nHingjing Pathen le imajouse\nbolthei,\n{eov}\n"
        val parsed = ChordSheet.read(text, verses, null)!!
        assertNull("H is not a key", parsed.key)
        assertEquals(listOf(ChordPro.Mark(0, "Bb")), parsed.chords.verses[0][0].marks)
    }

    @Test
    fun blankHymnHasNoChordsAndLineTextPutsThemBack() {
        val blank = ChordSheet.blank(verses, chorus)
        assertFalse(ChordSheet.hasChords(blank))
        assertTrue(ChordSheet.hasChords(hymn()))
        assertEquals(verses, blank.verses.map { s -> s.map { it.text } })
        assertEquals("Amen[Em]", ChordSheet.lineText(ChordPro.parse("Amen[Em]")!!))
        assertEquals("[G][D]Amen", ChordSheet.lineText(ChordPro.parse("[G][D]Amen")!!))
    }
}
