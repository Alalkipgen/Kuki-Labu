package com.kukilabu.domain

import com.kukilabu.domain.model.HymnEntry

/**
 * The plain-text form of a hymn for sharing and copying
 * (docs/PLAN.md, Phase 5): number, title, first verse. Pure so the
 * exact text is unit-tested; [fullHymn] formats the complete lyrics
 * (all verses + chorus) for Copy actions.
 */
object ShareText {

    fun hymn(entry: HymnEntry): String = buildString {
        append(entry.number).append(". ").append(entry.text.title)
        val firstVerse = entry.text.verses.firstOrNull().orEmpty()
        if (firstVerse.isNotEmpty()) {
            append("\n\n")
            firstVerse.forEachIndexed { i, line ->
                if (i > 0) append('\n')
                append(line)
            }
        }
    }

    /**
     * Full hymn lyrics: number + title followed by every verse and chorus
     * in reading order (chorus after verse 1, or after each verse when
     * `chorusAfterEachVerse` is true).
     */
    fun fullHymn(entry: HymnEntry, chorusLabel: String? = null): String = buildString {
        append(entry.number).append(". ").append(entry.text.title)
        val verses = entry.text.verses
        val chorus = entry.text.chorus?.takeIf { it.isNotEmpty() }
        verses.forEachIndexed { index, stanza ->
            if (stanza.isNotEmpty()) {
                append("\n\n").append(index + 1).append('\n')
                stanza.forEachIndexed { i, line ->
                    if (i > 0) append('\n')
                    append(line)
                }
            }
            if (chorus != null && (entry.text.chorusAfterEachVerse || index == 0)) {
                append("\n\n")
                if (!chorusLabel.isNullOrBlank()) append(chorusLabel).append('\n')
                chorus.forEachIndexed { i, line ->
                    if (i > 0) append('\n')
                    append(line)
                }
            }
        }
        if (verses.isEmpty() && chorus != null) {
            append("\n\n")
            if (!chorusLabel.isNullOrBlank()) append(chorusLabel).append('\n')
            chorus.forEachIndexed { i, line ->
                if (i > 0) append('\n')
                append(line)
            }
        }
    }

    /**
     * One section of a hymn — a verse or the chorus — for the
     * reader's long-press share: the same heading as [hymn] plus the
     * book title (a lone verse needs its context), the section's
     * label when the caller has one ("Verse 2", "Chorus", already
     * localized), then the section's lines verbatim.
     */
    fun section(entry: HymnEntry, bookTitle: String?, label: String?, lines: List<String>): String =
        buildString {
            append(entry.number).append(". ").append(entry.text.title)
            if (!bookTitle.isNullOrBlank()) append(" — ").append(bookTitle)
            if (!label.isNullOrBlank()) append("\n\n").append(label)
            if (lines.isNotEmpty()) {
                append("\n\n")
                lines.forEachIndexed { i, line ->
                    if (i > 0) append('\n')
                    append(line)
                }
            }
        }

    /** One shareable part of a hymn: verse [verse] (1-based), or the chorus when [verse] is null. */
    data class Section(val verse: Int?, val lines: List<String>)

    /**
     * The hymn's parts for the lyric card, in reading order and each
     * once: verse 1, the chorus, then verse 2, 3… Empty parts are left out.
     */
    fun sections(entry: HymnEntry): List<Section> = buildList {
        val chorus = entry.text.chorus?.takeIf { it.isNotEmpty() }
        entry.text.verses.forEachIndexed { index, stanza ->
            if (stanza.isNotEmpty()) add(Section(index + 1, stanza))
            if (index == 0 && chorus != null) add(Section(null, chorus))
        }
        if (entry.text.verses.isEmpty() && chorus != null) add(Section(null, chorus))
    }
}
