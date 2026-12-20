package com.kukilabu

import android.content.pm.PackageManager
import com.kukilabu.data.prefs.AppIconStore
import com.kukilabu.domain.AppIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.DataInputStream
import java.io.File

/**
 * Settings › App icon: every icon is a launcher entry of its own (an
 * activity-alias of MainActivity) with its icon and shortcuts, only the
 * Lyre's starts on, and the Lyre icon has every layer and size Android
 * asks for. Checked as text, like the backup rules.
 */
class AppIconManifestTest {

    private fun repoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "settings.gradle.kts").isFile) return dir
            dir = dir.parentFile
        }
        throw AssertionError("repo root not found from ${System.getProperty("user.dir")}")
    }

    private val main by lazy { File(repoRoot(), "app/src/main") }
    private val manifest by lazy { File(main, "AndroidManifest.xml").readText() }

    private fun entry(icon: AppIcon): String {
        val name = manifest.indexOf("android:name=\"${AppIconStore.launcherEntry(icon)}\"")
        assertTrue("no launcher entry for $icon", name >= 0)
        val start = manifest.lastIndexOf("<activity-alias", name)
        return manifest.substring(start, manifest.indexOf("</activity-alias>", name))
    }

    /** The launcher icon and shortcut file each entry shows. */
    private val looks = mapOf(
        AppIcon.LYRE to ("@mipmap/ic_launcher_lyre" to "shortcuts"),
        AppIcon.BOOK_MUSIC to ("@mipmap/ic_launcher" to "shortcuts_book_music"),
    )

    @Test
    fun eachIconIsALauncherEntryAndOnlyTheLyreStartsOn() {
        for (icon in AppIcon.entries) {
            val entry = entry(icon)
            assertTrue(icon.name, entry.contains("android:targetActivity=\"com.kukilabu.MainActivity\""))
            assertTrue(icon.name, entry.contains("android:exported=\"true\""))
            assertTrue(icon.name, entry.contains("<action android:name=\"android.intent.action.MAIN\" />"))
            assertTrue(icon.name, entry.contains("<category android:name=\"android.intent.category.LAUNCHER\" />"))
            assertTrue(icon.name, entry.contains("android:enabled=\"${icon == AppIcon.DEFAULT}\""))
        }
        // MainActivity itself is no launcher entry, or the phone would show two icons.
        val activity = manifest.substringAfter("android:name=\"com.kukilabu.MainActivity\"").substringBefore("</activity>")
        assertFalse(activity.contains("android.intent.category.LAUNCHER"))
        assertFalse(activity.contains("android.app.shortcuts"))
    }

    @Test
    fun eachEntryShowsItsIconAndShortcutsWithIt() {
        val shortcutTexts = looks.map { (icon, look) ->
            val (mipmap, shortcuts) = look
            val entry = entry(icon)
            assertTrue(icon.name, entry.contains("android:icon=\"$mipmap\""))
            assertTrue(icon.name, entry.contains("android:roundIcon=\"${mipmap}_round\""))
            assertTrue(icon.name, entry.contains("android:resource=\"@xml/$shortcuts\""))
            val text = File(main, "res/xml/$shortcuts.xml").readText()
            assertEquals("$shortcuts: every shortcut shows $mipmap", 2, text.split("android:icon=\"$mipmap\"").size - 1)
            text.substringAfter("<shortcuts").replace(mipmap, "ICON")
        }
        assertEquals("the two shortcut files differ only in their icon", 1, shortcutTexts.toSet().size)
    }

    @Test
    fun theDevBuildHasEachShortcutFileForItsOwnPackage() {
        // The dev build's package has the .dev suffix; its shortcuts must
        // open it, not the release app, and otherwise be the same.
        val debug = File(main.parentFile, "debug")
        for ((_, shortcuts) in looks.values) {
            val release = File(main, "res/xml/$shortcuts.xml").readText().substringAfter("<shortcuts")
            val dev = File(debug, "res/xml/$shortcuts.xml").readText().substringAfter("<shortcuts")
            val forDev = release.replace(
                "android:targetPackage=\"com.kukilabu.app\"",
                "android:targetPackage=\"com.kukilabu.app.dev\"",
            )
            assertEquals(shortcuts, forDev, dev)
        }
    }

    @Test
    fun theLauncherEntryIsOnOnlyForThePickedIcon() {
        // Never switched: the manifest's own state, where only the Lyre is on.
        assertTrue(AppIconStore.isOn(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, AppIcon.LYRE))
        assertFalse(AppIconStore.isOn(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, AppIcon.BOOK_MUSIC))
        for (icon in AppIcon.entries) {
            assertTrue(AppIconStore.isOn(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, icon))
            assertFalse(AppIconStore.isOn(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, icon))
        }
    }

    /** A PNG's width and height, from its header. */
    private fun pngSize(file: File): Pair<Int, Int> = DataInputStream(file.inputStream()).use {
        it.skipBytes(16)
        it.readInt() to it.readInt()
    }

    @Test
    fun theLyreIconHasEveryLayerAndSize() {
        for (name in listOf("ic_launcher_lyre", "ic_launcher_lyre_round")) {
            val adaptive = File(main, "res/mipmap-anydpi-v26/$name.xml").readText()
            for (layer in listOf("background", "foreground", "monochrome")) {
                assertTrue("$name $layer", adaptive.contains("android:drawable=\"@drawable/ic_launcher_lyre_$layer\""))
            }
        }
        val scales = mapOf("mdpi" to 1.0, "hdpi" to 1.5, "xhdpi" to 2.0, "xxhdpi" to 3.0, "xxxhdpi" to 4.0)
        for ((density, scale) in scales) {
            // The adaptive foreground is 108 dp; Android 7.x's square and round icons are 48 dp.
            val foreground = (108 * scale).toInt()
            assertEquals(density, foreground to foreground, pngSize(File(main, "res/drawable-$density/ic_launcher_lyre_foreground.png")))
            val legacy = (48 * scale).toInt()
            for (name in listOf("ic_launcher_lyre", "ic_launcher_lyre_round")) {
                assertEquals("$density $name", legacy to legacy, pngSize(File(main, "res/mipmap-$density/$name.png")))
            }
        }
    }
}
