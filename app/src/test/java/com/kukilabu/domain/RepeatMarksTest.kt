package com.kukilabu.domain

import com.kukilabu.domain.RepeatMarks.GroupPart
import com.kukilabu.domain.RepeatMarks.Piece.Repeat
import com.kukilabu.domain.RepeatMarks.Piece.Words
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The repeat-mark grammar of D-199, the same cases as tool/test_repeat_rule.py. */
class RepeatMarksTest {

    @Test
    fun aLineWithoutMarksIsOnePieceOfWords() {
        val line = RepeatMarks.parse("Vo Pathen chungnung pen")
        assertEquals(listOf(Words("Vo Pathen chungnung pen")), line.pieces)
        assertFalse(line.hasMarks)
        assertEquals("Vo Pathen chungnung pen", RepeatMarks.strip("Vo Pathen chungnung pen"))
    }

    @Test
    fun marksMidLineAndAtTheEnd() {
        val line = RepeatMarks.parse("Hossana (3) Chungnung pen'a (2)")
        assertEquals(listOf(Words("Hossana"), Repeat(3), Words(" Chungnung pen'a"), Repeat(2)), line.pieces)
        assertTrue(line.hasMarks)
        assertEquals("Hossana Chungnung pen'a", RepeatMarks.strip("Hossana (3) Chungnung pen'a (2)"))
    }

    @Test
    fun punctuationMayFollowAMark() {
        assertEquals(listOf(Words("Pathen Amen"), Repeat(2), Words(".")), RepeatMarks.parse("Pathen Amen (2).").pieces)
        assertEquals("Pathen Amen.", RepeatMarks.strip("Pathen Amen (2)."))
        assertEquals("Hosanna, samin", RepeatMarks.strip("Hosanna (6), samin"))
    }

    @Test
    fun groupStartAndEnd() {
        val first = RepeatMarks.parse("{Hiche Pathen nipha hi,")
        assertTrue(first.opensGroup)
        assertNull(first.groupTimes)
        assertEquals(listOf(Words("Hiche Pathen nipha hi,")), first.pieces)
        val last = RepeatMarks.parse("Van tonsot ol kihetna.} (2)")
        assertFalse(last.opensGroup)
        assertEquals(2, last.groupTimes)
        assertEquals(listOf(Words("Van tonsot ol kihetna.")), last.pieces)
        assertEquals("Van tonsot ol kihetna.", RepeatMarks.strip("Van tonsot ol kihetna.} (2)"))
        assertEquals("Hiche Pathen nipha hi,", RepeatMarks.strip("{Hiche Pathen nipha hi,"))
    }

    @Test
    fun aMarkInsideTheLastLineOfAGroup() {
        val line = RepeatMarks.parse("Pathen Amen (2).} (3)")
        assertEquals(listOf(Words("Pathen Amen"), Repeat(2), Words(".")), line.pieces)
        assertEquals(3, line.groupTimes)
    }

    @Test
    fun whatIsNotAMarkStaysText() {
        for (text in listOf("Pathen (1)", "Pathen (10)", "Pathen(2)", "Pathen (2)a", "{ Pathen", "Pathen }(2)", "(Refrain) Pathen")) {
            val line = RepeatMarks.parse(text)
            assertFalse(text, line.hasMarks)
            assertEquals(text, listOf(Words(text)), line.pieces)
        }
    }

    @Test
    fun groupsOfAStanza() {
        val stanza = listOf("Vo Pathen", "{Hiche Pathen nipha hi,", "kahin vah choije,", "Van tonsot ol kihetna.} (2)", "Amen")
        assertEquals(listOf((1..3) to 2), RepeatMarks.groups(stanza))
        // An end with no start yet (a validator warning) marks its own line.
        assertEquals(listOf((1..1) to 3), RepeatMarks.groups(listOf("Vo Pathen", "Amen.} (3)")))
        assertEquals(emptyList<Pair<IntRange, Int>>(), RepeatMarks.groups(listOf("Hossana (3)")))
    }

    @Test
    fun eachLineKnowsItsPartInAGroup() {
        val stanza = listOf("Vo Pathen", "{Hiche Pathen nipha hi,", "a ban", "Van tonsot ol kihetna.} (2)", "Amen.} (3)")
        assertEquals(
            listOf(GroupPart.NONE, GroupPart.START, GroupPart.MIDDLE, GroupPart.END, GroupPart.ALONE),
            RepeatMarks.groupParts(stanza),
        )
        assertEquals(listOf(GroupPart.NONE), RepeatMarks.groupParts(listOf("Hossana (3) Chungnung")))
    }

    @Test
    fun talkBackSaysTheMarksInWords() {
        fun spoken(line: String) = RepeatMarks.spoken(line, { "repeat $it times" }, "repeat starts") { "repeat ends, $it times" }
        assertEquals("Hossana, repeat 3 times, Chungnung pen'a, repeat 2 times", spoken("Hossana (3) Chungnung pen'a (2)"))
        assertEquals("Pathen Amen, repeat 2 times.", spoken("Pathen Amen (2)."))
        assertEquals("repeat starts, Hiche Pathen nipha hi,", spoken("{Hiche Pathen nipha hi,"))
        assertEquals("Van tonsot ol kihetna., repeat ends, 2 times", spoken("Van tonsot ol kihetna.} (2)"))
        assertEquals("Vo Pathen chungnung pen", spoken("Vo Pathen chungnung pen"))
    }
}
