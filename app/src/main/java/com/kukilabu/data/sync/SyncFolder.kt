package com.kukilabu.data.sync

/** Where a sync keeps its file: [DriveAppFolder], or an in-memory stand-in in tests. */
interface SyncFolder {
    /** Every sync file, oldest first; more than one means two phones created it at once. */
    suspend fun syncFiles(): DriveAppFolder.Listing

    suspend fun read(id: String): String

    suspend fun create(text: String): DriveAppFolder.FileInfo

    suspend fun overwrite(id: String, text: String): DriveAppFolder.FileInfo

    /** Deletes the file; one already gone counts as deleted. */
    suspend fun delete(id: String)
}
