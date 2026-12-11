package com.kukilabu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.AppNav
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var deepLinkIntent by mutableStateOf<android.content.Intent?>(null)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.data != null) deepLinkIntent = intent
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.data != null) {
            deepLinkIntent = intent
            setIntent(android.content.Intent(android.content.Intent.ACTION_MAIN))
        }
        val container = (application as KukiLabuApp).container

        setContent {
            val settings by container.settingsStore.settings
                .collectAsStateWithLifecycle(initialValue = UserSettings())
            var ready by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                withContext(Dispatchers.IO) {
                    val current = container.settingsStore.settings.first()
                    try {
                        val pack = container.loadBundledPack()
                        if (container.repository.importIfNewer(pack, current.importedDataVersion)) {
                            container.settingsStore.setImportedDataVersion(pack.dataVersion)
                        }
                    } catch (e: Exception) {
                        container.importError = e.message ?: e.javaClass.simpleName
                    }
                }
                ready = true
            }

            KukiLabuTheme(
                choice = settings.theme,
                systemDark = isSystemInDarkTheme(),
                fontPreset = settings.fontPreset,
            ) {
                if (ready) {
                    AppNav(
                        container = container,
                        settings = settings,
                        deepLinkIntent = deepLinkIntent,
                        onDeepLinkConsumed = { deepLinkIntent = null },
                    )
                } else {
                    StartupLoading()
                }
            }
        }
    }
}

/** Shown only while the bundled-pack import runs at startup. */
@Composable
private fun StartupLoading() {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.reader_loading))
    }
}
