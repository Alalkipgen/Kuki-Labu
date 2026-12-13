package com.kukilabu.domain

/**
 * The sol-fa line as the lyrics page shows it. The books write it many
 * ways ("Doh is E♭. m", "Doh is G.sₗ", "Doh is B♭, sₗ", "Doh is C m");
 * the chip shows the key and the starting note apart: "Doh is E♭ · m".
 * A line that is not a "Doh is" key ("L.T. No. 70", a verse
 * reference) is shown as written.
 */
object SolfaLine {

    /** The key ("E♭") and the starting note ("m"), or null when none is written. */
    data class Key(val key: String, val start: String?)

    fun parse(raw: String): Key? {
        val match = DOH.find(raw) ?: return null
        val letter = match.groupValues[1].uppercase()
        val accidental = when (match.groupValues[2]) {
            "b", "♭" -> "♭"
            "#", "♯" -> "♯"
            else -> ""
        }
        val start = match.groupValues[3].trim().trimEnd(*TRAILING).trim().ifEmpty { null }
        return Key(letter + accidental, start)
    }

    /** "Doh is E♭ · m", "Doh is G" (no starting note), or [raw] trimmed when it is not a key. */
    fun display(raw: String): String {
        val parsed = parse(raw) ?: return raw.trim()
        return if (parsed.start == null) "$PREFIX ${parsed.key}" else "$PREFIX ${parsed.key} · ${parsed.start}"
    }

    private const val PREFIX = "Doh is"

    // "Doh is", the key letter (one book writes it lower-case), an
    // optional flat or sharp (a "b" only when no letter follows it),
    // then whatever names the starting note.
    private val DOH = Regex("""Doh\s+is\s+([A-Ga-g])(♭|♯|#|b(?![A-Za-z]))?[\s.,:;]*(.*)$""")

    private val TRAILING = charArrayOf('.', ',', ';', ':', ' ')
}
