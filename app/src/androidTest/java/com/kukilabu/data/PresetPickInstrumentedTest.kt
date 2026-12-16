package com.kukilabu.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.data.prefs.SettingsStore
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.UiVariantOverrides
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Picking the theme preset already in use, in the theme grid or from the
 * lyrics page, keeps its customizations; another preset keeps only the
 * lyrics page's reading choices. Restores the settings it changed.
 */
@RunWith(AndroidJUnit4::class)
class PresetPickInstrumentedTest {
    private val store = SettingsStore(InstrumentationRegistry.getInstrumentation().targetContext.applicationContext)

    @Test
    fun pickingTheThemeInUseKeepsItsCustomizations(): Unit = runBlocking {
        val before = store.settings.first()
        val custom = UiVariantOverrides(accentColor = AccentColorVariant.CORAL, lyricsHeaderStyle = LyricsHeaderStyle.CLASSIC)
        try {
            store.setUiStyle(UiStyle.SOFT_CLAY)
            store.setVariantOverrides(custom)

            store.selectPresetStyle(UiStyle.SOFT_CLAY)
            assertEquals(custom, store.settings.first().variantOverrides)

            store.selectPresetStyle(UiStyle.NORDIC_ZEN)
            val after = store.settings.first()
            assertEquals(UiStyle.NORDIC_ZEN, after.uiStyle)
            assertEquals(custom.readerChoicesOnly(), after.variantOverrides)
        } finally {
            store.setUiStyle(before.uiStyle)
            store.setVariantOverrides(before.variantOverrides)
        }
    }
}
