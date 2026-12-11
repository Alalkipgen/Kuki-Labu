package com.kukilabu

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.AppNav
import com.kukilabu.ui.theme.KukiLabuTheme
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.isDarkStyle

class MainActivity : ComponentActivity() {
    private var pendingDeepLink by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as KukiLabuApp).container
        pendingDeepLink = intent?.takeIf { it.data != null }?.also { setIntent(Intent(this, MainActivity::class.java)) }
        setContent {
            val settings by container.settingsStore.settings.collectAsState(initial = UserSettings())
            val systemDark = isSystemInDarkTheme()
            val darkTheme = isDarkStyle(settings.uiStyle, settings.theme, systemDark)
            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
            KukiLabuTheme(
                uiStyle = settings.uiStyle,
                choice = settings.theme,
                systemDark = systemDark,
                fontPreset = settings.fontPreset,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = LocalAppStyle.current.canvasBg,
                ) {
                    AppNav(
                        container = container,
                        settings = settings,
                        deepLinkIntent = pendingDeepLink,
                        onDeepLinkConsumed = { pendingDeepLink = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.data != null) pendingDeepLink = intent
    }
}
