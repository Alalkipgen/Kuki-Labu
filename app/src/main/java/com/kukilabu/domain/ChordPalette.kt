package com.kukilabu.domain

/**
 * The chords offered when a reader writes chords over a hymn: the chords
 * of its key, spelt as the key spells them (B♭ major: Bb Cm Dm Eb F Gm
 * Adim), and the endings and bass notes to add to one.
 */
object ChordPalette {

    /** Endings the palette adds to a chord's root: G → G7, Gm7, Gmaj7, Gsus4, Gadd9. */
    val endings = listOf("7", "m7", "maj7", "sus4", "add9")

    private const val LETTERS = "CDEFGAB"
    private val NATURAL = intArrayOf(0, 2, 4, 5, 7, 9, 11)
    private val MAJOR_STEPS = intArrayOf(0, 2, 4, 5, 7, 9, 11)
    private val MINOR_STEPS = intArrayOf(0, 2, 3, 5, 7, 8, 10)
    private val MAJOR_KINDS = listOf("", "m", "m", "", "", "m", "dim")
    private val MINOR_KINDS = listOf("m", "dim", "", "m", "m", "", "")
    private val ROOT = Regex("""^([A-G])([#b]?)""")

    /** The seven notes of [key]'s scale, from its tonic; null for a key of another shape. */
    fun scale(key: String): List<String>? {
        if (!ChordPro.isKey(key)) return null
        val minor = key.endsWith("m")
        val letter = LETTERS.indexOf(key[0])
        val tonic = (NATURAL[letter] + accidental(key.getOrNull(1)) + 12) % 12
        val steps = if (minor) MINOR_STEPS else MAJOR_STEPS
        return (0 until 7).map { degree ->
            val l = (letter + degree) % 7
            val want = (tonic + steps[degree]) % 12
            when ((want - NATURAL[l] + 12) % 12) {
                0 -> LETTERS[l].toString()
                1 -> LETTERS[l] + "#"
                11 -> LETTERS[l] + "b"
                // A double sharp or flat (D# major's F##): the plain enharmonic note.
                else -> enharmonic(want, flats = key.getOrNull(1) == 'b' || key[0] == 'F')
            }
        }
    }

    /**
     * The chords of [key]: I ii iii IV V vi vii° in a major key; in a minor
     * one i ii° III iv v, then V — the major chord on the fifth that
     * hymns in a minor key lean on (B in E minor) — and VI VII.
     */
    fun inKey(key: String): List<String> {
        val notes = scale(key) ?: return emptyList()
        if (!key.endsWith("m")) return notes.zip(MAJOR_KINDS) { note, kind -> note + kind }
        val chords = notes.zip(MINOR_KINDS) { note, kind -> note + kind }
        return chords.take(5) + notes[4] + chords.drop(5)
    }

    /** The Roman numerals of [inKey]'s chords, in the same order. */
    fun numerals(key: String): List<String> = when {
        !ChordPro.isKey(key) -> emptyList()
        key.endsWith("m") -> listOf("i", "ii°", "III", "iv", "v", "V", "VI", "VII")
        else -> listOf("I", "ii", "iii", "IV", "V", "vi", "vii°")
    }

    /** The chord a key starts from, its I or i: "G" for G, "Em" for E minor; null for a key of another shape. */
    fun tonic(key: String): String? = inKey(key).firstOrNull()

    /** [key]'s signature: how many sharps (more than 0) or flats (less than 0) its scale has. */
    fun signature(key: String): Int {
        val notes = scale(key) ?: return 0
        val sharps = notes.count { it.endsWith("#") }
        return if (sharps > 0) sharps else -notes.count { it.length > 1 && it.endsWith("b") }
    }

    /** A key or chord name as printed: "Bb" → "B♭", "F#m" → "F♯m". */
    fun display(name: String): String =
        name.replace('#', '♯').let { if (it.length > 1 && it[1] == 'b') it[0] + "♭" + it.substring(2) else it }

    /** The root of [chord] ("Ebmaj7" → "Eb", "D/F#" → "D"); null when it has none. */
    fun root(chord: String): String? = ROOT.find(chord)?.value

    /** [chord] with [ending] in place of its own: ("Eb", "7") → "Eb7", ("Cm", "maj7") → "Cmaj7". */
    fun withEnding(chord: String, ending: String): String? = root(chord)?.let { it + ending }

    /** [chord] over [bass]: ("C", "E") → "C/E"; a bass already there is replaced. */
    fun withBass(chord: String, bass: String): String = chord.substringBefore('/') + "/" + (root(bass) ?: bass)

    private fun accidental(c: Char?): Int = when (c) {
        '#' -> 1
        'b' -> -1
        else -> 0
    }

    private fun enharmonic(pc: Int, flats: Boolean): String {
        val sharps = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
        val flatNames = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")
        return (if (flats) flatNames else sharps)[pc]
    }
}
