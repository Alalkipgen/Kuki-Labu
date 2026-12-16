package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.ui.components.StyledDialogSurface
import com.kukilabu.ui.theme.KukiLabuTheme
import com.kukilabu.ui.theme.ProvideAppTextScale
import com.kukilabu.ui.theme.lyricsLineHeight
import com.kukilabu.ui.theme.lyricsSp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Settings › App text size: at 130 % the app's text is as tall as it
 * would be with the phone's font size 1.3 times larger — also in a
 * dialog, a window of its own, and never twice where it is applied
 * twice — while the lyrics (sized with lyricsSp) keep their size.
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
        const val PHONE_130 = "phone130"
    }
}
