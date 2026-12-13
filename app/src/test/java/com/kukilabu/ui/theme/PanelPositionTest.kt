package com.kukilabu.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelPositionTest {

    @Test
    fun singleRowIsTheWholePanel() {
        assertEquals(PanelPosition.ONLY, PanelPosition.of(0, 1))
        assertTrue(PanelPosition.ONLY.roundsTop && PanelPosition.ONLY.roundsBottom)
    }

    @Test
    fun firstMiddleAndLastOfALongList() {
        assertEquals(PanelPosition.FIRST, PanelPosition.of(0, 517))
        assertEquals(PanelPosition.MIDDLE, PanelPosition.of(1, 517))
        assertEquals(PanelPosition.MIDDLE, PanelPosition.of(515, 517))
        assertEquals(PanelPosition.LAST, PanelPosition.of(516, 517))
    }

    @Test
    fun onlyTheEndsRoundTheirCorners() {
        assertTrue(PanelPosition.FIRST.roundsTop)
        assertFalse(PanelPosition.FIRST.roundsBottom)
        assertFalse(PanelPosition.MIDDLE.roundsTop || PanelPosition.MIDDLE.roundsBottom)
        assertTrue(PanelPosition.LAST.roundsBottom)
        assertFalse(PanelPosition.LAST.roundsTop)
    }

    @Test
    fun twoRowsAreFirstAndLast() {
        assertEquals(PanelPosition.FIRST, PanelPosition.of(0, 2))
        assertEquals(PanelPosition.LAST, PanelPosition.of(1, 2))
    }
}
