package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SetlistOrderTest {
    @Test fun firstEntryGetsPositionZero() {
        assertEquals(0, SetlistOrder.nextPosition(emptyList()))
    }

    @Test fun appendGoesAfterTheLastPosition() {
        assertEquals(3, SetlistOrder.nextPosition(listOf(0, 1, 2)))
    }

    @Test fun appendAfterGapsStillGoesLast() {
        assertEquals(6, SetlistOrder.nextPosition(listOf(0, 5)))
    }

    @Test fun resequenceClosesGapsPreservingOrder() {
        assertEquals(listOf(0, 1, 2), SetlistOrder.resequenced(3))
        assertEquals(emptyList<Int>(), SetlistOrder.resequenced(0))
    }

    @Test fun movedTakesTheItemOutAndPutsItBack() {
        assertEquals(listOf("b", "c", "a", "d"), SetlistOrder.moved(listOf("a", "b", "c", "d"), 0, 2))
        assertEquals(listOf("a", "d", "b", "c"), SetlistOrder.moved(listOf("a", "b", "c", "d"), 3, 1))
        // Out of range or no move: unchanged.
        assertEquals(listOf("a", "b"), SetlistOrder.moved(listOf("a", "b"), 0, 5))
        assertEquals(listOf("a", "b"), SetlistOrder.moved(listOf("a", "b"), 1, 1))
    }

    @Test fun reorderedKeepsEveryEntryExactlyOnce() {
        val current = listOf("a", "b", "c", "d")
        assertEquals(listOf("c", "a", "b", "d"), SetlistOrder.reordered(current, listOf("c", "a", "b", "d")))
        // A key removed meanwhile is dropped, one added meanwhile goes last.
        assertEquals(listOf("c", "a", "b", "d"), SetlistOrder.reordered(current, listOf("c", "x", "a", "b")))
        // Repeats count once.
        assertEquals(listOf("b", "a", "c", "d"), SetlistOrder.reordered(current, listOf("b", "b", "a")))
    }

    @Test fun restoredPutsTheItemBackWhereItWas() {
        assertEquals(listOf("a", "b", "c"), SetlistOrder.restored(listOf("a", "c"), "b", 1))
        assertEquals(listOf("b", "a", "c"), SetlistOrder.restored(listOf("a", "c"), "b", 0))
    }

    @Test fun restoredClampsAnIndexPastTheEnd() {
        assertEquals(listOf("a", "b"), SetlistOrder.restored(listOf("a"), "b", 5))
        assertEquals(listOf("b", "a"), SetlistOrder.restored(listOf("a"), "b", -1))
    }

    @Test fun restoredNeverAddsADuplicate() {
        assertEquals(listOf("a", "b"), SetlistOrder.restored(listOf("a", "b"), "b", 0))
    }
}
