package com.kukilabu.di

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.kukilabu.data.HymnRepository
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.UserDb
import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.HymnPackMeta
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.prefs.SettingsStore
import com.kukilabu.data.update.AppUpdater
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
import java.io.FileNotFoundException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException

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

    val hymnDb: HymnDb = Room.databaseBuilder(appContext, HymnDb::class.java, "hymns.db")
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

    val userDb: UserDb = Room.databaseBuilder(appContext, UserDb::class.java, "user.db")
        .setDriver(BundledSQLiteDriver())
        .addMigrations(UserDb.MIGRATION_1_2, UserDb.MIGRATION_2_3)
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

    val appUpdater = AppUpdater(appContext, json)

    val repository = HymnRepository(hymnDb, userDb, PackImporter(hymnDb, json), json)

    /**
     * Reads the pack's sidecar, or null when it is missing or unreadable —
     * the caller then decides from the full pack, as before the sidecar existed.
     */
    private fun loadBundledPackMeta(): HymnPackMeta? = try {
        val text = appContext.assets.open("hymns-pack.meta.json").bufferedReader().use { it.readText() }
        json.decodeFromString(HymnPackMeta.serializer(), text)
    } catch (_: FileNotFoundException) {
        null
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /** Reads the bundled pack asset (built per variant by the pack<Variant>Hymns Gradle tasks). */
    fun loadBundledPack(): HymnPack {
        val text = appContext.assets.open("hymns-pack.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(HymnPack.serializer(), text)
    }

    /**
     * The startup import (see docs/DECISIONS.md): imports the bundled pack when its content or
     * the index format changed, then records the key. Returns true when an
     * import ran. When the pack's sidecar says nothing changed, the full
     * pack is not even parsed (see docs/DECISIONS.md). Serialized, so two callers never
     * import at once; failures propagate to the caller.
     */
    suspend fun importBundledPackIfChanged(): Boolean = importLock.withLock {
        val current = settingsStore.settings.first()
        val meta = loadBundledPackMeta()
        if (meta != null && repository.isImported(meta, current.importedPackKey)) return@withLock false
        val pack = loadBundledPack()
        val key = repository.importIfChanged(pack, current.importedPackKey) ?: return@withLock false
        settingsStore.setImportedPack(key, pack.dataVersion)
        true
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

    /** Starts the startup import if needed and waits for it (tests, and any caller that needs the corpus). */
    suspend fun awaitStartupImport(): StartupState.Ready {
        startStartupImport()
        return startup.filterIsInstance<StartupState.Ready>().first()
    }
}
