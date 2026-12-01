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

        // First-launch / updated-data import before UI (see docs/PLAN.md,
        // data import). The pack is small; a blocking import here keeps the
        // skeleton simple. A pack that fails must not brick the app: keep
        // whatever data is already imported and surface the failure on the
        // About screen instead of crashing.
        val settings = runBlocking { container.settingsStore.settings.first() }
        runBlocking {
            try {
                val pack = container.loadBundledPack()
                if (container.repository.importIfNewer(pack, settings.importedDataVersion)) {
                    container.settingsStore.setImportedDataVersion(pack.dataVersion)
                }
            } catch (e: Exception) {
                container.importError = e.message ?: e.javaClass.simpleName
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
