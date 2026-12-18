package com.kukilabu.data.prefs

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings › Show & hide: every switch starts on but Show Hymn of the Day. */
class ShowHideDefaultsTest {

    @Test fun theLyricsPageSwitchesStartOn() {
        val settings = UserSettings()
        assertTrue(settings.keepScreenOn)
        assertTrue(settings.showSolfa)
        assertTrue(settings.showChords)
        assertTrue(settings.repeatChorusFull)
    }

    @Test fun homeShowsTheContinueCardButNotTheHymnOfTheDay() {
        val home = UserSettings().variantOverrides
        assertTrue(home.showContinueCard)
        assertFalse(home.showHymnOfDay)
    }
}
