package com.kukilabu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.AppNav
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as KukiLabuApp).container

        // First-launch / updated-data import before UI (docs/PLAN.md §6.3).
        // The pack is small; a blocking import here keeps the skeleton
        // simple. The import-spike may move this behind a splash state.
        val settings = runBlocking { container.settingsStore.settings.first() }
        runBlocking {
            val pack = container.loadBundledPack()
            if (container.repository.importIfNewer(pack, settings.importedDataVersion)) {
                container.settingsStore.setImportedDataVersion(pack.dataVersion)
            }
        }

        setContent {
            val current by container.settingsStore.settings.collectAsState(initial = settings)
            KukiLabuTheme(choice = current.theme, systemDark = isSystemInDarkTheme()) {
                AppNav(container = container, settings = current)
            }
        }
    }
}
