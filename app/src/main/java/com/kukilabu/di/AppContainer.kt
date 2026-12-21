package com.kukilabu.di

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.kukilabu.data.HymnRepository
import com.kukilabu.data.SyncRows
import com.kukilabu.data.UserBackup
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.UserDb
import com.kukilabu.data.pack.BundledPack
import com.kukilabu.data.pack.CertBoundPackKey
import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.HymnPackMeta
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.pack.PackKeys
import com.kukilabu.data.prefs.AppIconStore
import com.kukilabu.data.prefs.SettingsStore
import com.kukilabu.data.sync.DriveSync
import com.kukilabu.data.sync.GoogleDriveAccess
import com.kukilabu.data.sync.SyncAccountStore
import com.kukilabu.data.sync.SyncBaseStore
import com.kukilabu.data.sync.SyncSignIn
import com.kukilabu.data.sync.SyncTriggers
import com.kukilabu.data.sync.WorkSyncScheduler
import com.kukilabu.data.update.AppUpdater
import com.kukilabu.data.update.DownloadedUpdate
import com.kukilabu.data.update.GitHubHttps
import com.kukilabu.data.update.HymnDataCheck
import com.kukilabu.data.update.HymnDataStore
import com.kukilabu.data.update.HymnDataUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException

private const val LOG_TAG = "KukiLabu"

/** Where the one-per-process startup import stands (see docs/DECISIONS.md). */
sealed interface StartupState {
    data object Importing : StartupState

    /** The import finished; [importError] is set when it failed (shown on About). */
    data class Ready(val importError: String?) : StartupState
}

