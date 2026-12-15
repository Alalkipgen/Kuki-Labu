package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.ui.reader.MoreTileNumberSize
import com.kukilabu.ui.reader.MoreTileNumberSizeLong
import com.kukilabu.ui.reader.moreTileNumberStyle
import com.kukilabu.ui.settings.AutoScrollSheet
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The big numbers draw a text role: the Auto-scroll time is the display
 * role (45/52 sp SemiBold, even-width digits, no added letter spacing),
 * and the number in More options' tile is the headline role held at
 * 24 dp, 22 dp from three digits, at any font size.
 */
@RunWith(AndroidJUnit4::class)
class BigNumbersTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun autoScrollTimeIsTheDisplayRole() {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                AutoScrollSheet(
                    durationSec = 150,
                    delaySec = 0,
                    setlistAutoAdvance = false,
                    onDuration = {},
                    onDelay = {},
                    onSetlistAutoAdvance = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitUntilExactlyOneExists(hasText(TIME), TIMEOUT_MS)
        val style = styleOf(TIME)
        assertEquals(45.sp, style.fontSize)
        assertEquals(52.sp, style.lineHeight)
        assertEquals(FontWeight.SemiBold, style.fontWeight)
        assertEquals(0.sp, style.letterSpacing)
        assertEquals("tnum", style.fontFeatureSettings)
    }

    @Test
    fun moreOptionsNumberAtTheDefaultFontSize() {
        val tile = tileNumbersAt(1f)
        assertEquals(24.sp, tile.style.fontSize)
        assertEquals(FontWeight.SemiBold, tile.style.fontWeight)
        assertEquals(MoreTileNumberSize.value, tile.twoDigits.value, SLACK)
        assertEquals(MoreTileNumberSizeLong.value, tile.threeDigits.value, SLACK)
    }

    @Test
    fun moreOptionsNumberKeepsItsSizeAtDoubleFontSize() {
        val tile = tileNumbersAt(2f)
        assertEquals(MoreTileNumberSize.value, tile.twoDigits.value, SLACK)
        assertEquals(MoreTileNumberSizeLong.value, tile.threeDigits.value, SLACK)
    }

    private class TileNumbers(val style: TextStyle, val twoDigits: Dp, val threeDigits: Dp)

    /** The tile's number style for 93, and its letters' size in dp for 93 and 123, at [fontScale]. */
    private fun tileNumbersAt(fontScale: Float): TileNumbers {
        var tile = TileNumbers(TextStyle.Default, 0.dp, 0.dp)
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                    val two = moreTileNumberStyle(93)
                    val three = moreTileNumberStyle(123)
                    tile = with(LocalDensity.current) {
                        TileNumbers(two, two.fontSize.toDp(), three.fontSize.toDp())
                    }
                }
            }
        }
        composeRule.waitForIdle()
        return tile
    }

    private fun styleOf(text: String): TextStyle {
        val node = composeRule.onNode(hasText(text), useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        val action = checkNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action)
        check(action(results))
        return results.first().layoutInput.style
    }

    private companion object {
        const val TIME = "2:30"
        const val TIMEOUT_MS = 5_000L
        const val SLACK = 0.5f
    }
}
