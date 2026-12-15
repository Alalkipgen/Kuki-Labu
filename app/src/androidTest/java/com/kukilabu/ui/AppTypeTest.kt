package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Typography
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.FontPreset
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.KukiLabuTheme
import com.kukilabu.ui.theme.fontFamilyFor
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The text roles keep the Material 3 type scale's sizes and line
 * heights, the app's own weights, no added letter spacing but the
 * spaced capitals', and the font picked in Settings.
 */
@RunWith(AndroidJUnit4::class)
class AppTypeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var roles: Map<String, TextStyle>

    @Before
    fun readRoles() {
        var read: Map<String, TextStyle> = emptyMap()
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false, fontPreset = PICKED) {
                read = mapOf(
                    "display" to AppType.display,
                    "screenTitle" to AppType.screenTitle,
                    "headline" to AppType.headline,
                    "title" to AppType.title,
                    "section" to AppType.section,
                    "caps" to AppType.caps,
                    "button" to AppType.button,
                    "rowTitle" to AppType.rowTitle,
                    "rowTitleStrong" to AppType.rowTitleStrong,
                    "body" to AppType.body,
                    "supporting" to AppType.supporting,
                    "label" to AppType.label,
                    "smallLabel" to AppType.smallLabel,
                    "caption" to AppType.caption,
                )
            }
        }
        composeRule.waitForIdle()
        roles = read
    }

    @Test
    fun sizesAndLineHeightsAreMaterial3s() {
        val m3 = Typography()
        val expected = mapOf(
            "display" to m3.displayMedium,
            "screenTitle" to m3.headlineMedium,
            "headline" to m3.headlineSmall,
            "title" to m3.titleLarge,
            "section" to m3.titleMedium,
            "caps" to m3.labelMedium,
            "button" to m3.labelLarge,
            "rowTitle" to m3.bodyLarge,
            "rowTitleStrong" to m3.titleMedium,
            "body" to m3.bodyLarge,
            "supporting" to m3.bodyMedium,
            "label" to m3.labelLarge,
            "smallLabel" to m3.labelMedium,
            "caption" to m3.bodySmall,
        )
        assertEquals(expected.keys, roles.keys)
        expected.forEach { (name, material) ->
            val role = roles.getValue(name)
            assertEquals("$name size", material.fontSize, role.fontSize)
            assertEquals("$name line height", material.lineHeight, role.lineHeight)
        }
    }

    @Test
    fun weightsAndSpacing() {
        val weights = mapOf(
            "display" to FontWeight.SemiBold,
            "screenTitle" to FontWeight.SemiBold,
            "headline" to FontWeight.SemiBold,
            "title" to FontWeight.SemiBold,
            "section" to FontWeight.SemiBold,
            "caps" to FontWeight.SemiBold,
            "button" to FontWeight.Medium,
            "rowTitle" to FontWeight.Normal,
            "rowTitleStrong" to FontWeight.Medium,
            "body" to FontWeight.Normal,
            "supporting" to FontWeight.Normal,
            "label" to FontWeight.Medium,
            "smallLabel" to FontWeight.Medium,
            "caption" to FontWeight.Normal,
        )
        weights.forEach { (name, weight) ->
            assertEquals("$name weight", weight, roles.getValue(name).fontWeight)
        }
        roles.forEach { (name, role) ->
            val spacing = if (name == "caps") 1.sp else 0.sp
            assertEquals("$name letter spacing", spacing, role.letterSpacing)
        }
    }

    @Test
    fun everyRoleUsesThePickedFont() {
        roles.forEach { (name, role) ->
            assertEquals("$name font", fontFamilyFor(PICKED), role.fontFamily)
        }
    }

    private companion object {
        /** A serif, so the system sans would be a different family. */
        val PICKED = FontPreset.LORA
    }
}
