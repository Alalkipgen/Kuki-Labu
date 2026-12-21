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

    @Test
    fun wordsOwnTheChordsInsideThemAndAtTheLineEnd() {
        val words = ChordSheet.words("Vo Pathen  chungnung")
        assertEquals(listOf("Vo", "Pathen", "chungnung"), words.map { it.text })
        assertEquals(listOf(0, 3, 11), words.map { it.at })
        // A word's span runs up to the next word; the last one past the end.
        assertEquals(3 until 11, words[1].span)
        assertEquals(11 until 21, words[2].span)
        val line = ChordPro.parse("Vo Pa[G]then chungnung[Em]")!!
        assertEquals("G", ChordSheet.chordOver(line, words[1]))
        assertEquals("Em", ChordSheet.chordOver(line, words[2]))
        assertNull(ChordSheet.chordOver(line, words[0]))
        assertTrue(ChordSheet.words("").isEmpty())
    }

    @Test
    fun withChordPutsOneChordAtTheWordsStartOrTakesItOff() {
        val chorded = ChordSheet.withChord(ChordSheet.blank(verses, chorus), 0, 0, ChordSheet.words(verses[0][0])[2], "Eb")
        assertEquals("Vo Pathen [Eb]chungnung pen", ChordSheet.lineText(chorded.verses[0][0]))
        // Another chord on the same word replaces it, mid-word ones too.
        val line = ChordPro.parse("Vo Pathen chung[G]nung pen")!!
        val one = ChordPro.Hymn(listOf(listOf(line)), null)
        val word = ChordSheet.words(line.text)[2]
        assertEquals("Vo Pathen [Eb7]chungnung pen", ChordSheet.lineText(ChordSheet.withChord(one, 0, 0, word, "Eb7").verses[0][0]))
        assertEquals("Vo Pathen chungnung pen", ChordSheet.lineText(ChordSheet.withChord(one, 0, 0, word, null).verses[0][0]))
        // The chorus is verse −1; other lines are untouched.
        val sung = ChordSheet.withChord(ChordSheet.blank(verses, chorus), -1, 1, ChordSheet.words(chorus[1])[0], "Bb")
        assertEquals("[Bb]Pathen.", ChordSheet.lineText(sung.chorus!![1]))
        assertFalse(ChordSheet.hasChords(sung.copy(chorus = null)))
    }

    @Test
    fun aSharedFileIsNamedByNumberAndTitle() {
        assertEquals("2 Eisem'a eihuhhing pau.cho", ChordSheet.fileName(2, "Eisem'a eihuhhing pau!"))
        assertEquals("7 Pathen le.cho", ChordSheet.fileName(7, "Pathen / le?"))
        assertEquals("9.cho", ChordSheet.fileName(9, "?!"))
        assertTrue(ChordSheet.fileName(1, "a".repeat(100)).length <= 2 + 48 + 4)
    }

    @Test
    fun aSheetSavedBeforeSchemaTwoMovesOntoTheNewMarks() {
        // Saved when the book printed "(3 vei)", "te(3)" and "}2"; the data now writes " (n)" (D-199, D-200).
        val old = """
            {key: G}

            {start_of_verse: 1}
            [G]Hossana (3 vei) [D]Chungnung pen'a[G]
            {Hiche [C]Pathen te(3) hi,
            Van tonsot ol [D]kihetna.}2
            {end_of_verse}
        """.trimIndent()
        val now = listOf(listOf("Hossana (3) Chungnung pen'a", "{Hiche Pathen te (3) hi,", "Van tonsot ol kihetna.} (2)"))
        val read = ChordSheet.read(old, now, null)!!
        assertEquals("G", read.key)
        val lines = read.chords.verses[0]
        assertEquals(now[0], lines.map { it.text })
        assertEquals("[G]Hossana (3) [D]Chungnung pen'a[G]", ChordSheet.lineText(lines[0]))
        assertEquals("{Hiche [C]Pathen te (3) hi,", ChordSheet.lineText(lines[1]))
        assertEquals("Van tonsot ol [D]kihetna.} (2)", ChordSheet.lineText(lines[2]))
        // Other words are still refused.
        assertNull(ChordSheet.read(old.replace("kihetna", "kihet"), now, null))
        assertNull(ChordSheet.read(old, listOf(listOf("Hossana (3) Chungnung pen'a.", now[0][1], now[0][2])), null))
    }

    @Test
    fun repeatMarksAreNotWords() {
        val words = ChordSheet.words("Hossana (3) Chungnung pen'a (2).")
        assertEquals(listOf("Hossana", "Chungnung", "pen'a"), words.map { it.text })
        // A chord after the mark still belongs to the word before it.
        assertTrue(9 in words[0].span)
        assertEquals("Hossana (3) Chungnung pen'a (2).".length, words[2].span.last)
        // Group braces are not part of a word, and a chord goes after the "{".
        val group = ChordSheet.words("{Hiche kihetna.} (2)")
        assertEquals(listOf("Hiche", "kihetna."), group.map { it.text })
        assertEquals(1, group[0].at)
        assertEquals(listOf(0, 7), group.map { it.span.first })
        val hymn = ChordSheet.blank(listOf(listOf("{Hiche kihetna.} (2)")), null)
        val placed = ChordSheet.withChord(hymn, 0, 0, group[0], "G").verses[0][0]
        assertEquals("{[G]Hiche kihetna.} (2)", ChordSheet.lineText(placed))
        // A lone brace or mark is never a word.
        assertEquals(listOf("Amen"), ChordSheet.words("{ Amen } (2)").map { it.text })
    }

    @Test
    fun aBareTimesMarkMovesOntoTheNewMark() {
        // "Amen x2" and "Amen 2x" were written before schema 2; the data now writes "Amen (2)" (D-199).
        val now = listOf(listOf("Pathen Amen (2)"))
        for (old in listOf("[G]Pathen [D]Amen x2", "[G]Pathen [D]Amen 2x", "[G]Pathen [D]Amen (x2)")) {
            val sheet = "{start_of_verse: 1}\n$old\n{end_of_verse}"
            val line = ChordSheet.read(sheet, now, null)!!.chords.verses[0][0]
            assertEquals(old, "[G]Pathen [D]Amen (2)", ChordSheet.lineText(line))
        }
    }

    @Test
    fun aSheetWhoseWordsChangedIsOutOfDate() {
        val verses = listOf(listOf("Pathen Amen (2)"))
        assertFalse(ChordSheet.outOfDate(null, verses, null))
        assertFalse(ChordSheet.outOfDate("{start_of_verse: 1}\n[G]Pathen Amen x2\n{end_of_verse}", verses, null))
        // A word changed in a hymn update: the editor asks before new chords replace the sheet (D-201).
        assertTrue(ChordSheet.outOfDate("{start_of_verse: 1}\n[G]Pathen Amena x2\n{end_of_verse}", verses, null))
        assertTrue(ChordSheet.outOfDate("{start_of_verse: 1}\n[G]Pathen Amen\n{end_of_verse}", verses + listOf(verses[0]), null))
    }
}
