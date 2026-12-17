package com.kukilabu.data.sync

import com.kukilabu.data.sync.DriveAppFolder.DriveException
import com.kukilabu.domain.SyncFile
import com.kukilabu.domain.SyncMerge
import java.io.IOException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * One Drive sync (see docs/DECISIONS.md): read the phone's rows and the
 * Drive file, merge them with the base (`domain/SyncMerge`), write what
 * changes to the phone, upload when Drive's copy differs, and keep the
 * result as the next base. Drive has no conditional write, so the file is
 * listed again just before uploading and the sync starts over when
 * another phone wrote meanwhile; it also starts over when the reader
 * changed something mid-sync.
 */
class DriveSync(
    private val phone: Phone,
    private val store: SyncAccountStore,
    private val bases: SyncBaseStore,
    private val access: DriveAccess,
    private val folderFor: (token: suspend () -> String) -> SyncFolder = { DriveAppFolder(it) },
    private val clock: () -> Long = System::currentTimeMillis,
) {
    /** The phone's rows as the sync file holds them (`data/SyncRows`). */
    interface Phone {
        suspend fun read(): SyncFile.Contents

        /** False when the rows changed since [read]: nothing more is written. */
        suspend fun write(read: SyncFile.Contents, changes: SyncMerge.PhoneChanges): Boolean
    }

    sealed interface Outcome {
        data object Synced : Outcome
        data object NotSignedIn : Outcome

        /** No connection, Drive busy, or the rows kept changing: try again later. */
        data object Retry : Outcome

        /** Stopped until the reader acts, or a later sync finds it fixed. */
        data class Stopped(val problem: SyncProblem) : Outcome
    }

    private val lock = Mutex()

    /** Whether the phone changed anything since its last sync (always, when it never synced). */
    suspend fun phoneChanged(): Boolean {
        val account = store.current().account ?: return false
        val base = bases.read(account.permissionId)?.contents ?: return true
        return SyncMerge.merge(base, phone.read(), base, clock()).upload
    }

    suspend fun run(): Outcome = lock.withLock {
        val state = store.current()
        val account = state.account ?: return Outcome.NotSignedIn
        val outcome = withDrive(account) { folder -> syncWith(folder, account, state) }
        if (outcome is Outcome.Stopped && outcome.problem != SyncProblem.DELETED_ELSEWHERE) {
            store.stopped(account.permissionId, outcome.problem)
        }
        outcome
    }

    /**
     * Deletes the cloud copy: the Drive file becomes a deleted marker, so
     * the reader's other phones stop instead of writing it back; then this
     * phone signs out and gives up the access. The phone keeps its rows.
     */
    suspend fun deleteCloudCopy(): Outcome = lock.withLock {
        val account = store.current().account ?: return Outcome.NotSignedIn
        val outcome = withDrive(account) { folder ->
            val listing = folder.syncFiles()
            val marker = SyncFile.encode(SyncFile.wiped(serverNow(listing)))
            val first = listing.files.firstOrNull()
            if (first == null) folder.create(marker) else folder.overwrite(first.id, marker)
            listing.files.drop(1).forEach { folder.delete(it.id) }
            Outcome.Synced
        }
        if (outcome == Outcome.Synced) {
            bases.clear(account.permissionId)
            store.signedOut()
            try {
                access.revoke(account.email)
            } catch (e: SignInException) {
                // Signed out all the same; the reader can remove the access in their Google account.
            } catch (e: IOException) {
                // As above.
            }
        }
        outcome
    }

    private suspend fun withDrive(account: SyncAccount, block: suspend (SyncFolder) -> Outcome): Outcome {
        val token = DriveToken(access, account.email)
        val folder = folderFor(token::get)
        return try {
            try {
                block(folder)
            } catch (e: DriveException.Unauthorized) {
                // Likely an expired token Google still had cached: once more with a fresh one.
                token.renew()
                block(folder)
            }
        } catch (e: DriveException.Unauthorized) {
            Outcome.Stopped(SyncProblem.RECONNECT)
        } catch (e: DriveException.StorageFull) {
            Outcome.Stopped(SyncProblem.STORAGE_FULL)
        } catch (e: DriveException.RateLimited) {
            Outcome.Retry
        } catch (e: DriveException.NotFound) {
            Outcome.Retry // Deleted between listing and reading: the next try lists again.
        } catch (e: DriveException.TooLarge) {
            Outcome.Stopped(SyncProblem.FAILED)
        } catch (e: DriveException.Failed) {
            if (e.code >= 500) Outcome.Retry else Outcome.Stopped(SyncProblem.FAILED)
        } catch (e: SignInException) {
            when (e) {
                is SignInException.Offline -> Outcome.Retry
                is SignInException.Reconnect, is SignInException.NoDriveAccess -> Outcome.Stopped(SyncProblem.RECONNECT)
                else -> Outcome.Stopped(SyncProblem.FAILED)
            }
        } catch (e: IOException) {
            Outcome.Retry
        }
    }

    private suspend fun syncWith(folder: SyncFolder, account: SyncAccount, state: SyncAccountState): Outcome {
        val id = account.permissionId
        repeat(MAX_ROUNDS) {
            val listing = folder.syncFiles()
            val now = serverNow(listing)
            val files = listing.files
            val saved = bases.read(id)
            val first = files.firstOrNull()

            var drive: SyncFile.Contents? = null
            var unreadable = false
            if (files.size == 1 && saved != null && saved.fileId == first?.id && saved.version == first.version) {
                drive = saved.contents // Unchanged since this phone's last sync.
            } else {
                for (file in files) {
                    when (val decoded = SyncFile.parse(folder.read(file.id))) {
                        is SyncFile.Decoded.Ok -> drive = drive?.let {
                            // Two phones made a file at once: put them together, the oldest first.
                            SyncMerge.merge(null, decoded.contents, it, now).merged
                        } ?: decoded.contents
                        SyncFile.Decoded.TooNew -> return Outcome.Stopped(SyncProblem.UPDATE_APP)
                        else -> unreadable = true // Not ours to keep: overwritten below.
                    }
                }
            }
            if (drive?.isWiped == true) {
                if (!state.fresh) {
                    bases.clear(id)
                    store.signedOut(SyncProblem.DELETED_ELSEWHERE)
                    return Outcome.Stopped(SyncProblem.DELETED_ELSEWHERE)
                }
                drive = null // The reader signed in again after deleting it: start the cloud copy over.
            }

            val rows = phone.read()
            val base = when (state.start) {
                SyncStart.USUAL -> saved?.contents
                SyncStart.MERGE -> null
                SyncStart.REPLACE -> rows
            }
            val result = SyncMerge.merge(base, rows, drive, now)
            if (!phone.write(rows, result.phone)) return@repeat

            val info = if (first != null && files.size == 1 && !result.upload && !unreadable) {
                first
            } else {
                if (folder.syncFiles().files != files) return@repeat // Another phone wrote meanwhile.
                val text = SyncFile.encode(result.merged)
                val written = if (first == null) folder.create(text) else folder.overwrite(first.id, text)
                files.drop(1).forEach { folder.delete(it.id) }
                written
            }
            bases.save(id, SyncBaseStore.Base(info.id, info.version, result.merged))
            // The phone's own clock, not Drive's: "Synced 5 min ago" and the 15-minute
            // staleness check on opening the app both compare it with the phone's clock.
            store.synced(id, clock())
            return Outcome.Synced
        }
        return Outcome.Retry
    }

    /** Drive's clock when it listed, else the phone's: a phone set to the wrong time still stamps right. */
    private fun serverNow(listing: DriveAppFolder.Listing): Long = listing.serverTime ?: clock()

    private companion object {
        const val MAX_ROUNDS = 3
    }
}
