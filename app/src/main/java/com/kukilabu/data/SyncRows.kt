package com.kukilabu.data

import com.kukilabu.data.prefs.SettingsStore
import com.kukilabu.data.sync.DriveSync
import com.kukilabu.domain.SyncFile
import com.kukilabu.domain.SyncMerge

/**
 * The phone's side of a Drive sync (domain/SyncMerge): its rows as the
 * sync file holds them — favourites, setlists and chords from the user
 * database, per-hymn auto-scroll times from the settings — and a merge's
 * changes written back.
 */
class SyncRows(
    private val repository: HymnRepository,
    private val settingsStore: SettingsStore,
) : DriveSync.Phone {
    override suspend fun read(): SyncFile.Contents =
        repository.syncRows().copy(autoScroll = settingsStore.syncAutoScroll())

    /**
     * Writes [changes] onto the rows [read] gave. False when the reader
     * changed something in between: the rest is not written, and the sync
     * starts again from a fresh [read], which then holds what was written.
     */
    override suspend fun write(read: SyncFile.Contents, changes: SyncMerge.PhoneChanges): Boolean {
        if (changes.isEmpty) return true
        return repository.applySyncChanges(read, changes) &&
            settingsStore.applySyncAutoScroll(read.autoScroll, changes)
    }
}
