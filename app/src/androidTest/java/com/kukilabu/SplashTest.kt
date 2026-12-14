package com.kukilabu

import android.content.ComponentName
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The launch screen (DESIGN.md, Icon and splash): MainActivity starts in
 * the light launch theme, whose window background shows until the first
 * screen is composed in the saved look; then the window takes the style's
 * canvas. A splash that never lets go would stay up for good — this
 * catches it.
 */
@RunWith(AndroidJUnit4::class)
class SplashTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Suppress("DEPRECATION") // getActivityInfo(ComponentName, Int): the flags overload is API 33+.
    @Test
    fun theLauncherOpensInTheSplashTheme() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val info = context.packageManager.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)
        assertEquals(R.style.Theme_KukiLabu_Starting, info.theme)
    }

    @Test
    fun theSplashGivesWayToTheAppsOwnBackground() {
        rule.waitUntil(TIMEOUT_MS) { rule.activity.splashDone }
        var background: Drawable? = null
        rule.runOnUiThread { background = rule.activity.window.decorView.background }
        val splash = ContextCompat.getColor(rule.activity, R.color.ic_launcher_background)
        val color = (background as? ColorDrawable)?.color
        assertNotNull("the window background is not the style's canvas: $background", color)
        assertNotEquals("still on the splash background", splash, color)
    }

    @Test
    fun theSplashIsTheLogosLightSky() {
        // Dark bar icons are asked for on the splash; they only read on a light colour.
        val splash = ContextCompat.getColor(rule.activity, R.color.ic_launcher_background)
        val luminance = ColorUtils.calculateLuminance(splash)
        assertTrue("splash colour is not light: luminance $luminance", luminance > 0.8)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}
