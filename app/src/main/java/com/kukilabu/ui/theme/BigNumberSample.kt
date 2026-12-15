package com.kukilabu.ui.theme

/**
 * SAMPLES ONLY (never merge): which proposal for the big numbers to
 * draw. A = as now, B = the nearest Material 3 display or headline size
 * for each, C = one new display size and the existing roles for the rest.
 */
object BigNumberSample {
    var variant: String = "A"
    val isA: Boolean get() = variant != "B" && variant != "C"
    fun <T> pick(a: T, b: T, c: T): T = when (variant) {
        "B" -> b
        "C" -> c
        else -> a
    }
}
