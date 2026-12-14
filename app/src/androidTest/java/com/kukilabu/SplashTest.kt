package com.kukilabu

import android.content.ComponentName
import android.util.TypedValue
import android.view.View
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.app.R
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The launch screen (DESIGN.md, Icon and splash): MainActivity starts in
 * the navy launch theme, holds its first frame only until the saved
 * settings are read, then draws the app in the plain window theme. A hold
 * that never lets go would leave the splash up for good — this catches it.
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
    fun theSplashLetsGoAndTheAppDrawsInItsOwnTheme() {
        val drawn = CountDownLatch(1)
        rule.runOnUiThread {
            val content = rule.activity.findViewById<View>(android.R.id.content)
            content.viewTreeObserver.addOnDrawListener { drawn.countDown() }
            content.invalidate()
        }
        assertTrue("the first frame was never drawn", drawn.await(TIMEOUT_SEC, TimeUnit.SECONDS))

        val background = TypedValue()
        rule.activity.theme.resolveAttribute(android.R.attr.windowBackground, background, true)
        assertNotEquals("still on the splash background", R.drawable.splash, background.resourceId)
        assertNotEquals("still on the splash background", R.color.ic_launcher_background, background.resourceId)
    }

    private companion object {
        const val TIMEOUT_SEC = 15L
    }
}
