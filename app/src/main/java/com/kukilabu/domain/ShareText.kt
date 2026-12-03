package com.kukilabu.domain

import com.kukilabu.domain.model.HymnEntry

/**
 * The plain-text form of a hymn for sharing and copying
 * (docs/PLAN.md, Phase 5): number, title, first verse. Pure so the
 * exact text is unit-tested; the image-card form in §5.2 remains a
 * later decision.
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
}
