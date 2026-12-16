package com.kukilabu

import android.content.res.Configuration
import com.kukilabu.data.prefs.ThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The launch theme's navigation bar keeps its buttons readable. A theme
 * can ask for dark navigation buttons only from Android 8.1 (API 27), so
 * the base theme (Android 7.0–8.0, white buttons) must not put the bar
 * on the light splash sky; values-v27 and later do, with dark buttons.
 * A phone in dark mode gets the night launch screen: night blue with
 * light bar icons, the logo on its own light sky in a round disc.
 * Checked as text, like the backup rules.
 */
class LaunchThemeBarsTest {

    private fun repoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "test-data/golden-search.tsv").isFile) return dir
            dir = dir.parentFile
        }
        throw AssertionError("repo root not found from ${System.getProperty("user.dir")}")
    }

    private fun startingTheme(values: String): String {
        val f = File(repoRoot(), "app/src/main/res/$values/themes.xml")
        assertTrue("missing ${f.path}", f.isFile)
        return f.readText().substringAfter("<style name=\"Theme.KukiLabu.Starting\"").substringBefore("</style>")
    }

    private fun item(theme: String, name: String): String? =
        Regex("<item name=\"android:$name\">([^<]*)</item>").find(theme)?.groupValues?.get(1)

    @Test
    fun inDarkModeTheLaunchScreenIsNightBlueWithLightBarIcons() {
        for (values in listOf("values-night", "values-night-v31")) {
            val theme = startingTheme(values)
            assertEquals("$values status bar", "@color/launch_night", item(theme, "statusBarColor"))
            assertEquals("$values navigation bar", "@color/launch_night", item(theme, "navigationBarColor"))
            assertEquals("$values status bar icons", "false", item(theme, "windowLightStatusBar"))
            assertFalse("$values asks for dark navigation buttons", item(theme, "windowLightNavigationBar") == "true")
        }
        val system = startingTheme("values-night-v31")
        assertEquals("@color/launch_night", item(system, "windowBackground"))
        assertEquals("@color/launch_night", item(system, "windowSplashScreenBackground"))
        assertEquals("@drawable/ic_launcher_foreground", item(system, "windowSplashScreenAnimatedIcon"))
        assertEquals(
            "the logo keeps its light sky behind it on Android 12+",
            "@color/ic_launcher_background",
            item(system, "windowSplashScreenIconBackgroundColor"),
        )
    }

    @Test
    fun beforeAndroid12TheNightSplashKeepsTheLogoOnItsSky() {
        assertEquals("@drawable/splash", item(startingTheme("values-night"), "windowBackground"))
        val splash = File(repoRoot(), "app/src/main/res/drawable-night/splash.xml").readText()
        val night = splash.indexOf("@color/launch_night")
        val sky = splash.indexOf("@color/ic_launcher_background")
        val logo = splash.indexOf("@drawable/ic_launcher_foreground")
        assertTrue("night blue first, then the sky disc, then the logo", night in 0 until sky && sky < logo)
        assertTrue("the sky disc is round", splash.contains("android:shape=\"oval\""))
    }

    private fun style(values: String, name: String): String {
        val f = File(repoRoot(), "app/src/main/res/$values/themes.xml")
        val text = f.readText()
        assertTrue("$name missing from ${f.path}", text.contains("<style name=\"$name\""))
        return text.substringAfter("<style name=\"$name\"").substringBefore("</style>")
    }

    private fun items(theme: String): Map<String, String> =
        Regex("<item name=\"android:(\\w+)\">([^<]*)</item>").findAll(theme)
            .associate { it.groupValues[1] to it.groupValues[2] }

    @Test
    fun theLaunchScreensAskedForByStyleMatchThePhoneOnes() {
        assertEquals(items(startingTheme("values-v31")), items(style("values-v31", "Theme.KukiLabu.SplashDay")))
        assertEquals(items(startingTheme("values-night-v31")), items(style("values-v31", "Theme.KukiLabu.SplashNight")))
    }

    @Test
    fun fromAndroid13TheLaunchLookFollowsTheStyle() {
        val dark = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL
        val light = Configuration.UI_MODE_NIGHT_NO or Configuration.UI_MODE_TYPE_NORMAL
        // Android 13+: the look asked for at the last run, whatever the phone's mode.
        assertFalse(launchIsNight(33, lastLook = false, uiMode = dark))
        assertTrue(launchIsNight(36, lastLook = true, uiMode = light))
        // None asked for yet, or older Android: the phone's mode.
        assertTrue(launchIsNight(33, lastLook = null, uiMode = dark))
        assertFalse(launchIsNight(33, lastLook = null, uiMode = light))
        assertTrue(launchIsNight(32, lastLook = false, uiMode = dark))
        assertFalse(launchIsNight(24, lastLook = true, uiMode = light))
        // The style's own light or dark is asked for; Legacy Dynamic colour follows the phone.
        assertEquals(true, nextLaunchLook(ThemeChoice.SYSTEM, darkStyle = true))
        assertEquals(false, nextLaunchLook(ThemeChoice.SYSTEM, darkStyle = false))
        assertEquals(null, nextLaunchLook(ThemeChoice.DYNAMIC, darkStyle = true))
    }

    @Test
    fun theSplashBarIconsFollowDarkMode() {
        assertTrue(splashIsNight(Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL))
        assertFalse(splashIsNight(Configuration.UI_MODE_NIGHT_NO or Configuration.UI_MODE_TYPE_NORMAL))
        assertFalse(splashIsNight(Configuration.UI_MODE_NIGHT_UNDEFINED))
    }

    @Test
    fun beforeApi27TheNavigationBarIsNotTheLightSky() {
        val base = startingTheme("values")
        assertFalse(
            "white navigation buttons would vanish on the light sky before API 27",
            base.contains("<item name=\"android:navigationBarColor\">@color/ic_launcher_background</item>"),
        )
    }

    @Test
    fun fromApi27TheSkyBarHasDarkButtons() {
        for (values in listOf("values-v27", "values-v31")) {
            val theme = startingTheme(values)
            if (theme.contains("<item name=\"android:navigationBarColor\">@color/ic_launcher_background</item>")) {
                assertTrue(
                    "$values puts the navigation bar on the sky without dark buttons",
                    theme.contains("<item name=\"android:windowLightNavigationBar\">true</item>"),
                )
            }
        }
    }
}