/** Manual DI (see docs/DECISIONS.md): one container, constructor injection. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    // "ignoreUnknownFields" does not resolve against kotlinx-serialization
    // 1.10.0 (CI run #4); the property name in this version is
    // ignoreUnknownKeys.
    val json: Json = Json { ignoreUnknownKeys = true }

    val hymnDb: HymnDb = HymnDb.open(appContext)

    val userDb: UserDb = Room.databaseBuilder(appContext, UserDb::class.java, "user.db")
        .setDriver(BundledSQLiteDriver())
        .addMigrations(UserDb.MIGRATION_1_2, UserDb.MIGRATION_2_3, UserDb.MIGRATION_3_4, UserDb.MIGRATION_4_5,
            UserDb.MIGRATION_5_6)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

    /**
     * Process-lifetime scope for work that must not die with a screen: the
     * startup import runs here, so rotating or recreating the activity
     * mid-import neither cancels it nor starts a second one (see docs/DECISIONS.md).
     */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val startupStarted = AtomicBoolean(false)
    private val importLock = Mutex()
    private val _startup = MutableStateFlow<StartupState>(StartupState.Importing)

    /** The startup import's state; the UI shows the library once it is [StartupState.Ready]. */
    val startup: StateFlow<StartupState> = _startup.asStateFlow()

    /** Set when the bundled-pack import failed; shown on the About screen. Cleared by a later success. */
    val importError: String?
        get() = (startup.value as? StartupState.Ready)?.importError

    val settingsStore = SettingsStore(appContext)

    /** Settings › App icon: the launcher icon picked on this phone. */
    val appIcon = AppIconStore(appContext)

    val appUpdater = AppUpdater(appContext, json)

    /** This build's pack key, bound to the app's signing certificate (D-195). */
    private val packKey = CertBoundPackKey(appContext)

    /** The downloaded hymn update, if any (see docs/DATA.md, "Hymn updates"). */
    private val hymnData = HymnDataStore(File(appContext.noBackupFilesDir, "hymn-data"), json)

    /** Settings › Hymn updates: checks and downloads on the reader's tap only. */
    val hymnUpdater = HymnDataUpdater(
        store = hymnData,
        fetcher = GitHubHttps,
        json = json,
        channel = PackKeys.CHANNEL,
        keyId = PackKeys.KEY_ID,
        packKey = packKey::key,
        signingPublicKey = PackKeys.SIGNING_PUBLIC_KEY,
    )

    val repository = HymnRepository(hymnDb, userDb, PackImporter(hymnDb, json), json)

    /** The reader's backup file: favourites, history, setlists, chords and settings. */
    val backup = UserBackup(repository, settingsStore)

    /** The phone's rows as Drive sync reads and writes them. */
    val syncRows = SyncRows(repository, settingsStore)

    /** Drive sync's signed-in account and how its next sync starts. */
    val syncAccounts = SyncAccountStore(appContext)

    private val driveAccess = GoogleDriveAccess(appContext)

    /** Signing in to Drive sync with Google, and out again. */
    val syncSignIn = SyncSignIn(
        access = driveAccess,
        store = syncAccounts,
        phoneHasRows = { syncRows.read().hasRows },
    )

    /** One Drive sync at a time, and deleting the cloud copy. */
    val driveSync = DriveSync(
        phone = syncRows,
        store = syncAccounts,
        bases = SyncBaseStore(File(appContext.filesDir, "sync")),
        access = driveAccess,
    )

    /** WorkManager runs of [driveSync]: waits for internet, retries, daily. */
    val syncScheduler = WorkSyncScheduler(appContext)

    /** When a sync is asked for: sign-in, Sync now, leaving and opening the app. */
    val syncTriggers = SyncTriggers(syncAccounts, syncScheduler, driveSync::phoneChanged)

    /** The app came to the front: bring in other phones' changes if the last sync is old. */
    fun syncOnAppStart() = launchSyncTrigger { syncTriggers.appOpened() }

    /** The reader left the app: send this phone's changes, if any. */
    fun syncOnAppStop() = launchSyncTrigger { syncTriggers.appLeft() }

    private fun launchSyncTrigger(trigger: suspend () -> Unit) {
        appScope.launch {
            try {
                trigger()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Asking for a sync must never take the app down; the next trigger asks again.
                Log.w(LOG_TAG, "Drive sync trigger failed", e)
            }
        }
    }

    /**
     * Reads the pack's sidecar, or null when it is missing or unreadable —
     * the caller then decides from the full pack, as before the sidecar existed.
     */
    private fun loadBundledPackMeta(): HymnPackMeta? = try {
        val text = appContext.assets.open(BundledPack.META_ASSET).bufferedReader().use { it.readText() }
        json.decodeFromString(HymnPackMeta.serializer(), text)
    } catch (_: FileNotFoundException) {
        null
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /** Reads the bundled pack asset (built and sealed per variant by the pack<Variant>Hymns Gradle tasks). */
    fun loadBundledPack(): HymnPack = BundledPack.read(appContext.assets, json, packKey.key())

    /**
     * The startup import (see docs/DECISIONS.md): imports the hymn data when its content or
     * the index format changed, then records the key. Returns true when an
     * import ran. The data is the downloaded hymn update when it is newer
     * than the bundled pack, else the bundled pack; a stored update that is
     * older, unreadable or broken is deleted and the bundled pack used.
     * When the sidecar says nothing changed, the full pack is not even
     * parsed (see docs/DECISIONS.md). Serialized, so two callers never import
     * at once; failures of the bundled pack propagate to the caller.
     */
    suspend fun importBundledPackIfChanged(): Boolean = importLock.withLock {
        val current = settingsStore.settings.first()
        val meta = loadBundledPackMeta()
        hymnData.importNewest(
            keyId = PackKeys.KEY_ID,
            packKey = packKey::key,
            bundledDataVersion = meta?.dataVersion,
            useStored = useStored@{ stored, readPack ->
                if (repository.isImported(stored.toPackMeta(), current.importedPackKey)) return@useStored false
                val pack = readPack()
                val key = repository.importIfChanged(pack, current.importedPackKey) ?: return@useStored false
                settingsStore.setImportedPack(key, pack.dataVersion)
                true
            },
            useBundled = useBundled@{
                if (meta != null && repository.isImported(meta, current.importedPackKey)) return@useBundled false
                val pack = loadBundledPack()
                val key = repository.importIfChanged(pack, current.importedPackKey) ?: return@useBundled false
                settingsStore.setImportedPack(key, pack.dataVersion)
                true
            },
            onDropped = { Log.w(LOG_TAG, "The downloaded hymn update is unreadable; using the bundled pack", it) },
        )
    }

    /** Settings › Hymn updates › Check: against the data this phone has imported. */
    suspend fun checkHymnUpdate(appVersionCode: Long): HymnDataCheck {
        val current = settingsStore.settings.first()
        return hymnUpdater.check(
            installedDataVersion = current.importedDataVersion,
            installedContentHash = current.importedPackKey?.substringBefore(':'),
            appVersionCode = appVersionCode,
        )
    }

    /**
     * Imports a downloaded, verified hymn update and keeps it for the next
     * starts. The import is one transaction: when it fails (it throws) the
     * hymns stay as they were, any earlier kept update stays, and the
     * download is dropped. Once imported, failing to keep the copy does not
     * undo the update; the next start then uses the bundled pack (or an
     * earlier kept update) and the reader can download it again.
     */
    suspend fun installHymnUpdate(update: DownloadedUpdate) = importLock.withLock {
        try {
            val current = settingsStore.settings.first()
            val key = repository.importIfChanged(update.pack, current.importedPackKey)
            if (key != null) settingsStore.setImportedPack(key, update.pack.dataVersion)
            try {
                hymnData.save(update.part, update.meta)
            } catch (e: IOException) {
                Log.w(LOG_TAG, "Could not keep the hymn update for the next start", e)
            }
        } finally {
            hymnUpdater.discard(update) // gone already when saved
        }
    }

    /**
     * Starts the startup import once per process, in [appScope]; later calls
     * (activity recreation) are no-ops. Observe [startup] for the outcome.
     */
    fun startStartupImport() {
        if (!startupStarted.compareAndSet(false, true)) return
        appScope.launch {
            val error = try {
                importBundledPackIfChanged()
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message ?: e.javaClass.simpleName
            }
            _startup.value = StartupState.Ready(error)
            moveCollectionsToSetlists()
        }
    }

    /**
     * Collections were folded into setlists (see docs/DECISIONS.md): once,
     * each stored collection is merged into the setlist with its name. The
     * merge skips hymns already there, so a move cut short is finished on
     * the next start; the flag is set only after every collection is in.
     * A failure leaves the collections stored and is retried next start.
     */
    private suspend fun moveCollectionsToSetlists() {
        try {
            val pending = settingsStore.collectionsToMove()
            pending.forEach { repository.mergeIntoSetlist(it.name, it.entries) }
            if (pending.isNotEmpty()) settingsStore.markCollectionsMoved()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Kept for the next start; the stored collections are untouched.
        }
    }

    /**
     * Writes the user asked for (a setting, a setlist change) run here, not
     * in a screen's scope: leaving the screen the instant after a tap no
     * longer cancels the write. On the main thread, so writes reach the
     * stores in the order they were made (Room and DataStore move their
     * own work off it).
     */
    private val writeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /**
     * Runs one user write. A storage error (a full disk) is logged instead
     * of crashing the app; the screens read their state back from the
     * stores, so a write that failed just leaves the old value showing.
     */
    fun write(block: suspend () -> Unit) {
        writeScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(LOG_TAG, "A write failed", e)
            }
        }
    }

    /** Starts the startup import if needed and waits for it (tests, and any caller that needs the corpus). */
    suspend fun awaitStartupImport(): StartupState.Ready {
        startStartupImport()
        return startup.filterIsInstance<StartupState.Ready>().first()
    }
}
