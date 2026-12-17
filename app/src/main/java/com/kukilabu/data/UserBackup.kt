package com.kukilabu.data

import com.kukilabu.data.prefs.SettingsStore
import com.kukilabu.domain.Backup

/**
 * A backup file of everything the reader made (domain/Backup): written
 * from the user database and the settings, and restored into them.
 */
class UserBackup(
    private val repository: HymnRepository,
    private val settingsStore: SettingsStore,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    /** The backup's text. */
    suspend fun write(): String {
        val rows = repository.backupRows(createdAt = clock())
        return Backup.encode(rows.copy(settings = Backup.settingsOf(settingsStore.backupValues())))
    }

    /** What restoring [text] did: what it added, or why it could not. */
    sealed interface Outcome {
        data class Done(val restored: Backup.Restored) : Outcome
        data object NotABackup : Outcome
        data object TooNew : Outcome
        data object TooLarge : Outcome
    }

    suspend fun restore(text: String): Outcome = when (val decoded = Backup.parse(text)) {
        Backup.Decoded.NotABackup -> Outcome.NotABackup
        Backup.Decoded.TooNew -> Outcome.TooNew
        Backup.Decoded.TooLarge -> Outcome.TooLarge
        is Backup.Decoded.Ok -> Outcome.Done(restore(decoded.contents))
    }

    /** Restores a file already read with [Backup.parse]: what it added. */
    suspend fun restore(contents: Backup.Contents): Backup.Restored {
        val restored = repository.restoreRows(contents)
        val settings = settingsStore.restoreBackupValues(Backup.settingValues(contents.settings))
        return restored.copy(settings = settings)
    }
}
