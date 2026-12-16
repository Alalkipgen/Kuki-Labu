package com.kukilabu

import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.view.WindowInsetsControllerCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.ui.theme.isDarkStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The navigation buttons stay readable over the style's page. Android
 * 8 and later draw dark buttons over a light style and light ones over
 * a dark style; Android 7.x can only draw light buttons, so over a light
 * style the bar keeps a dark scrim behind them instead of vanishing.
 */
@RunWith(AndroidJUnit4::class)
class SystemBarsTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun theNavigationButtonsReadOverTheStylesPage() {
        rule.waitUntil(TIMEOUT_MS) { rule.activity.splashDone }
        rule.waitForIdle()
        val settings = runBlocking {
            (rule.activity.application as KukiLabuApp).container.settingsStore.settings.first()
        }
        val systemDark = (rule.activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val dark = isDarkStyle(settings.uiStyle, settings.theme, systemDark)
        rule.runOnUiThread {
            val window = rule.activity.window
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION") // navigationBarColor: read only, to see the scrim behind the light buttons.
                val bar = window.navigationBarColor
                val expected = if (dark) Color.TRANSPARENT else NAV_BAR_SCRIM_BEFORE_API_26
                assertEquals("navigation bar colour behind light buttons (dark style: $dark)", expected, bar)
            } else {
                val darkButtons = WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightNavigationBars
                assertEquals("dark navigation buttons over a light style (dark style: $dark)", !dark, darkButtons)
            }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}
