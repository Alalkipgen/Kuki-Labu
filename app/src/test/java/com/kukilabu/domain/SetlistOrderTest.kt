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
}
