package com.kukilabu.domain

/**
 * Repeat marks in a lyric line (hymn data schema 2, D-199, docs/DATA.md
 * "Repeat marks"). The text keeps the printed book's marks, written one
 * way only: " (n)", n from 2 to 9, after the words sung n times; and a
 * group of lines sung n times, whose first line starts with "{" and whose
 * last line ends with "} (n)". The reader draws the marks as ×n badges,
 * search and lists leave them out, copied and shared text keeps them as
 * written. The same grammar as tool/repeat_rule.py. Pure Kotlin.
 */
object RepeatMarks {

    /** A run of a line: words as written, or the mark after words sung [Repeat.times] times. */
    sealed interface Piece {
        data class Words(val text: String) : Piece
        data class Repeat(val times: Int) : Piece
    }

    /**
     * One line read: its [pieces] in order, whether it opens a group
     * ("{" first), and [groupTimes] when it closes one ("} (n)" last).
     */
    data class Line(val pieces: List<Piece>, val opensGroup: Boolean, val groupTimes: Int?) {
        val hasMarks: Boolean get() = opensGroup || groupTimes != null || pieces.any { it is Piece.Repeat }
    }

    private val MARK = Regex(""" \(([2-9])\)(?=[ .,;:!?]|$)""")
    private val GROUP_START = Regex("""^\{(?=\S)""")
    private val GROUP_END = Regex("""(?<=\S)\} \(([2-9])\)$""")
    private val SPACES = Regex(" {2,}")

    /** [line] cut into words and marks; a line with no marks is one Words piece. */
    fun parse(line: String): Line {
        val end = GROUP_END.find(line)
        var body = if (end != null) line.substring(0, end.range.first) else line
        val opens = GROUP_START.containsMatchIn(body)
        if (opens) body = body.substring(1)
        val pieces = mutableListOf<Piece>()
        var at = 0
        for (m in MARK.findAll(body)) {
            if (m.range.first > at) pieces += Piece.Words(body.substring(at, m.range.first))
            pieces += Piece.Repeat(m.groupValues[1].toInt())
            at = m.range.last + 1
        }
        if (at < body.length) pieces += Piece.Words(body.substring(at))
        return Line(pieces, opens, end?.groupValues?.get(1)?.toInt())
    }

    /** The words of [line] without its marks: what search indexes and lists show. */
    fun strip(line: String): String =
        parse(line).pieces.filterIsInstance<Piece.Words>().joinToString("") { it.text }.replace(SPACES, " ").trim()

    /**
     * Where the group marks of [lines] (one stanza) sit: for each line
     * that closes a group, the index of the line that opened it and the
     * times, as ranges first..last to n. A close with no open yet (the
     * validator's warning) spans that line alone.
     */
    fun groups(lines: List<String>): List<Pair<IntRange, Int>> {
        val out = mutableListOf<Pair<IntRange, Int>>()
        var openAt: Int? = null
        lines.forEachIndexed { i, text ->
            val line = parse(text)
            if (line.opensGroup) openAt = i
            line.groupTimes?.let { n ->
                out += ((openAt ?: i)..i) to n
                openAt = null
            }
        }
        return out
    }
}
