package com.kukilabu.domain

/**
 * Display casing for hymn titles. The books print titles in capitals
 * ("EISEM'A EIHUHHING PAU CHU VAHCHOIJUN"); a list of 500 all-caps
 * titles is hard to scan, so the UI shows them in Title Case
 * ("Eisem'a Eihuhhing Pau Chu Vahchoijun"). Display only: the stored
 * title, search, sharing and the data files keep the printed form.
 */
object TitleCase {

    /**
     * Title-cases [raw] word by word: each whitespace word and each
     * hyphen part is lower-cased with its first letter capitalised, so
     * "I-LHAGAO" → "I-Lhagao", "TA!" → "Ta!", "(JESU)" → "(Jesu)".
     */
    fun of(raw: String): String =
        raw.trim().split(WHITESPACE).joinToString(" ") { word ->
            word.split('-').joinToString("-") { part ->
                val lower = part.lowercase()
                val i = lower.indexOfFirst { it.isLetter() }
                if (i < 0) lower else lower.substring(0, i) + lower[i].uppercaseChar() + lower.substring(i + 1)
            }
        }

    /**
     * The title as the UI shows it: all-caps titles become Title Case;
     * a title that already has lower-case letters was cased on purpose
     * by the data, so it is kept as it is.
     */
    fun display(raw: String): String =
        if (raw.any { it.isLowerCase() }) raw.trim() else of(raw)

    private val WHITESPACE = Regex("\\s+")
}
