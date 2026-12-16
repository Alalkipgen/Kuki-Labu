package com.kukilabu.data.prefs

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A settings file that is not a valid preferences file reads as empty
 * settings (the defaults) instead of throwing on every read — which
 * would crash the app at each launch.
 */
class SettingsCorruptionTest {

    @Test
    fun aCorruptSettingsFileReadsAsTheDefaults() {
        val dir = Files.createTempDirectory("settings").toFile()
        val file = File(dir, "settings.preferences_pb")
        file.writeBytes(ByteArray(64) { 0xFF.toByte() })
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val store = PreferenceDataStoreFactory.create(
                corruptionHandler = settingsCorruptionHandler(),
                scope = scope,
                produceFile = { file },
            )
            val read = runBlocking { store.data.first() }
            assertEquals(emptyPreferences(), read)
        } finally {
            scope.cancel()
            dir.deleteRecursively()
        }
    }
}
