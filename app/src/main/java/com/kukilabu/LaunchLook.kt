package com.kukilabu

import android.app.Activity
import android.content.Context
import android.content.res.Resources
import android.os.Build
import com.kukilabu.app.R
import com.kukilabu.domain.AppIcon

/**
 * The launch screen's look from Android 13: the app asks Android to show
 * the chosen style's light or dark launch screen, with the app icon's
 * logo (Settings › App icon), next time (setSplashScreenTheme, which
 * Android keeps), and keeps the same answer here so the window behind it
 * matches from the first frame. Neither is backed up (the backup rules
 * include only user data), so the two stay together on a new phone too.
 */
internal object LaunchLook {
    private const val FILE = "launch_look"
    private const val KEY_NIGHT = "night"
    private const val KEY_ICON = "icon"

    /** The look asked for at the last run: true for night, null for none. */
    fun last(context: Context): Boolean? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return if (prefs.contains(KEY_NIGHT)) prefs.getBoolean(KEY_NIGHT, false) else null
    }

    /** The logo asked for at the last run; the Lyre when none was. */
    fun lastIcon(context: Context): AppIcon {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return AppIcon.DEFAULT
        return AppIcon.fromKey(context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_ICON, null))
    }

    /** Asks Android for [night]'s launch screen (null: the phone's) with [icon]'s logo next time. */
    fun ask(activity: Activity, night: Boolean?, icon: AppIcon) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (last(activity) == night && lastIcon(activity) == icon) return
        activity.splashScreen.setSplashScreenTheme(splashTheme(night, icon))
        val editor = activity.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
        if (night == null) editor.remove(KEY_NIGHT) else editor.putBoolean(KEY_NIGHT, night)
        editor.putString(KEY_ICON, icon.key)
        editor.apply()
    }

    /**
     * The launch theme for [night] and [icon]. The Lyre's are the
     * manifest's launch theme (Resources.ID_NULL puts it back) and its two
     * fixed looks; Book & Music's are the same three with its logo.
     */
    private fun splashTheme(night: Boolean?, icon: AppIcon): Int = when (icon) {
        AppIcon.LYRE -> when (night) {
            null -> Resources.ID_NULL
            true -> R.style.Theme_KukiLabu_SplashNight
            false -> R.style.Theme_KukiLabu_SplashDay
        }
        AppIcon.BOOK_MUSIC -> when (night) {
            null -> R.style.Theme_KukiLabu_Starting_BookMusic
            true -> R.style.Theme_KukiLabu_SplashNight_BookMusic
            false -> R.style.Theme_KukiLabu_SplashDay_BookMusic
        }
    }
}
