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

    /**
     * A kukilabu:// deep-link intent (launcher shortcuts) that
     * arrived while the app was running; AppNav routes it once and
     * clears it. Cold-start links ride the activity intent, which
     * the NavHost handles itself.
     */
    private var deepLinkIntent by mutableStateOf<android.content.Intent?>(null)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.data != null) deepLinkIntent = intent
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Cold-start deep link: take it over explicitly (AppNav
        // routes it once the startup import finishes and the nav
        // graph exists) and clear it from the activity intent, so
        // the NavHost's own intent handling cannot route it a
        // second time.
        if (intent?.data != null) {
            deepLinkIntent = intent
            setIntent(android.content.Intent(android.content.Intent.ACTION_MAIN))
        }
        val container = (application as KukiLabuApp).container

        setContent {
            val settings by container.settingsStore.settings
                .collectAsStateWithLifecycle(initialValue = UserSettings())
            var ready by remember { mutableStateOf(false) }

            // First-launch / updated-data import before the hymn UI is
            // usable (see docs/PLAN.md, data import). This used to run
            // in nested runBlocking calls in onCreate: reading the
            // settings, parsing the ~950 KB bundled pack and importing
            // it all happened on the main thread, so the first frame
            // waited for the whole import — against the §6.5 cold-start
            // budget, and an ANR risk on 1–3 GB devices. The work now
            // runs on IO behind a loading state; the hymn UI appears
            // only once the import has finished, exactly as before.
            // A pack that fails must not brick the app: keep whatever
            // data is already imported and surface the failure on the
            // About screen instead of crashing (unchanged behaviour).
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

            KukiLabuTheme(choice = settings.theme, systemDark = isSystemInDarkTheme()) {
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
