package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey

/**
 * The navigation state for a setlist reader run. The list is already in
 * play order; this model only resolves the current entry and its neighbours.
 * It is pure so edit/reorder behaviour stays outside the reader UI.
 */
data class SetlistRunState(
    val position: Int,
    val total: Int,
    val previous: EntryKey?,
    val current: EntryKey?,
    val next: EntryKey?,
) {
    val hasPrevious: Boolean get() = previous != null
    val hasNext: Boolean get() = next != null
}

object SetlistRun {
    fun state(entries: List<EntryKey>, current: EntryKey): SetlistRunState {
        val position = entries.indexOf(current)
        if (position < 0) {
            return SetlistRunState(
                position = -1,
                total = entries.size,
                previous = null,
                current = null,
                next = null,
            )
        }
        return SetlistRunState(
            position = position,
            total = entries.size,
            previous = entries.getOrNull(position - 1),
            current = current,
            next = entries.getOrNull(position + 1),
        )
    }
}
