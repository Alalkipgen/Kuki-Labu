package com.kukilabu.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeChoice { SYSTEM, LIGHT, DARK, SEPIA }

data class UserSettings(
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    /** Index into the reader text scale, 0..5 (see docs/DESIGN.md, reader scale). */
    val readerTextStep: Int = 2,
    val keepScreenOn: Boolean = true,
    /** Index into the reader line-height steps, 0..2 (see docs/DESIGN.md, reader scale). */
    val readerLineHeightStep: Int = 1,
    val importedDataVersion: Int = 0,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme")
        val textStep = intPreferencesKey("reader_text_step")
        val keepOn = booleanPreferencesKey("keep_screen_on")
        val lineHeightStep = intPreferencesKey("reader_line_height_step")
        val dataVersion = intPreferencesKey("imported_data_version")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { p ->
        UserSettings(
            theme = runCatching { ThemeChoice.valueOf(p[Keys.theme] ?: "SYSTEM") }.getOrDefault(ThemeChoice.SYSTEM),
            readerTextStep = (p[Keys.textStep] ?: 2).coerceIn(0, 5),
            keepScreenOn = p[Keys.keepOn] ?: true,
            readerLineHeightStep = (p[Keys.lineHeightStep] ?: 1).coerceIn(0, 2),
            importedDataVersion = p[Keys.dataVersion] ?: 0,
        )
    }

    suspend fun setTheme(theme: ThemeChoice) =
        context.dataStore.edit { it[Keys.theme] = theme.name }

    suspend fun setTextStep(step: Int) =
        context.dataStore.edit { it[Keys.textStep] = step.coerceIn(0, 5) }

    suspend fun setKeepScreenOn(on: Boolean) =
        context.dataStore.edit { it[Keys.keepOn] = on }

    suspend fun setLineHeightStep(step: Int) =
        context.dataStore.edit { it[Keys.lineHeightStep] = step.coerceIn(0, 2) }

    suspend fun setImportedDataVersion(v: Int) =
        context.dataStore.edit { it[Keys.dataVersion] = v }
}
