package com.kukilabu.domain

/**
 * How a row of filter chips fills its width (see docs/DECISIONS.md).
 *
 * The chips keep their text widths; only the spare room is shared out,
 * as equal side padding on every chip, so the row ends exactly where
 * the search bar and the cards end. All values are in the same unit
 * (dp or px).
 */
object ChipFit {

    /**
     * The side padding (each side of each chip) that makes [count] chips
     * with labels [textSum] wide, [gap] apart, fill [available]; or null
     * when even [minPadding] a side does not fit, and the row has to
     * scroll instead.
     */
    fun sidePadding(available: Float, textSum: Float, count: Int, gap: Float, minPadding: Float): Float? {
        if (count <= 0) return null
        val spare = available - textSum - gap * (count - 1)
        val padding = spare / (2 * count)
        return if (padding >= minPadding) padding else null
    }
}
