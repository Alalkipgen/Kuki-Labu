package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordProTest {

    @Test
    fun parseTakesTheMarkersOutAndKeepsWhereTheyStood() {
        val line = ChordPro.parse("[G]Tonsot tonsot a [C]Pathen keima [D7]kaina,")
        assertNotNull(line)
        assertEquals("Tonsot tonsot a Pathen keima kaina,", line!!.text)
        assertEquals(
            listOf(ChordPro.Mark(0, "G"), ChordPro.Mark(16, "C"), ChordPro.Mark(29, "D7")),
            line.marks,
        )
        // A chord at the very end of the line sits after the last letter.
        assertEquals(listOf(ChordPro.Mark(4, "Em")), ChordPro.parse("Amen[Em]")!!.marks)
        // A line with no chords is just its text.
        assertEquals(ChordPro.Line("Amen", emptyList()), ChordPro.parse("Amen"))
    }

    @Test
    fun brokenOrNonChordBracketsAreRejected() {
        assertNull(ChordPro.parse("[G Tonsot"))
        assertNull(ChordPro.parse("Tonsot] a"))
        assertNull(ChordPro.parse("[Chorus]Tonsot"))
        assertNull(ChordPro.parse("[]Tonsot"))
    }

    @Test
    fun chordAndKeyShapes() {
        listOf("G", "Em", "D7", "Cmaj7", "Gsus4", "F#m", "Bb", "D/F#", "Cadd9", "Bdim", "Eaug", "Am7").forEach {
            assertTrue(it, ChordPro.isChord(it))
        }
        listOf("H", "g", "Gx", "G/", "G#m#").forEach { assertFalse(it, ChordPro.isChord(it)) }
        listOf("G", "Bb", "F#m", "Am").forEach { assertTrue(it, ChordPro.isKey(it)) }
        listOf("", "G7", "H", "Bbb").forEach { assertFalse(it, ChordPro.isKey(it)) }
    }

    @Test
    fun hymnChordsMustMatchTheLyricsLineForLine() {
        val verses = listOf(listOf("Tonsot tonsot", "a Pathen"))
        val chorus = listOf("Hallelujah")
        val ok = ChordPro.forHymn(verses, listOf(listOf("[G]Tonsot tonsot", "a [C]Pathen")), chorus, listOf("[D]Hallelujah"))
        assertNotNull(ok)
        assertEquals("C", ok!!.verses[0][1].marks.single().chord)
        assertEquals("D", ok.chorus!!.single().marks.single().chord)
        // Chorus chords are optional.
        assertNull(ChordPro.forHymn(verses, listOf(listOf("[G]Tonsot tonsot", "a Pathen")), chorus, null)!!.chorus)

        // No chords, a missing stanza or line, or a changed word: no chords at all.
        assertNull(ChordPro.forHymn(verses, null, chorus, null))
        assertNull(ChordPro.forHymn(verses, emptyList(), chorus, null))
        assertNull(ChordPro.forHymn(verses, listOf(listOf("[G]Tonsot tonsot")), chorus, null))
        assertNull(ChordPro.forHymn(verses, listOf(listOf("[G]Tonsot", "a Pathen")), chorus, null))
        assertNull(ChordPro.forHymn(verses, listOf(listOf("Tonsot tonsot", "a Pathen")), null, listOf("[D]Hallelujah")))
    }

    @Test
    fun wordsKeepEachChordOverItsSyllableAndNeverSplitAWord() {
        val p = { chord: String?, text: String -> ChordPro.Piece(chord, text) }
        assertEquals(
            listOf(listOf(p("G", "Tonsot ")), listOf(p(null, "a ")), listOf(p("C", "Pathen"))),
            ChordPro.words(ChordPro.parse("[G]Tonsot a [C]Pathen")!!),
        )
        // A chord mid-word keeps both halves in one word.
        assertEquals(
            listOf(listOf(p(null, "Tons"), p("G", "ot ")), listOf(p(null, "a"))),
            ChordPro.words(ChordPro.parse("Tons[G]ot a")!!),
        )
        // After the last letter, and two chords in one place.
        assertEquals(listOf(listOf(p(null, "Amen"), p("Em", ""))), ChordPro.words(ChordPro.parse("Amen[Em]")!!))
        assertEquals(listOf(listOf(p("G D", "Amen"))), ChordPro.words(ChordPro.parse("[G][D]Amen")!!))
        // Joined back, the pieces are the lyric line.
        val line = ChordPro.parse("[G]Tonsot  tonsot a [C]Pa[D7]then,")!!
        assertEquals(line.text, ChordPro.words(line).flatten().joinToString("") { it.text })
    }
}
