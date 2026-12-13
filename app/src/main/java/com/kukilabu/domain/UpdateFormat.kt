package com.kukilabu.domain

import java.util.Locale

/**
 * Text for the App updates sheet (D-49): the "What's new" lines from a
 * release's notes, sizes in megabytes and the release date — kept
 * here, away from Compose, so they can be unit-tested.
 */
object UpdateFormat {

    /**
     * Up to [max] plain lines from release notes written in Markdown
     * (the top CHANGELOG section): headings, "Full Changelog" links and
     * blank lines are skipped; bullets, emphasis, code marks and link
     * targets are stripped ("- **Lyric card**: [8 colours](…)" →
     * "Lyric card: 8 colours").
     */
    fun whatsNew(notes: String, max: Int = 3): List<String> = notes.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") && !it.contains("Full Changelog", ignoreCase = true) }
        .map { clean(it) }
        .filter { it.isNotEmpty() }
        .take(max)
        .toList()

    private fun clean(line: String): String = line
        .replace(BULLET, "")
        .replace(LINK) { it.groupValues[1] }
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .trim()

    /** "6.8 MB" (one decimal; "0.1 MB" at the least for a non-empty file). */
    fun megabytes(bytes: Long): String = "${oneDecimal(bytes)} MB"

    /** "42% · 2.9 of 6.8 MB" — how much of [totalBytes] is down at [percent]. */
    fun progress(percent: Int, totalBytes: Long): Triple<Int, String, String> {
        val p = percent.coerceIn(0, 100)
        val done = totalBytes * p / 100
        return Triple(p, oneDecimal(done, allowZero = true), megabytes(totalBytes))
    }

    /** "10 Dec 2026" from GitHub's "2026-12-10T08:00:00Z", or null when it is missing or unreadable. */
    fun releaseDate(publishedAt: String?): String? {
        val match = DATE.find(publishedAt?.trim().orEmpty()) ?: return null
        val (year, month, day) = match.destructured
        val m = month.toInt()
        val d = day.toInt()
        if (m !in 1..12 || d !in 1..31) return null
        return "$d ${MONTHS[m - 1]} $year"
    }

    private fun oneDecimal(bytes: Long, allowZero: Boolean = false): String {
        val mb = bytes / (1024.0 * 1024.0)
        val shown = if (!allowZero && bytes > 0 && mb < 0.1) 0.1 else mb
        return String.format(Locale.ROOT, "%.1f", shown)
    }

    private val BULLET = Regex("""^([-*+•]|\d+[.)])\s+""")
    private val LINK = Regex("""\[([^\]]*)]\([^)]*\)""")
    private val DATE = Regex("""^(\d{4})-(\d{2})-(\d{2})""")
    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
}
