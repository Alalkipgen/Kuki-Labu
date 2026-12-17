package com.kukilabu.domain

/**
 * A reader's own chords for one hymn, kept on the phone as a ChordPro
 * document (docs/DECISIONS.md): the key, then each verse and the chorus
 * between start and end markers, one line per lyric line with its chords
 * in brackets. Lines without chords are the plain lyric. The same text
 * is what a shared .cho file holds, and the book itself never changes.
 *
 * ```
 * {key: Bb}
 *
 * {start_of_verse: 1}
 * [Bb]Vo Pathen [Eb]chungnung pen
 * kahinvah choije,
 * {end_of_verse}
 * ```
 */
object ChordSheet {

    /** A document read back: its key (if it names one) and the chords line for line. */
    data class Parsed(val key: String?, val chords: ChordPro.Hymn)

    private val DOH = Regex("""\bDo[hd]\s+is\s+([A-Ga-g])(?:\s*([♭♯#]|b(?![a-z])))?""")
    private val DIRECTIVE = Regex("""^\{\s*([A-Za-z_]+)\s*(?::\s*(.*?))?\s*\}$""")

    /** The key a sol-fa line names, "Doh is B♭. sₗ" → "Bb"; null when it names none. */
    fun keyFromSolfa(solfa: String?): String? {
        val m = DOH.find(solfa ?: return null) ?: return null
        val accidental = when (m.groupValues[2]) {
            "♭", "b" -> "b"
            "♯", "#" -> "#"
            else -> ""
        }
        return m.groupValues[1].uppercase() + accidental
    }

    /** A hymn with no chords yet: every line its lyric, no marks. */
    fun blank(verses: List<List<String>>, chorus: List<String>?): ChordPro.Hymn = ChordPro.Hymn(
        verses = verses.map { stanza -> stanza.map { ChordPro.Line(it, emptyList()) } },
        chorus = chorus?.map { ChordPro.Line(it, emptyList()) },
    )

    /** True when any line of [chords] carries a chord. */
    fun hasChords(chords: ChordPro.Hymn): Boolean =
        (chords.verses.flatten() + chords.chorus.orEmpty()).any { it.marks.isNotEmpty() }

    /** One line back in ChordPro form, its chords in brackets where they stand. */
    fun lineText(line: ChordPro.Line): String {
        val out = StringBuilder()
        var at = 0
        for (mark in line.marks.sortedBy { it.index }) {
            out.append(line.text, at, mark.index).append('[').append(mark.chord).append(']')
            at = mark.index
        }
        return out.append(line.text, at, line.text.length).toString()
    }

    /** [chords] (and [key], and [title] for a shared file) as a ChordPro document. */
    fun write(key: String?, chords: ChordPro.Hymn, title: String? = null): String = buildString {
        title?.let { append("{title: ").append(it).append("}\n") }
        key?.let { append("{key: ").append(it).append("}\n") }
        chords.verses.forEachIndexed { i, stanza ->
            append("\n{start_of_verse: ").append(i + 1).append("}\n")
            stanza.forEach { append(lineText(it)).append('\n') }
            append("{end_of_verse}\n")
        }
        chords.chorus?.let { stanza ->
            append("\n{start_of_chorus}\n")
            stanza.forEach { append(lineText(it)).append('\n') }
            append("{end_of_chorus}\n")
        }
    }

    /**
     * Reads a document back against the hymn's [verses] and [chorus]: its
     * verses in order and its chorus must strip to exactly those lines.
     * Null when they don't (another hymn's chords, or edited words), so
     * chords never land over the wrong syllables. Other directives
     * (title, comments) are skipped; a key of the wrong shape is dropped.
     */
    fun read(text: String, verses: List<List<String>>, chorus: List<String>?): Parsed? {
        var key: String? = null
        val readVerses = mutableListOf<List<ChordPro.Line>>()
        var readChorus: List<ChordPro.Line>? = null
        var section: MutableList<ChordPro.Line>? = null
        var inChorus = false
        for (raw in text.lines()) {
            val line = raw.trimEnd('\r')
            val directive = DIRECTIVE.matchEntire(line.trim())
            if (directive != null) {
                val value = directive.groupValues[2]
                when (directive.groupValues[1].lowercase()) {
                    "key" -> key = value.takeIf { ChordPro.isKey(it) }
                    "start_of_verse", "sov" -> { section = mutableListOf(); inChorus = false }
                    "start_of_chorus", "soc" -> { section = mutableListOf(); inChorus = true }
                    "end_of_verse", "eov", "end_of_chorus", "eoc" -> {
                        val done = section ?: return null
                        if (inChorus) readChorus = done else readVerses += done
                        section = null
                    }
                }
                continue
            }
            if (section == null) {
                if (line.isBlank()) continue else return null
            }
            section.add(ChordPro.parse(line) ?: return null)
        }
        if (section != null) return null
        if (readVerses.size != verses.size || (readChorus != null) != (chorus != null)) return null
        val fits = readVerses.zip(verses).all { (read, lyrics) -> read.map { it.text } == lyrics } &&
            (chorus == null || readChorus!!.map { it.text } == chorus)
        return if (fits) Parsed(key, ChordPro.Hymn(readVerses, readChorus)) else null
    }

    /** A word of a lyric line for the editor: its text, where it starts, and the span its chord may sit in. */
    data class Word(val text: String, val at: Int, val span: IntRange)

    private val WORD = Regex("""\S+""")

    /**
     * The words of [text] in order. A word's span runs to the next word, so
     * a chord inside it (from an imported sheet) or after the line's last
     * letter ("Amen[Em]") belongs to it.
     */
    fun words(text: String): List<Word> {
        val found = WORD.findAll(text).toList()
        return found.mapIndexed { i, m ->
            val from = if (i == 0) 0 else m.range.first
            val until = if (i == found.lastIndex) text.length + 1 else found[i + 1].range.first
            Word(m.value, m.range.first, from until until)
        }
    }

    /** The chord over [word] in [line] ("G", or "G D" for two), or null. */
    fun chordOver(line: ChordPro.Line, word: Word): String? =
        line.marks.filter { it.index in word.span }.takeIf { it.isNotEmpty() }?.joinToString(" ") { it.chord }

    /**
     * [chords] with [chord] over [word] of line [line] in verse [verse]
     * (the chorus when −1), in place of any chord inside that word; null
     * takes the word's chord off.
     */
    fun withChord(chords: ChordPro.Hymn, verse: Int, line: Int, word: Word, chord: String?): ChordPro.Hymn {
        fun edit(l: ChordPro.Line): ChordPro.Line {
            val kept = l.marks.filterNot { it.index in word.span }
            return l.copy(marks = if (chord == null) kept else (kept + ChordPro.Mark(word.at, chord)).sortedBy { it.index })
        }
        fun List<ChordPro.Line>.editLine() = mapIndexed { i, l -> if (i == line) edit(l) else l }
        return if (verse < 0) {
            chords.copy(chorus = chords.chorus?.editLine())
        } else {
            chords.copy(verses = chords.verses.mapIndexed { v, stanza -> if (v == verse) stanza.editLine() else stanza })
        }
    }

    /** A shared file's name: "2 Eisem'a eihuhhing.cho", the title cut to 48 characters and kept to safe ones. */
    fun fileName(number: Int, title: String): String {
        val safe = title.filter { it.isLetterOrDigit() || it == ' ' || it == '-' || it == '\'' }
            .replace(Regex(" +"), " ").trim().take(48).trim()
        return if (safe.isEmpty()) "$number.cho" else "$number $safe.cho"
    }
}
