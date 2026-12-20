package com.kukilabu

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.di.StartupState
import com.kukilabu.ui.AppNav
import com.kukilabu.ui.components.ProvideAppHaptics
import com.kukilabu.ui.theme.KukiLabuTheme
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.appTextScaleFade
import com.kukilabu.ui.theme.isDarkStyle
import com.kukilabu.ui.theme.rememberAppTextScaleFade
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var pendingDeepLink by mutableStateOf<Intent?>(null)

    /**
     * True once the app has replaced the splash: the saved look is known,
     * the first screen is composed in it and the window has the style's
     * canvas as its background (D-58).
     */
    @Volatile
    internal var splashDone = false
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        // The manifest launches in Theme.KukiLabu.Starting (D-58): its window
        // background is the splash, and it shows through until AppRoot
        // composes over it. No frame is held back, so the app is idle as
        // soon as it has drawn (instrumentation waits for that).
        super.onCreate(savedInstanceState)
        val uiMode = resources.configuration.uiMode
        val launchNight = launchIsNight(Build.VERSION.SDK_INT, LaunchLook.last(this), uiMode)
        if (launchNight != splashIsNight(uiMode)) {
            // Android 13+ showed the style's launch screen, not the phone's
            // one: the window behind it takes the same colour.
            val launch = if (launchNight) R.color.launch_night else R.color.ic_launcher_background
            window.setBackgroundDrawable(ColorDrawable(getColor(launch)))
        }
        // Bar icons that show on the launch screen (dark on the light sky,
        // light on the night one) until AppRoot picks the style's own.
        if (launchNight) {
            val night = SystemBarStyle.dark(Color.TRANSPARENT)
            enableEdgeToEdge(statusBarStyle = night, navigationBarStyle = night)
        } else {
            enableEdgeToEdge(statusBarStyle = LightStatusBar, navigationBarStyle = LightNavigationBar)
        }
        val container = (application as KukiLabuApp).container
        // Once per process, in the app scope (see docs/DECISIONS.md): a rotation mid-import
        // neither cancels it nor starts it again.
        container.startStartupImport()
        pendingDeepLink = intent?.takeIf { it.data != null }?.also {
            setIntent(Intent(Intent.ACTION_MAIN))
        }
        setContent {
            val saved: UserSettings? by container.settingsStore.settings
                .collectAsStateWithLifecycle(initialValue = null)
            // Saved settings normally arrive in a few frames. If the file is
            // slow, use the defaults after a second rather than a long splash.
            val timedOut by produceState(false) {
                delay(SETTINGS_WAIT_MS)
                value = true
            }
            val settings = saved ?: if (timedOut) UserSettings() else null
            // Nothing is composed before then, so the first screen (and
            // anything it remembers) starts from the saved settings.
            if (settings != null) AppRoot(container, settings)
        }
    }

    override fun onStart() {
        super.onStart()
        (application as KukiLabuApp).container.syncOnAppStart()
    }

    override fun onStop() {
        super.onStop()
        // A rotation is not leaving the app.
        if (!isChangingConfigurations) {
            val container = (application as KukiLabuApp).container
            container.syncOnAppStop()
            // The launcher takes the icon picked in Settings › App icon
            // now, with the app off screen (see AppIconStore).
            container.appIcon.applyToLauncher()
        }
    }

    @Composable
    private fun AppRoot(container: AppContainer, settings: UserSettings) {
        val systemDark = isSystemInDarkTheme()
        val darkTheme = isDarkStyle(settings.uiStyle, settings.theme, systemDark)
        val startup by container.startup.collectAsStateWithLifecycle()
        val appIcon by container.appIcon.chosen.collectAsStateWithLifecycle()

        // From Android 13 the next launch screen follows the style and
        // the app icon too.
        LaunchedEffect(darkTheme, settings.theme, appIcon) {
            LaunchLook.ask(this@MainActivity, nextLaunchLook(settings.theme, darkTheme), appIcon)
        }

        LaunchedEffect(darkTheme) {
            if (darkTheme) {
                val dark = SystemBarStyle.dark(Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = dark, navigationBarStyle = dark)
            } else {
                enableEdgeToEdge(statusBarStyle = LightStatusBar, navigationBarStyle = LightNavigationBar)
            }
        }

        // A new App text size fades in over a picture of the old one
        // rather than moving everything in one frame; until each window
        // has its picture, the app keeps drawing at the size it had.
        val textScale = rememberAppTextScaleFade(settings.appTextScalePercent)
        val shown = if (textScale.percent == settings.appTextScalePercent) {
            settings
        } else {
            settings.copy(appTextScalePercent = textScale.percent)
        }

        KukiLabuTheme(
            uiStyle = settings.uiStyle,
            choice = settings.theme,
            systemDark = systemDark,
            fontPreset = settings.fontPreset,
            variantOverrides = settings.variantOverrides,
            appTextScale = shown.appTextScalePercent / 100f,
            appTextScaleFade = textScale,
        ) {
            ProvideAppHaptics(enabled = settings.hapticsEnabled) {
                val canvas = LocalAppStyle.current.canvasBg
                // The splash leaves with the first composed screen: the window
                // takes the style's canvas (also what shows behind the
                // keyboard as it opens).
                DisposableEffect(canvas) {
                    window.setBackgroundDrawable(ColorDrawable(canvas.toArgb()))
                    splashDone = true
                    onDispose {}
                }
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .appTextScaleFade(),
                    color = canvas,
                ) {
                    if (startup is StartupState.Ready) {
                        AppNav(
                            container = container,
                            settings = shown,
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

private const val SETTINGS_WAIT_MS = 1_000L

/** Dark status bar icons over a light style (every supported version can draw them). */
private val LightStatusBar = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)

/**
 * Dark navigation buttons over a light style. Android 7.x (API 24–25)
 * can only draw white navigation buttons, so there the bar gets
 * AndroidX's default dark scrim behind them; transparent, they would
 * vanish on a light page. Android 8 and later draw dark buttons on a
 * clear bar.
 */
internal val NAV_BAR_SCRIM_BEFORE_API_26 = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
private val LightNavigationBar = SystemBarStyle.light(Color.TRANSPARENT, NAV_BAR_SCRIM_BEFORE_API_26)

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
