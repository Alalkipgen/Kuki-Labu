package com.kukilabu

import android.content.res.Configuration
import com.kukilabu.data.prefs.ThemeChoice

/**
 * True when the phone is in dark mode, so Android picked the
 * values-night launch theme.
 */
internal fun splashIsNight(uiMode: Int): Boolean =
    (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

/**
 * True when the launch screen on show is the night one. From Android 13
 * ([sdk] 33) it is the look the app asked for at its last run
 * ([lastLook], see LaunchLook); with none asked for (first run, Legacy
 * Dynamic colour, older Android) the phone's dark mode decides.
 */
internal fun launchIsNight(sdk: Int, lastLook: Boolean?, uiMode: Int): Boolean =
    if (sdk >= 33 && lastLook != null) lastLook else splashIsNight(uiMode)

/**
 * The launch look to ask Android for next time: the style's own light
 * or dark ([darkStyle]), or null to follow the phone's dark mode, as
 * Legacy Dynamic colour itself does.
 */
internal fun nextLaunchLook(choice: ThemeChoice, darkStyle: Boolean): Boolean? =
    if (choice == ThemeChoice.DYNAMIC) null else darkStyle
