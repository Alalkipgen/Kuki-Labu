package com.kukilabu.domain

import kotlin.math.roundToInt

/** Formatting and input rules of the Settings reading controls, kept pure for tests. */
object ReadingFormat {
    /**
     * A line height multiplier as one decimal with a dot ("1.3", "1.5",
     * "1.8"), whatever the device locale: the label reads as a ratio
     * next to the × sign, like the mockup.
     */
    fun lineSpacing(multiplier: Float): String {
        val tenths = (multiplier * 10f).roundToInt()
        return "${tenths / 10}.${tenths % 10}"
    }

    /** True while [input] can still become a size: digits only, at most two. */
    fun acceptsTextSizeInput(input: String): Boolean = input.length <= 2 && input.all { it in '0'..'9' }

    /** A typed text size, or null unless it is a whole number inside [range]. */
    fun parseTextSize(input: String, range: IntRange): Int? = input.trim().toIntOrNull()?.takeIf { it in range }
}
