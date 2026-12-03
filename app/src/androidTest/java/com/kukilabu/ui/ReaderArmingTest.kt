package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Arming test (docs/PLAN.md, reader): the reader at its most
 * extreme settings — the largest text step under a 200% system
 * font scale (an effective ~68 sp) — must still compose and show
 * the hymn's title and first line. This is the device class the
 * app exists for (elder singers, system font turned all the way
 * up); a crash or a clipped-away title here is a release blocker,
 * and only a test that renders it can catch it.
 */
@RunWith(AndroidJUnit4::class)
class ReaderArmingTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun readerAtMaxTextAndFontScaleStillShowsTheHymn() {
        val app = ApplicationProvider.getApplicationContext<KukiLabuApp>()
        val container = app.container
        // Same first-launch import MainActivity performs.
        runBlocking {
            val current = container.settingsStore.settings.first()
            val pack = container.loadBundledPack()
            if (container.repository.importIfNewer(pack, current.importedDataVersion)) {
                container.settingsStore.setImportedDataVersion(pack.dataVersion)
            }
        }
        val extreme = UserSettings(readerTextStep = 5, keepScreenOn = false)
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                KukiLabuTheme(choice = com.kukilabu.data.prefs.ThemeChoice.LIGHT, systemDark = false) {
                    ReaderScreen(
                        container, extreme, "houbungla", 1,
                        onBack = {}, onOpenHymn = { _, _ -> },
                    )
                }
            }
        }
        composeRule.waitUntilExactlyOneExists(hasText(HYMN_TITLE), TIMEOUT_MS)
        composeRule.onNodeWithText(HYMN_TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(FIRST_LINE).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val HYMN_TITLE = "LEISET CHUNGA CHENG MIJOUSEN"
        const val FIRST_LINE = "Leiset chunga cheng mijousen"
    }
}
