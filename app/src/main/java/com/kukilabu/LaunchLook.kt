package com.kukilabu

import android.app.Activity
import android.content.Context
import android.content.res.Resources
import android.os.Build
import com.kukilabu.app.R

/**
 * The launch screen's look from Android 13: the app asks Android to show
 * the chosen style's light or dark launch screen next time
 * (setSplashScreenTheme, which Android keeps), and keeps the same answer
 * here so the window behind it matches from the first frame. Neither is
 * backed up (the backup rules include only user data), so the two stay
 * together on a new phone too.
 */
internal object LaunchLook {
    private const val FILE = "launch_look"
    private const val KEY_NIGHT = "night"

    /** The look asked for at the last run: true for night, null for none. */
    fun last(context: Context): Boolean? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return if (prefs.contains(KEY_NIGHT)) prefs.getBoolean(KEY_NIGHT, false) else null
    }

    /** Asks Android for [night]'s launch screen next time (null: the phone's). */
    fun ask(activity: Activity, night: Boolean?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || last(activity) == night) return
        activity.splashScreen.setSplashScreenTheme(
            when (night) {
                null -> Resources.ID_NULL
                true -> R.style.Theme_KukiLabu_SplashNight
                false -> R.style.Theme_KukiLabu_SplashDay
            },
        )
        val editor = activity.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
        if (night == null) editor.remove(KEY_NIGHT) else editor.putBoolean(KEY_NIGHT, night)
        editor.apply()
    }
}
