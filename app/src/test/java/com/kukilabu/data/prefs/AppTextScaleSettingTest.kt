package com.kukilabu.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Test

/** Settings › App text size: four steps, 100 % until chosen, and only a step is read back. */
class AppTextScaleSettingTest {

    @Test fun theStepsAreNinetyToOneThirty() {
        assertEquals(listOf(90, 100, 115, 130), UserSettings.APP_TEXT_SCALES)
        assertEquals(100, UserSettings().appTextScalePercent)
    }

    @Test fun onlyAStepIsReadBack() {
        assertEquals(100, UserSettings.appTextScaleFromStored(null))
        assertEquals(115, UserSettings.appTextScaleFromStored(115))
        assertEquals(90, UserSettings.appTextScaleFromStored(90))
        assertEquals(100, UserSettings.appTextScaleFromStored(120))
        assertEquals(100, UserSettings.appTextScaleFromStored(0))
    }
}
