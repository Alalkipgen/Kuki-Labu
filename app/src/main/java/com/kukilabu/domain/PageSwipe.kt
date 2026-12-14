package com.kukilabu.domain

import kotlin.math.abs
import kotlin.math.sign

/**
 * The lyrics page's sideways swipe (see docs/DECISIONS.md): the page
 * follows the finger and the neighbouring hymn comes in beside it.
 * Offsets are in px, negative = dragged left, towards the next hymn.
 * Pure arithmetic, so it is unit-tested apart from the gesture code.
 */
object PageSwipe {
    /** Past this share of the page width a release turns the page. */
    const val COMMIT_FRACTION = 0.35f

    /** Towards a missing neighbour the page moves this share of the drag… */
    const val RESISTANCE = 0.3f

    /** …and never more than this share of the page width. */
    const val MAX_STRETCH = 0.12f

    /**
     * The page's new offset after the finger moves [delta] px from
     * [offset]. Towards a side with no hymn ([canPrev] for the right,
     * [canNext] for the left) it stretches like a rubber band instead.
     */
    fun follow(offset: Float, delta: Float, canPrev: Boolean, canNext: Boolean, width: Float): Float {
        val next = offset + delta
        val allowed = if (next < 0f) canNext else canPrev
        if (allowed || next == 0f) return next
        // Back towards 0 the page follows the finger in full; away from it, the stretch.
        val towardCentre = abs(next) < abs(offset)
        val stretched = if (towardCentre) next else offset + delta * RESISTANCE
        val limit = width * MAX_STRETCH
        return stretched.coerceIn(-limit, limit)
    }

    /**
     * Where a release goes: +1 the next hymn, -1 the previous one, 0
     * back to this one. A page turns past [COMMIT_FRACTION] of the
     * width, or on a fling ([velocity] px/s, at least [flingSpeed]) in
     * the direction it was dragged, and only towards a side that has a
     * hymn.
     */
    fun settle(
        offset: Float,
        velocity: Float,
        canPrev: Boolean,
        canNext: Boolean,
        width: Float,
        flingSpeed: Float,
    ): Int {
        if (offset == 0f || width <= 0f) return 0
        val far = abs(offset) >= width * COMMIT_FRACTION
        val flung = abs(velocity) >= flingSpeed && sign(velocity) == sign(offset)
        if (!far && !flung) return 0
        return if (offset < 0f) { if (canNext) 1 else 0 } else { if (canPrev) -1 else 0 }
    }
}
