package com.kukilabu

import android.content.res.Configuration

/**
 * True when the launch screen is the night one (the phone is in dark
 * mode, so Android picked the values-night launch theme).
 */
internal fun splashIsNight(uiMode: Int): Boolean =
    (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
