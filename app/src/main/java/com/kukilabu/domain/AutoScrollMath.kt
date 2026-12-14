package com.kukilabu.domain

/**
 * Pure-Kotlin calculations for Reader Custom-Time Auto-Scroll.
 * Zero Android dependencies so JVM unit tests verify all edge cases.
 */
object AutoScrollMath {
    const val MIN_DURATION_SEC = 30
    const val MAX_DURATION_SEC = 600
    const val DEFAULT_DURATION_SEC = 150 // 2:30
    const val DURATION_STEP_SEC = 10
    const val MAX_SAVED_SONGS = 200
    val DELAY_OPTIONS_SEC = listOf(0, 5, 10, 15)
    val SPEED_PRESETS = listOf(0.75f, 1.0f, 1.25f, 1.5f)

    /** With Remove animations on, auto-scroll moves this many lyric lines at a time (D-60). */
    const val REDUCED_MOTION_JUMP_LINES = 3

    /**
     * Reduced-motion auto-scroll: the distance owed so far is held back and
     * scrolled in one jump once it reaches [jumpPx] (about three lines), so
     * the page steps instead of gliding but still ends on time. Returns the
     * pixels to scroll now (0 or everything owed).
     */
    fun reducedMotionJump(owedPx: Float, jumpPx: Float): Float =
        if (owedPx > 0f && owedPx >= jumpPx) owedPx else 0f

    /** The shortest wait before setlist auto-advance opens the next hymn. */
    const val MIN_SETLIST_ADVANCE_SEC = 5
    const val MAX_SETLIST_ADVANCE_SEC = 120

    /**
     * Setlist auto-advance (D-62): when a run reaches the end, the last
     * screen of lyrics is still to be sung. Wait as long as one more screen
     * would take at the run's pace, at least [MIN_SETLIST_ADVANCE_SEC].
     */
    fun setlistAdvanceHoldSec(viewportPx: Float, pxPerSec: Float): Int {
        if (pxPerSec <= 0f || viewportPx <= 0f) return MIN_SETLIST_ADVANCE_SEC
        val sec = Math.round(viewportPx / pxPerSec)
        return sec.coerceIn(MIN_SETLIST_ADVANCE_SEC, MAX_SETLIST_ADVANCE_SEC)
    }

    fun clampDurationSec(seconds: Int): Int = seconds.coerceIn(MIN_DURATION_SEC, MAX_DURATION_SEC)

    fun clampDelaySec(seconds: Int): Int = seconds.coerceIn(0, 30)

    /** A dragged duration snapped to the nearest [DURATION_STEP_SEC] and kept in range (157 -> 160). */
    fun snapDurationSec(seconds: Int): Int {
        val step = DURATION_STEP_SEC
        val snapped = Math.floorDiv(seconds + step / 2, step) * step
        return clampDurationSec(snapped)
    }

    /**
     * Returns scroll speed in pixels per second given estimated total
     * scrollable pixels, target duration in seconds, and speed multiplier.
     */
    fun pixelsPerSecond(
        totalScrollablePx: Float,
        durationSec: Int,
        speedMultiplier: Float = 1.0f,
    ): Float {
        if (totalScrollablePx <= 0f) return 0f
        val safeDuration = clampDurationSec(durationSec).toFloat()
        val safeMultiplier = speedMultiplier.coerceIn(0.5f, 2.5f)
        return (totalScrollablePx / safeDuration) * safeMultiplier
    }

    /** Formats seconds as M:SS (e.g. 150 -> "2:30", 65 -> "1:05"). */
    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return "$mins:${secs.toString().padStart(2, '0')}"
    }

    /**
     * Seconds of auto-scroll left at [progress] (0..1 through the
     * page) for a run of [durationSec]; rounds up so "0:00" shows
     * only at the end.
     */
    fun remainingSec(durationSec: Int, progress: Float): Int {
        val left = clampDurationSec(durationSec) * (1f - progress.coerceIn(0f, 1f))
        return kotlin.math.ceil(left - 1e-3f).toInt().coerceAtLeast(0)
    }

    fun songKey(bookId: String, number: Int): String = "$bookId:$number"

    /** Parses newline-delimited `bookId:number=seconds` entries. */
    fun parsePerSongDurations(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, Int>()
        raw.lineSequence().forEach { line ->
            val idx = line.lastIndexOf('=')
            if (idx > 0 && idx < line.length - 1) {
                val key = line.substring(0, idx).trim()
                val sec = line.substring(idx + 1).trim().toIntOrNull()
                if (key.isNotEmpty() && sec != null) {
                    out[key] = clampDurationSec(sec)
                }
            }
        }
        return out
    }

    /** The per-song durations without [songKey]'s, which then follows the default again. */
    fun withoutSong(map: Map<String, Int>, songKey: String): Map<String, Int> = map.filterKeys { it != songKey }

    /** Serializes per-song durations, keeping the most recent [MAX_SAVED_SONGS] entries. */
    fun serializePerSongDurations(map: Map<String, Int>): String {
        val entries = map.entries.toList().takeLast(MAX_SAVED_SONGS)
        return entries.joinToString("\n") { (k, v) -> "$k=${clampDurationSec(v)}" }
    }
}
