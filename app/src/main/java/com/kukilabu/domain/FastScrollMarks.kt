package com.kukilabu.domain

/**
 * Labels for the Library's fast-scroll rail (D-41): where each label
 * sits ([row], an index into the sorted rows) and what it says.
 */
data class RailMark(val row: Int, val text: String)

object FastScrollMarks {

    /** Books shorter than this get no rail (Lachom's 19 fit in two screens). */
    const val MIN_ROWS = 40

    /**
     * Number order: the first number, then every 100 for long books
     * (more than 300 hymns), every 50 for mid-size ones (more than 120),
     * every 10 below that. [numbers] must be ascending.
     */
    fun forNumbers(numbers: List<Int>): List<RailMark> {
        if (numbers.size < MIN_ROWS) return emptyList()
        val maxN = numbers.last()
        val step = when {
            maxN > 300 -> 100
            maxN > 120 -> 50
            else -> 10
        }
        val marks = mutableListOf(RailMark(0, numbers.first().toString()))
        var next = 0
        var v = step
        while (v <= maxN) {
            while (next < numbers.size && numbers[next] < v) next++
            if (next in 1 until numbers.size) marks += RailMark(next, v.toString())
            v += step
        }
        return marks
    }

    /** A–Z order: one mark where each initial letter starts. [titles] must be sorted. */
    fun forTitles(titles: List<String>): List<RailMark> {
        if (titles.size < MIN_ROWS) return emptyList()
        val marks = mutableListOf<RailMark>()
        var last: String? = null
        titles.forEachIndexed { i, t ->
            val l = letterOf(t)
            if (l != last) {
                marks += RailMark(i, l)
                last = l
            }
        }
        return marks
    }

    /** The first letter of a title, upper-cased; "#" when it has none. */
    fun letterOf(title: String): String =
        title.firstOrNull { it.isLetter() }?.uppercaseChar()?.toString() ?: "#"
}
