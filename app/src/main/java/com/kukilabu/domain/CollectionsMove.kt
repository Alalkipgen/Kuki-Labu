package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey

/**
 * Collections were folded into setlists (see docs/DECISIONS.md). Each
 * stored collection goes into the setlist with the same name (ignoring
 * case), created when there is none, and only the hymns that setlist does
 * not hold yet are added, in the collection's order. Running the move a
 * second time therefore adds nothing, so a move cut short by the process
 * dying is simply finished on the next start.
 */
object CollectionsMove {
    /** The id of the setlist named [name] among [setlists] (id to name), or null. */
    fun targetFor(name: String, setlists: List<Pair<Long, String>>): Long? {
        val wanted = SetlistShare.boundedName(name)
        return setlists.firstOrNull { (_, existing) -> existing.equals(wanted, ignoreCase = true) }?.first
    }

    /** The hymns of [incoming] that are not in [present], first occurrence only, in order. */
    fun entriesToAdd(present: List<EntryKey>, incoming: List<EntryKey>): List<EntryKey> {
        val have = present.toHashSet()
        return incoming.filter { have.add(it) }
    }
}
