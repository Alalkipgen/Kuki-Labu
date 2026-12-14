package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoScrollMathTest {
    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("0:30", AutoScrollMath.formatDuration(30))
        assertEquals("1:05", AutoScrollMath.formatDuration(65))
        assertEquals("2:30", AutoScrollMath.formatDuration(150))
        assertEquals("10:00", AutoScrollMath.formatDuration(600))
    }

    @Test
    fun clampsDurationBounds() {
        assertEquals(AutoScrollMath.MIN_DURATION_SEC, AutoScrollMath.clampDurationSec(5))
        assertEquals(AutoScrollMath.MAX_DURATION_SEC, AutoScrollMath.clampDurationSec(9999))
        assertEquals(180, AutoScrollMath.clampDurationSec(180))
    }

    @Test
    fun computesPixelsPerSecondWithMultiplier() {
        val base = AutoScrollMath.pixelsPerSecond(1500f, 150, 1.0f)
        assertEquals(10f, base, 0.001f)

        val faster = AutoScrollMath.pixelsPerSecond(1500f, 150, 1.5f)
        assertEquals(15f, faster, 0.001f)

        assertEquals(0f, AutoScrollMath.pixelsPerSecond(0f, 150, 1.0f), 0.001f)
    }

    @Test
    fun roundTripsPerSongDurations() {
        val input = linkedMapOf(
            AutoScrollMath.songKey("houbungla", 1) to 120,
            AutoScrollMath.songKey("ladeilhen", 42) to 210,
        )
        val encoded = AutoScrollMath.serializePerSongDurations(input)
        val decoded = AutoScrollMath.parsePerSongDurations(encoded)
        assertEquals(input, decoded)
    }

    @Test
    fun ignoresMalformedPerSongLines() {
        val decoded = AutoScrollMath.parsePerSongDurations("badline\nhoubungla:5=90\n=100\nhoubungla:6=abc")
        assertEquals(1, decoded.size)
        assertTrue(decoded["houbungla:5"] == 90)
    }

    @Test
    fun remainingTimeFollowsProgress() {
        assertEquals(150, AutoScrollMath.remainingSec(150, 0f))
        assertEquals(75, AutoScrollMath.remainingSec(150, 0.5f))
        assertEquals(1, AutoScrollMath.remainingSec(150, 0.999f))
        assertEquals(0, AutoScrollMath.remainingSec(150, 1f))
        assertEquals(30, AutoScrollMath.remainingSec(10, 0f)) // clamped to the minimum duration
    }

    @Test
    fun snapsDraggedDurationsToTenSecondSteps() {
        assertEquals(160, AutoScrollMath.snapDurationSec(157))
        assertEquals(150, AutoScrollMath.snapDurationSec(154))
        assertEquals(160, AutoScrollMath.snapDurationSec(155))
        assertEquals(30, AutoScrollMath.snapDurationSec(12)) // never under the minimum
        assertEquals(600, AutoScrollMath.snapDurationSec(640)) // nor over the maximum
    }

    @Test
    fun resettingOneHymnKeepsTheOthers() {
        val saved = mapOf("houbungla:2" to 90, "houbungla:5" to 200)
        val rest = AutoScrollMath.withoutSong(saved, AutoScrollMath.songKey("houbungla", 2))
        assertEquals(mapOf("houbungla:5" to 200), rest)
        assertEquals(saved, AutoScrollMath.withoutSong(saved, "ladeilhen:2"))
    }

    @Test
    fun reducedMotionHoldsBackUntilAJumpIsOwed() {
        val jump = 180f
        assertEquals(0f, AutoScrollMath.reducedMotionJump(0f, jump), 0f)
        assertEquals(0f, AutoScrollMath.reducedMotionJump(179.9f, jump), 0f)
        // Everything owed goes at once, so the page still ends on time.
        assertEquals(180f, AutoScrollMath.reducedMotionJump(180f, jump), 0f)
        assertEquals(203.5f, AutoScrollMath.reducedMotionJump(203.5f, jump), 0f)
    }

    @Test
    fun setlistAdvanceWaitsOneScreenAtTheRunsPace() {
        // 1,800 px of page at 60 px/s: half a minute for the last screen.
        assertEquals(30, AutoScrollMath.setlistAdvanceHoldSec(1_800f, 60f))
        // Never under 5 s, never over 2 minutes, and 5 s with no pace yet.
        assertEquals(5, AutoScrollMath.setlistAdvanceHoldSec(1_800f, 900f))
        assertEquals(120, AutoScrollMath.setlistAdvanceHoldSec(1_800f, 1f))
        assertEquals(5, AutoScrollMath.setlistAdvanceHoldSec(1_800f, 0f))
    }
}
