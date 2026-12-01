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
}
