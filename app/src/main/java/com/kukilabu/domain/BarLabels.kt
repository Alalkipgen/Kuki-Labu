package com.kukilabu.domain

/**
 * Which names a bar draws when the text is large: every full name if
 * they fit, else the selected one in full and the rest short, else all
 * short (the bar scrolls sideways if even those do not fit).
 */
object BarLabels {
    fun choose(
        full: List<String>,
        short: List<String>,
        selectedIndex: Int,
        fits: (List<String>) -> Boolean,
    ): List<String> {
        require(full.size == short.size) { "full and short names differ in count" }
        if (fits(full)) return full
        val mixed = full.mapIndexed { i, name -> if (i == selectedIndex) name else short[i] }
        return if (fits(mixed)) mixed else short
    }
}
