package com.kukilabu

import android.os.Build
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * From Android 13 the app asks for the chosen style's launch screen for
 * next time: night for a dark style, day for a light one, the phone's
 * own for Legacy Dynamic colour (which follows the phone).
 */
@RunWith(AndroidJUnit4::class)
class LaunchLookTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun theNextLaunchScreenFollowsTheStyle() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        rule.waitUntil(TIMEOUT_MS) { rule.activity.splashDone }
        val store = (rule.activity.application as KukiLabuApp).container.settingsStore
        val before = runBlocking { store.settings.first() }
        try {
            runBlocking { store.setUiStyle(UiStyle.LINEAR_DARK) }
            rule.waitUntil(TIMEOUT_MS) { LaunchLook.last(rule.activity) == true }
            runBlocking { store.setUiStyle(UiStyle.LIQUID_GLASS) }
            rule.waitUntil(TIMEOUT_MS) { LaunchLook.last(rule.activity) == false }
            runBlocking { store.setTheme(ThemeChoice.DYNAMIC) }
            rule.waitUntil(TIMEOUT_MS) { LaunchLook.last(rule.activity) == null }
        } finally {
            runBlocking {
                store.setUiStyle(before.uiStyle)
                store.setTheme(before.theme)
            }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}
