package com.kukilabu.di

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.kukilabu.data.HymnRepository
import com.kukilabu.data.db.HymnDb
import com.kukilabu.data.db.HymnFtsSchema
import com.kukilabu.data.db.UserDb
import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.PackImporter
import com.kukilabu.data.prefs.SettingsStore
import com.kukilabu.data.update.AppUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

/** Manual DI (see docs/DECISIONS.md): one container, constructor injection. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    // "ignoreUnknownFields" does not resolve against kotlinx-serialization
    // 1.10.0 (CI run #4); the property name in this version is
    // ignoreUnknownKeys.
    val json: Json = Json { ignoreUnknownKeys = true }

    val hymnDb: HymnDb = Room.databaseBuilder(appContext, HymnDb::class.java, "hymns.db")
        .setDriver(BundledSQLiteDriver())
        .addCallback(HymnFtsSchema.callback)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

    val userDb: UserDb = Room.databaseBuilder(appContext, UserDb::class.java, "user.db")
        .setDriver(BundledSQLiteDriver())
        .addMigrations(UserDb.MIGRATION_1_2, UserDb.MIGRATION_2_3)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

    /** Set when the bundled-pack import fails; shown on the About screen. */
    @Volatile var importError: String? = null

    val settingsStore = SettingsStore(appContext)

    val appUpdater = AppUpdater(appContext, json)

    val repository = HymnRepository(hymnDb, userDb, PackImporter(hymnDb, json), json)

    /** Reads the bundled pack asset (built per variant by the pack<Variant>Hymns Gradle tasks). */
    fun loadBundledPack(): HymnPack {
        val text = appContext.assets.open("hymns-pack.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(HymnPack.serializer(), text)
    }

    /**
     * The startup import (D-28): imports the bundled pack when its content or
     * the index format changed, then records the key. Returns true when an
     * import ran. Callers handle failures (see MainActivity).
     */
    suspend fun importBundledPackIfChanged(): Boolean {
        val current = settingsStore.settings.first()
        val pack = loadBundledPack()
        val key = repository.importIfChanged(pack, current.importedPackKey) ?: return false
        settingsStore.setImportedPack(key, pack.dataVersion)
        return true
    }
}
