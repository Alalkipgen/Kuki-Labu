package com.kukilabu.domain

/**
 * The Jump to sheet's A Letter tab (D-52): which letters a book's titles
 * start with, and where the first such title sits in the A–Z list.
 * Replaces the fast-scroll rail (D-41), which covered titles.
 */
object LetterJump {

    /** The letters offered on the grid, in order. */
    val ALPHABET: List<String> = ('A'..'Z').map { it.toString() }

    /** The first letter of a title, upper-cased; "#" when it has none. */
    fun letterOf(title: String): String =
        title.firstOrNull { it.isLetter() }?.uppercaseChar()?.toString() ?: "#"

    /** Every letter some title starts with. */
    fun lettersIn(titles: List<String>): Set<String> = titles.mapTo(HashSet()) { letterOf(it) }

    /**
     * Index of the first title starting with [letter] in [sortedTitles]
     * (the A–Z order of the Library), or -1 when none does.
     */
    fun firstIndexOf(letter: String, sortedTitles: List<String>): Int =
        sortedTitles.indexOfFirst { letterOf(it) == letter }
}
