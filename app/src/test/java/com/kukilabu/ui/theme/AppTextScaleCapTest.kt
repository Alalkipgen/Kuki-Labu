package com.kukilabu.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * App text size on top of the phone's font size stops at twice the
 * standard size: the factor is lowered so the two together stay within
 * 200 %, never below 100 %, and sizes below 100 % always apply.
 */
class AppTextScaleCapTest {

    @Test
    fun fullSizeWhileTheProductStaysWithinTwice() {
        assertEquals(1.3f, cappedAppTextScale(1f, 1.3f), DELTA)
        assertEquals(1.3f, cappedAppTextScale(1.5f, 1.3f), DELTA)
        assertEquals(1.15f, cappedAppTextScale(1.3f, 1.15f), DELTA)
    }

    @Test
    fun loweredSoTheProductIsTwice() {
        assertEquals(2f / 1.8f, cappedAppTextScale(1.8f, 1.3f), DELTA)
        assertEquals(2f, 1.8f * cappedAppTextScale(1.8f, 1.3f), DELTA)
        assertEquals(2f, 1.75f * cappedAppTextScale(1.75f, 1.15f), DELTA)
    }

    @Test
    fun noGrowthAtThePhonesLargestSizeOrAbove() {
        assertEquals(1f, cappedAppTextScale(2f, 1.3f), DELTA)
        assertEquals(1f, cappedAppTextScale(2.2f, 1.15f), DELTA)
    }

    @Test
    fun smallerAndStandardSizesAlwaysApply() {
        assertEquals(0.9f, cappedAppTextScale(2f, 0.9f), DELTA)
        assertEquals(0.9f, cappedAppTextScale(1f, 0.9f), DELTA)
        assertEquals(0.8f, cappedAppTextScale(2f, 0.8f), DELTA)
        assertEquals(1f, cappedAppTextScale(2f, 1f), DELTA)
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
