package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetlistRunTest {
    private val first = EntryKey("book", 1)
    private val middle = EntryKey("book", 2)
    private val last = EntryKey("book", 3)
    private val entries = listOf(first, middle, last)

    @Test
    fun emptySetlist_isNotNavigable() {
        val state = SetlistRun.state(emptyList(), first)

        assertEquals(-1, state.position)
        assertEquals(0, state.total)
        assertNull(state.current)
        assertNull(state.previous)
        assertNull(state.next)
    }

    @Test
    fun oneItemSetlist_isTerminal() {
        val state = SetlistRun.state(listOf(first), first)

        assertEquals(0, state.position)
        assertEquals(1, state.total)
        assertEquals(first, state.current)
        assertNull(state.previous)
        assertNull(state.next)
        assertFalse(state.hasPrevious)
        assertFalse(state.hasNext)
    }

    @Test
    fun firstItem_hasNext_butNoPrevious() {
        val state = SetlistRun.state(entries, first)

        assertEquals(0, state.position)
        assertEquals(3, state.total)
        assertNull(state.previous)
        assertEquals(first, state.current)
        assertEquals(middle, state.next)
        assertFalse(state.hasPrevious)
        assertTrue(state.hasNext)
    }

    @Test
    fun middleItem_hasBothNeighbours() {
        val state = SetlistRun.state(entries, middle)

        assertEquals(1, state.position)
        assertEquals(first, state.previous)
        assertEquals(middle, state.current)
        assertEquals(last, state.next)
        assertTrue(state.hasPrevious)
        assertTrue(state.hasNext)
    }

    @Test
    fun lastItem_hasPrevious_butNoNext() {
        val state = SetlistRun.state(entries, last)

        assertEquals(2, state.position)
        assertEquals(middle, state.previous)
        assertEquals(last, state.current)
        assertNull(state.next)
        assertTrue(state.hasPrevious)
        assertFalse(state.hasNext)
    }

    @Test
    fun missingItem_isNotNavigable() {
        val state = SetlistRun.state(entries, EntryKey("other-book", 9))

        assertEquals(-1, state.position)
        assertEquals(3, state.total)
        assertNull(state.current)
        assertNull(state.previous)
        assertNull(state.next)
    }
}
