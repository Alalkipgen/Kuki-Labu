package com.kukilabu.ui

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.ui.components.StyledBottomSheet
import com.kukilabu.ui.components.StyledDialogSurface
import com.kukilabu.ui.theme.APP_TEXT_SCALE_FADE_MS
import com.kukilabu.ui.theme.AppTextScaleFade
import com.kukilabu.ui.theme.DialogAtAppTextSize
import com.kukilabu.ui.theme.KukiLabuTheme
import com.kukilabu.ui.theme.ProvideAppTextScale
import com.kukilabu.ui.theme.appTextScaleFade
import com.kukilabu.ui.theme.lyricsLineHeight
import com.kukilabu.ui.theme.lyricsSp
import com.kukilabu.ui.theme.rememberAppTextScaleFade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Settings › App text size: at 130 % the app's text is as tall as it
 * would be with the phone's font size 1.3 times larger — also in a
 * dialog, a window of its own, and never twice where it is applied
 * twice — while the lyrics (sized with lyricsSp) keep their size; with
 * the phone's own font size it stops at twice the standard size. An
 * open sheet keeps its window as the size changes, and a new size fades
 * in over a picture of the old one.
 */
@RunWith(AndroidJUnit4::class)
class AppTextScaleTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var scale by mutableFloatStateOf(1f)

    @Test
    fun appTextGrowsAndLyricsKeepTheirSize() {
        composeRule.setContent {
            val phone = LocalDensity.current
            // The same text on a phone whose font size is 1.3 times larger.
            CompositionLocalProvider(LocalDensity provides Density(phone.density, phone.fontScale * 1.3f)) {
                KukiLabuTheme(uiStyle = UiStyle.LIQUID_GLASS, choice = ThemeChoice.LIGHT, systemDark = false) {
                    Text(SAMPLE, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 1, modifier = Modifier.testTag(PHONE_130))
                }
            }
            KukiLabuTheme(uiStyle = UiStyle.LIQUID_GLASS, choice = ThemeChoice.LIGHT, systemDark = false, appTextScale = scale) {
                Column {
                    Text(SAMPLE, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 1, modifier = Modifier.testTag(APP))
                    Text(SAMPLE, fontSize = lyricsSp(20f), lineHeight = lyricsLineHeight(1.2f), maxLines = 1, modifier = Modifier.testTag(LYRICS))
                    ProvideAppTextScale {
                        Text(SAMPLE, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 1, modifier = Modifier.testTag(NESTED))
                    }
                }
                StyledDialogSurface(onDismissRequest = {}) {
                    Text(SAMPLE, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 1, modifier = Modifier.testTag(DIALOG))
                }
            }
        }
        composeRule.waitForIdle()
        val app = height(APP)
        val lyrics = height(LYRICS)
        val phone130 = height(PHONE_130)
        assertEquals(app, height(DIALOG), 0.5f)
        assertEquals(app, height(NESTED), 0.5f)
        assertTrue(phone130 > app + 2f)

        scale = 1.3f
        composeRule.waitForIdle()
        assertEquals(phone130, height(APP), 0.5f)
        assertEquals(phone130, height(NESTED), 0.5f)
        assertEquals(phone130, height(DIALOG), 0.5f)
        assertEquals(lyrics, height(LYRICS), 0.5f)
    }

    /**
     * On a phone already at 180 % or 200 %, App text size 130 % takes the
     * app's text only as far as the phone's largest size (200 %).
     */
    @Test
    fun appTextStopsAtTwiceTheStandardSize() {
        composeRule.setContent {
            val phone = LocalDensity.current
            Column {
                CompositionLocalProvider(LocalDensity provides Density(phone.density, 2f)) {
                    Text(SAMPLE, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 1, modifier = Modifier.testTag(PHONE_200))
                }
                for ((tag, fontScale) in listOf(APP_180 to 1.8f, APP_200 to 2f)) {
                    CompositionLocalProvider(LocalDensity provides Density(phone.density, fontScale)) {
                        KukiLabuTheme(uiStyle = UiStyle.LIQUID_GLASS, choice = ThemeChoice.LIGHT, systemDark = false, appTextScale = 1.3f) {
                            Text(SAMPLE, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 1, modifier = Modifier.testTag(tag))
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val phone200 = height(PHONE_200)
        assertEquals(phone200, height(APP_180), 0.5f)
        assertEquals(phone200, height(APP_200), 0.5f)
    }

    /**
     * An open sheet keeps its window while App text size changes, and its
     * text follows the new size. A sheet opened at the app's text size got
     * a new window for each size, and the whole screen flashed (D-179).
     */
    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun anOpenSheetKeepsItsWindowAsTheSizeChanges() {
        val windows = mutableListOf<View>()
        composeRule.setContent {
            KukiLabuTheme(uiStyle = UiStyle.LIQUID_GLASS, choice = ThemeChoice.LIGHT, systemDark = false, appTextScale = scale) {
                StyledBottomSheet(onDismissRequest = {}, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                    val window = LocalView.current
                    SideEffect { if (windows.none { it === window }) windows += window }
                    Text(SAMPLE, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 1, modifier = Modifier.testTag(SHEET))
                }
            }
        }
        composeRule.waitForIdle()
        val before = height(SHEET)

        scale = 1.3f
        composeRule.waitForIdle()
        assertTrue(height(SHEET) > before + 2f)
        scale = 0.8f
        composeRule.waitForIdle()
        assertTrue(height(SHEET) < before - 1f)
        assertEquals("the sheet's window", 1, windows.size)
    }

    /**
     * A new App text size fades in: the screen and the open sheet each
     * take a picture of themselves first, the new size is laid out under
     * the pictures, and they fade out while the sheet keeps its window.
     * Moved in one frame, the whole screen seemed to flash.
     */
    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun aNewSizeFadesInOverAPictureOfTheOld() {
        var percent by mutableIntStateOf(100)
        var fade: AppTextScaleFade? = null
        val windows = mutableListOf<View>()
        composeRule.setContent {
            val textScale = rememberAppTextScaleFade(percent)
            fade = textScale
            KukiLabuTheme(
                uiStyle = UiStyle.LIQUID_GLASS,
                choice = ThemeChoice.LIGHT,
                systemDark = false,
                appTextScale = textScale.percent / 100f,
                appTextScaleFade = textScale,
            ) {
                Box(Modifier.fillMaxSize().appTextScaleFade()) {
                    Text(SAMPLE, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 1, modifier = Modifier.testTag(APP))
                    StyledBottomSheet(onDismissRequest = {}, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                        val window = LocalView.current
                        SideEffect { if (windows.none { it === window }) windows += window }
                        Text(SAMPLE, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 1, modifier = Modifier.testTag(SHEET))
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val textScale = checkNotNull(fade)
        val appBefore = height(APP)
        val sheetBefore = height(SHEET)

        composeRule.mainClock.autoAdvance = false
        percent = 130
        // The pictures first (on Android 7–8.1 a frame or two later), then the new size.
        val deadline = System.currentTimeMillis() + 5_000
        while (textScale.percent != 130) {
            assertTrue("the new size was never applied", System.currentTimeMillis() < deadline)
            composeRule.mainClock.advanceTimeByFrame()
            Thread.sleep(10)
        }
        assertEquals("windows pictured", 2, textScale.lastPictures)
        assertTrue("the old pictures cover the windows", textScale.fading)
        composeRule.mainClock.advanceTimeByFrame()
        assertTrue(height(APP) > appBefore + 2f)

        composeRule.mainClock.advanceTimeBy(APP_TEXT_SCALE_FADE_MS + 100L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertFalse("the old pictures are gone", textScale.fading)
        assertTrue(height(SHEET) > sheetBefore + 2f)
        assertEquals("the sheet's window", 1, windows.size)
    }

    /** A full-screen dialog (the chord editor's) follows App text size like every sheet and dialog. */
    @Test
    fun aFullScreenDialogFollowsAppTextSize() {
        composeRule.setContent {
            KukiLabuTheme(appTextScale = scale) {
                DialogAtAppTextSize(onDismissRequest = {}) {
                    Text(SAMPLE, fontSize = 20.sp, lineHeight = 24.sp, maxLines = 1, modifier = Modifier.testTag(DIALOG))
                }
            }
        }
        composeRule.waitForIdle()
        val before = height(DIALOG)

        scale = 1.3f
        composeRule.waitForIdle()
        assertTrue(height(DIALOG) > before + 2f)
    }

    /** A text's height in dp. */
    private fun height(tag: String): Float {
        val px = composeRule.onNodeWithTag(tag).fetchSemanticsNode().size.height
        return with(composeRule.density) { px.toDp().value }
    }

    private companion object {
        const val SAMPLE = "Leiset chunga"
        const val APP = "app"
        const val LYRICS = "lyrics"
        const val NESTED = "nested"
        const val DIALOG = "dialog"
        const val SHEET = "sheet"
        const val PHONE_130 = "phone130"
        const val PHONE_200 = "phone200"
        const val APP_180 = "app180"
        const val APP_200 = "app200"
    }
}
