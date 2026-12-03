package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.EntryRow
import com.kukilabu.domain.model.HymnSummary

/**
 * Resolving user-data keys against the corpus (docs/PLAN.md, Phase 4
 * completion): the key order is the caller's (favourites sort by book
 * and number; history is most-recent first) and is preserved exactly;
 * a key with no summary is a withdrawn hymn, kept as a row with a null
 * summary so the UI can show it greyed instead of dropping it.
 */
object EntryRows {

    fun resolve(keys: List<EntryKey>, summariesByKey: Map<EntryKey, HymnSummary>): List<EntryRow> =
        keys.map { EntryRow(it, summariesByKey[it]) }
}
