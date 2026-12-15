package com.kukilabu.domain

/**
 * The book bar's short names — HBL, LDL, LCM — drawn instead of the full
 * names when large text leaves no room for them (see docs/DESIGN.md).
 * Any other book is its title's first three letters.
 */
object BookShortName {
    private val known = listOf("houbung" to "HBL", "ladeilhen" to "LDL", "lachom" to "LCM")

    fun of(id: String, title: String): String {
        val lowerId = id.lowercase()
        val lowerTitle = title.lowercase()
        known.firstOrNull { (prefix, _) -> lowerId.startsWith(prefix) || lowerTitle.startsWith(prefix) }
            ?.let { return it.second }
        return title.trim().take(3).uppercase().ifEmpty { id.take(3).uppercase() }
    }
}
