package com.kukilabu.domain

/**
 * Guitar chords written into a lyric line the ChordPro way (D-64):
 * `[G]Tonsot tonsot a [C]Pathen` puts G over "Tonsot" and C over "Pathen".
 * The data keeps chords beside the lyrics (`chords` parallel to `verses`,
 * `chorusChords` to `chorus`), so the lyrics themselves never change and
 * search, sharing and lyric cards ignore chords entirely.
 */
object ChordPro {

    /** A chord placed over the character at [index] of the plain lyric line. */
    data class Mark(val index: Int, val chord: String)

    /** One line: the lyric text with the chord markers taken out, and the marks. */
    data class Line(val text: String, val marks: List<Mark>)

    /** Chords for a whole hymn, line for line with its verses and chorus. */
    data class Hymn(val verses: List<List<Line>>, val chorus: List<Line>?)

    private val CHORD = Regex("""^[A-G][#b]?(?:m|maj|min|dim|aug|sus|add)?\d*(?:(?:sus|add|maj)\d+)*(?:/[A-G][#b]?)?$""")
    private val KEY = Regex("""^[A-G][#b]?m?$""")

    /** G, Em, D7, Cmaj7, Gsus4, F#m, Bb, D/F#, Cadd9 … */
    fun isChord(token: String): Boolean = CHORD.matches(token)

    /** A song key: G, Bb, F#m … */
    fun isKey(key: String): Boolean = KEY.matches(key)

    /**
     * Splits a ChordPro line into its lyric and chord marks; null when a
     * bracket is unclosed or holds something that is not a chord.
     */
    fun parse(line: String): Line? {
        val text = StringBuilder()
        val marks = mutableListOf<Mark>()
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when (c) {
                '[' -> {
                    val close = line.indexOf(']', i + 1)
                    if (close < 0) return null
                    val chord = line.substring(i + 1, close)
                    if (!isChord(chord)) return null
                    marks += Mark(text.length, chord)
                    i = close + 1
                }
                ']' -> return null
                else -> {
                    text.append(c)
                    i++
                }
            }
        }
        return Line(text.toString(), marks)
    }

    /**
     * The hymn's chords when every chord line strips to exactly its lyric
     * line (same stanzas, same lines); otherwise null, and the reader shows
     * no Chords chip rather than chords over the wrong words.
     */
    fun forHymn(
        verses: List<List<String>>,
        chords: List<List<String>>?,
        chorus: List<String>?,
        chorusChords: List<String>?,
    ): Hymn? {
        if (chords == null || chords.size != verses.size) return null
        val verseLines = verses.zip(chords).map { (lyrics, chordLines) -> align(lyrics, chordLines) ?: return null }
        val chorusLines = when {
            chorusChords == null -> null
            chorus == null -> return null
            else -> align(chorus, chorusChords) ?: return null
        }
        return Hymn(verseLines, chorusLines)
    }

    /** A run of lyric text with the chord (if any) that starts over it. */
    data class Piece(val chord: String?, val text: String)

    /**
     * The line cut into words for drawing chords over it: each word is the
     * pieces between chord marks, and a word ends after its trailing
     * spaces, so a word whose chord falls mid-word ("Tons[G]ot") never
     * splits when the line wraps. Chords at the same place join with a
     * space; a chord after the last letter is an empty piece at the end.
     */
    fun words(line: Line): List<List<Piece>> {
        val chordsAt = line.marks.groupBy { it.index }.mapValues { (_, marks) -> marks.joinToString(" ") { it.chord } }
        val words = mutableListOf<List<Piece>>()
        var word = mutableListOf<Piece>()
        var chord: String? = null
        val text = StringBuilder()
        fun endPiece() {
            if (text.isNotEmpty() || chord != null) word += Piece(chord, text.toString())
            text.clear()
            chord = null
        }
        val n = line.text.length
        for (i in 0..n) {
            chordsAt[i]?.let {
                endPiece()
                chord = it
            }
            if (i == n) break
            val c = line.text[i]
            text.append(c)
            if (c == ' ' && (i + 1 == n || line.text[i + 1] != ' ')) {
                endPiece()
                words += word
                word = mutableListOf()
            }
        }
        endPiece()
        if (word.isNotEmpty()) words += word
        return words
    }

    private fun align(lyrics: List<String>, chordLines: List<String>): List<Line>? {
        if (lyrics.size != chordLines.size) return null
        return lyrics.zip(chordLines).map { (lyric, chordLine) ->
            parse(chordLine)?.takeIf { it.text == lyric } ?: return null
        }
    }
}
