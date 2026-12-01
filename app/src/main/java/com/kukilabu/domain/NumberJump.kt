package com.kukilabu.domain

/** Parsed "go to hymn" input: an optional book code and a hymn number. */
data class JumpTarget(val bookCode: String?, val number: Int)

/**
 * Parses number-jump input (docs/PLAN.md §5.1, after the Zaideih pattern):
 * "145", "HB 145", "Houbungla 145". Returns null for anything else.
 */
object NumberJump {
    private val pattern = Regex("""^\s*(?:([A-Za-z]{1,12})\s+)?(\d{1,4})\s*$""")

    fun parse(raw: String): JumpTarget? {
        val m = pattern.matchEntire(raw) ?: return null
        val number = m.groupValues[2].toIntOrNull() ?: return null
        if (number <= 0) return null
        val code = m.groupValues[1].ifEmpty { null }?.lowercase()
        return JumpTarget(code, number)
    }
}
