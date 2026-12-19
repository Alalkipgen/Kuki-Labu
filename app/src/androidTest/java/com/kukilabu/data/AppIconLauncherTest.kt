package com.kukilabu.data

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.AppIconStore
import com.kukilabu.domain.AppIcon
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Settings › App icon on a real phone: once the launcher takes the pick,
 * the app has exactly one launcher entry, the picked icon's — the
 * manifest's alias names, and switching them, really work. No screen is
 * open, as when the reader has left the app.
 */
@RunWith(AndroidJUnit4::class)
class AppIconLauncherTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = (context.applicationContext as KukiLabuApp).container.appIcon

    /** The class names of the app's launcher entries, as the launcher lists them. */
    @Suppress("DEPRECATION") // queryIntentActivities(Intent, Int): the flags overload is API 33+.
    private fun launcherEntries(): List<String> {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        return context.packageManager.queryIntentActivities(launcher, 0).map { it.activityInfo.name }
    }

    @Test
    fun theLauncherListsOnlyThePickedIcon() {
        val before = store.chosen.value
        try {
            for (icon in listOf(AppIcon.BOOK_MUSIC, AppIcon.LYRE)) {
                store.choose(icon)
                store.applyToLauncher()
                assertEquals(icon.name, listOf(AppIconStore.launcherEntry(icon)), launcherEntries())
            }
        } finally {
            store.choose(before)
            store.applyToLauncher()
        }
    }
}
