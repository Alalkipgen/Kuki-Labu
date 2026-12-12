package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetlistShareTest {

    @Test
    fun roundTripKeepsNameAndOrder() {
        val keys = listOf(EntryKey("houbungla", 145), EntryKey("ladeilhen", 3), EntryKey("houbungla", 12))
        val decoded = SetlistShare.decode(SetlistShare.encode("Sunday morning", keys))
        assertEquals("Sunday morning" to keys, decoded)
    }

    @Test
    fun malformedTextIsNotASetlist() {
        assertNull(SetlistShare.decode("not json at all"))
        assertNull(SetlistShare.decode("{}"))
        assertNull(SetlistShare.decode("""{"name":"  ","entries":[]}"""))
    }

    @Test
    fun badEntriesAreDroppedAndDuplicatesCollapse() {
        val decoded = SetlistShare.decode(
            """{"name":"X","entries":[
                {"book":"houbungla","number":5},
                {"book":"","number":9},
                {"book":"houbungla","number":0},
                {"book":"houbungla","number":5}
            ]}""",
        )
        assertEquals("X" to listOf(EntryKey("houbungla", 5)), decoded)
    }

    // Setlist input bounds (converted from review finding F5).

    @Test
    fun hugePasteIsRejectedBeforeParsing() {
        val entries = (1..50_000).joinToString(",") { """{"book":"houbungla","number":$it}""" }
        val text = """{"name":"Big","entries":[$entries]}"""
        val started = System.nanoTime()
        assertEquals(SetlistShare.Decoded.TooLarge, SetlistShare.parse(text))
        val millis = (System.nanoTime() - started) / 1_000_000
        assertTrue("size check took $millis ms", millis < 50)
        assertNull(SetlistShare.decode(text))
    }

    @Test
    fun moreThanMaxEntriesIsTooLarge_exactlyMaxIsAccepted() {
        fun text(n: Int) = """{"name":"S","entries":[""" +
            (1..n).joinToString(",") { """{"book":"b","number":$it}""" } + "]}"
        assertTrue(text(SetlistShare.MAX_ENTRIES + 1).length <= SetlistShare.MAX_TEXT_CHARS)
        assertEquals(SetlistShare.Decoded.TooLarge, SetlistShare.parse(text(SetlistShare.MAX_ENTRIES + 1)))
        val ok = SetlistShare.parse(text(SetlistShare.MAX_ENTRIES))
        assertTrue(ok is SetlistShare.Decoded.Ok)
        assertEquals(SetlistShare.MAX_ENTRIES, (ok as SetlistShare.Decoded.Ok).keys.size)
    }

    @Test
    fun longNamesAreCut_blankNamesAreNotASetlist() {
        val long = SetlistShare.parse("""{"name":"  ${"x".repeat(10_000)}  ","entries":[]}""")
        assertEquals(SetlistShare.MAX_NAME_CHARS, (long as SetlistShare.Decoded.Ok).name.length)
        assertEquals(SetlistShare.Decoded.NotASetlist, SetlistShare.parse("""{"name":"   ","entries":[]}"""))
        assertEquals(SetlistShare.Decoded.NotASetlist, SetlistShare.parse("not json"))
        assertEquals("Sunday", SetlistShare.boundedName("  Sunday  "))
    }
}

