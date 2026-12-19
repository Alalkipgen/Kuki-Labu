package com.kukilabu.data.prefs

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.kukilabu.domain.AppIcon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Settings › App icon: which icon this phone's launcher shows. Each icon
 * is its own launcher entry, an activity-alias of MainActivity in the
 * manifest, and exactly one is on. The pick is kept on this phone only —
 * not in the backup or Drive sync, since another phone keeps its own
 * launcher (see docs/DECISIONS.md) — and the launcher follows it when the
 * reader leaves the app ([applyToLauncher], from MainActivity.onStop):
 * switching launcher entries while the app is on screen can close it on
 * some phones.
 */
class AppIconStore(private val context: Context) {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val _chosen = MutableStateFlow(AppIcon.fromKey(prefs.getString(KEY, null)))

    /** The icon picked here; the Lyre until another is picked. */
    val chosen: StateFlow<AppIcon> = _chosen.asStateFlow()

    fun choose(icon: AppIcon) {
        prefs.edit().putString(KEY, icon.key).apply()
        _chosen.value = icon
    }

    /**
     * Turns the picked icon's launcher entry on and the others off — the
     * new one first, so the launcher never goes without the app. Entries
     * already right are left alone, so a visit that changed nothing
     * changes nothing; the app keeps running (DONT_KILL_APP).
     */
    fun applyToLauncher() {
        val chosen = _chosen.value
        val pm = context.packageManager
        for (icon in listOf(chosen) + AppIcon.entries.filter { it != chosen }) {
            val entry = ComponentName(context.packageName, launcherEntry(icon))
            val on = icon == chosen
            runCatching {
                if (isOn(pm.getComponentEnabledSetting(entry), icon) != on) {
                    val state = if (on) {
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    } else {
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    }
                    pm.setComponentEnabledSetting(entry, state, PackageManager.DONT_KILL_APP)
                }
            }.onFailure { Log.w(LOG_TAG, "launcher entry ${entry.className} not switched", it) }
        }
    }

    companion object {
        private const val FILE = "app_icon"
        private const val KEY = "icon"
        private const val LOG_TAG = "KukiLabu"

        /** The manifest's launcher entry (activity-alias) that shows [icon]. */
        fun launcherEntry(icon: AppIcon): String = when (icon) {
            AppIcon.LYRE -> "com.kukilabu.LauncherLyre"
            AppIcon.BOOK_MUSIC -> "com.kukilabu.LauncherBookMusic"
        }

        /**
         * Whether a launcher entry in [state] is on. Left at the manifest's
         * own state, only the default icon's entry is (the manifest turns
         * that one on and the others off).
         */
        fun isOn(state: Int, icon: AppIcon): Boolean = when (state) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> icon == AppIcon.DEFAULT
            else -> false
        }
    }
}
