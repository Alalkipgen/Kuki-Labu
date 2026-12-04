package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
