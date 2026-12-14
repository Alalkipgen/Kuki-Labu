package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ChipFitTest {
    @Test
    fun sharesTheSpareRoomAsEqualSidePadding() {
        // 384 wide, labels 200, 3 gaps of 6 = 18: 166 spare over 8 sides.
        val padding = ChipFit.sidePadding(available = 384f, textSum = 200f, count = 4, gap = 6f, minPadding = 8f)
        assertEquals(20.75f, padding!!, 0.001f)
    }

    @Test
    fun theFilledRowIsExactlyTheAvailableWidth() {
        val padding = ChipFit.sidePadding(available = 332f, textSum = 231f, count = 4, gap = 6f, minPadding = 8f)
        assertNotNull(padding)
        assertEquals(332f, 231f + 2 * 4 * padding!! + 6f * 3, 0.001f)
    }

    @Test
    fun hasNoUpperCapSoTheRowNeverEndsShort() {
        val padding = ChipFit.sidePadding(available = 400f, textSum = 100f, count = 2, gap = 6f, minPadding = 8f)
        assertEquals(73.5f, padding!!, 0.001f)
    }

    @Test
    fun scrollsWhenEvenTheMinimumPaddingDoesNotFit() {
        assertNull(ChipFit.sidePadding(available = 300f, textSum = 250f, count = 4, gap = 6f, minPadding = 8f))
    }

    @Test
    fun exactlyTheMinimumStillFits() {
        // 64 (8 sides × 8) + 18 gaps + 218 labels = 300.
        assertEquals(8f, ChipFit.sidePadding(300f, 218f, 4, 6f, 8f)!!, 0.001f)
    }

    @Test
    fun noChipsNoPadding() {
        assertNull(ChipFit.sidePadding(available = 300f, textSum = 0f, count = 0, gap = 6f, minPadding = 8f))
    }
}
