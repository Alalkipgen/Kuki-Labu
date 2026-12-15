package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The bottom bar's labels: the small label role (12 sp Medium) at the
 * default font size, growing with the phone's font size only until the
 * letters are 20 dp tall, so the four labels still fit at 200 %.
 */
@RunWith(AndroidJUnit4::class)
class BottomBarLabelTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun atTheDefaultFontSizeTheLabelIsASmallLabel() {
        val (style, _) = labelAt(1f)
        assertEquals(12.sp, style.fontSize)
        assertEquals(FontWeight.Medium, style.fontWeight)
        assertEquals(0.sp, style.letterSpacing)
    }

    @Test
    fun atDoubleFontSizeTheLabelGrowsOnlyTo20Dp() {
        val (_, size) = labelAt(2f)
        assertEquals(NavLabelMaxSize.value, size.value, SLACK)
    }

    @Test
    fun atASlightlyLargerFontSizeTheLabelStillGrows() {
        val (_, size) = labelAt(1.3f)
        assertTrue("label is $size", size > 12.dp && size < NavLabelMaxSize)
    }

    /** The label's style and its letters' size in dp at [fontScale]. */
    private fun labelAt(fontScale: Float): Pair<TextStyle, Dp> {
        var style = TextStyle.Default
        var size = 0.dp
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                    style = navLabelStyle()
                    size = with(LocalDensity.current) { style.fontSize.toDp() }
                }
            }
        }
        composeRule.waitForIdle()
        return style to size
    }

    private companion object {
        const val SLACK = 0.5f
    }
}
