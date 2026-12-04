package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.HymnSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EntryRowsTest {

    private fun summary(bookId: String, number: Int) =
        HymnSummary("t$number", bookId, number, "Title $number", "First line $number")

    @Test
    fun orderIsPreservedAndMissingKeysStayAsWithdrawnRows() {
        val keys = listOf(EntryKey("houbungla", 3), EntryKey("houbungla", 1), EntryKey("ladeilhen", 2))
        val rows = EntryRows.resolve(
            keys,
            mapOf(EntryKey("houbungla", 1) to summary("houbungla", 1)),
        )
        assertEquals(keys, rows.map { it.key })
        assertNull(rows[0].summary)
        assertEquals("Title 1", rows[1].summary?.title)
        assertNull(rows[2].summary)
    }

    @Test
    fun emptyKeysGiveEmptyRows() {
        assertEquals(emptyList<Any>(), EntryRows.resolve(emptyList(), emptyMap()))
    }
}
