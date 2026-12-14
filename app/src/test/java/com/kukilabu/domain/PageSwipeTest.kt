package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PageSwipeTest {

    private val width = 1000f
    private val fling = 2000f

    @Test
    fun withNeighboursOnBothSidesThePageFollowsTheFingerExactly() {
        assertEquals(-120f, PageSwipe.follow(0f, -120f, canPrev = true, canNext = true, width = width), 0f)
        assertEquals(300f, PageSwipe.follow(250f, 50f, canPrev = true, canNext = true, width = width), 0f)
    }

    @Test
    fun towardsAMissingHymnThePageStretchesAndStops() {
        // The last hymn: a drag to the left moves the page 0.3 × as far…
        assertEquals(-30f, PageSwipe.follow(0f, -100f, canPrev = true, canNext = false, width = width), 0.001f)
        // …and never past 12% of the width.
        assertEquals(-120f, PageSwipe.follow(-110f, -500f, canPrev = true, canNext = false, width = width), 0.001f)
        // The first hymn, to the right, the same.
        assertEquals(120f, PageSwipe.follow(0f, 900f, canPrev = false, canNext = true, width = width), 0.001f)
    }

    @Test
    fun backTowardsTheMiddleAStretchedPageFollowsInFull() {
        assertEquals(-40f, PageSwipe.follow(-100f, 60f, canPrev = true, canNext = false, width = width), 0.001f)
    }

    @Test
    fun aLongDragTurnsThePageAShortOneSpringsBack() {
        assertEquals(1, PageSwipe.settle(-400f, 0f, canPrev = true, canNext = true, width = width, flingSpeed = fling))
        assertEquals(-1, PageSwipe.settle(400f, 0f, canPrev = true, canNext = true, width = width, flingSpeed = fling))
        assertEquals(0, PageSwipe.settle(-200f, 0f, canPrev = true, canNext = true, width = width, flingSpeed = fling))
    }

    @Test
    fun aFlingTurnsThePageOnlyInTheDirectionDragged() {
        assertEquals(1, PageSwipe.settle(-80f, -2500f, canPrev = true, canNext = true, width = width, flingSpeed = fling))
        // Dragged left, then flicked back right: stays.
        assertEquals(0, PageSwipe.settle(-80f, 2500f, canPrev = true, canNext = true, width = width, flingSpeed = fling))
    }

    @Test
    fun noPageTurnsTowardsAMissingHymn() {
        assertEquals(0, PageSwipe.settle(-120f, -5000f, canPrev = true, canNext = false, width = width, flingSpeed = fling))
        assertEquals(0, PageSwipe.settle(120f, 5000f, canPrev = false, canNext = true, width = width, flingSpeed = fling))
    }

    @Test
    fun noOffsetNoTurn() {
        assertEquals(0, PageSwipe.settle(0f, -5000f, canPrev = true, canNext = true, width = width, flingSpeed = fling))
    }
}
