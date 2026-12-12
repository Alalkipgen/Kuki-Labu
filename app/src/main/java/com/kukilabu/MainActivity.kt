package com.kukilabu

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.AppNav
import com.kukilabu.ui.theme.KukiLabuTheme
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.isDarkStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var pendingDeepLink by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as KukiLabuApp).container
        pendingDeepLink = intent?.takeIf { it.data != null }?.also {
            setIntent(Intent(Intent.ACTION_MAIN))
        }
        setContent {
            val settings by container.settingsStore.settings
                .collectAsStateWithLifecycle(initialValue = UserSettings())
            val systemDark = isSystemInDarkTheme()
            val darkTheme = isDarkStyle(settings.uiStyle, settings.theme, systemDark)
            var ready by remember { mutableStateOf(false) }

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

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
                uiStyle = settings.uiStyle,
                choice = settings.theme,
                systemDark = systemDark,
                fontPreset = settings.fontPreset,
                variantOverrides = settings.variantOverrides,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = LocalAppStyle.current.canvasBg,
                ) {
                    if (ready) {
                        AppNav(
                            container = container,
                            settings = settings,
                            deepLinkIntent = pendingDeepLink,
                            onDeepLinkConsumed = { pendingDeepLink = null },
                        )
                    } else {
                        StartupLoading()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.data != null) pendingDeepLink = intent
    }
}

/** Shown only while the bundled-pack import runs at startup. */
@Composable
private fun StartupLoading() {
    val style = LocalAppStyle.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(style.canvasBg),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(16.dp))
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.reader_loading),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
