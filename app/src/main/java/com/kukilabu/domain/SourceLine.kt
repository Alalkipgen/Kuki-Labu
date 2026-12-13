package com.kukilabu.domain

/**
 * The source line under the lyrics. The data keeps where each text
 * came from in brackets ("Houbungla, hymn 2 (owner-provided JSON,
 * 2026-12-02)"); the page shows only the book and hymn.
 */
object SourceLine {

    /** [raw] without a trailing bracketed note; [raw] trimmed when nothing else is left. */
    fun display(raw: String): String {
        val shown = TRAILING_NOTE.replace(raw, "").trim()
        return shown.ifEmpty { raw.trim() }
    }

    private val TRAILING_NOTE = Regex("""\s*\([^()]*\)\s*$""")
}
