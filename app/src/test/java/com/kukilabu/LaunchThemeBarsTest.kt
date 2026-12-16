package com.kukilabu

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The launch theme's navigation bar keeps its buttons readable. A theme
 * can ask for dark navigation buttons only from Android 8.1 (API 27), so
 * the base theme (Android 7.0–8.0, white buttons) must not put the bar
 * on the light splash sky; values-v27 and later do, with dark buttons.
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
