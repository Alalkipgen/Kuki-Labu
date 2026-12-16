package com.kukilabu.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.data.prefs.SettingsStore
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.ListDensityVariant
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.UiVariantOverrides
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Picking the theme preset already in use, in the theme grid or from the
 * lyrics page, keeps its customizations; another preset keeps the lyrics
 * page's reading choices and the list density, and its Undo brings the
 * old theme and customizations back. Restores the settings it changed.
 */
@RunWith(AndroidJUnit4::class)
class PresetPickInstrumentedTest {
    private val store = SettingsStore(InstrumentationRegistry.getInstrumentation().targetContext.applicationContext)

    @Test
    fun pickingTheThemeInUseKeepsItsCustomizations(): Unit = runBlocking {
        val before = store.settings.first()
        val custom = UiVariantOverrides(
            accentColor = AccentColorVariant.CORAL,
            lyricsHeaderStyle = LyricsHeaderStyle.CLASSIC,
            listDensity = ListDensityVariant.COMPACT,
        )
        try {
            store.setUiStyle(UiStyle.SOFT_CLAY)
            store.setVariantOverrides(custom)

            assertNull(store.selectPresetStyle(UiStyle.SOFT_CLAY))
            assertEquals(custom, store.settings.first().variantOverrides)

            val undo = store.selectPresetStyle(UiStyle.NORDIC_ZEN)
            assertNotNull(undo)
            val after = store.settings.first()
            assertEquals(UiStyle.NORDIC_ZEN, after.uiStyle)
            assertEquals(custom.keptAcrossPresets(), after.variantOverrides)
            assertEquals(ListDensityVariant.COMPACT, after.variantOverrides.listDensity)

            // Nothing left to reset: no Undo.
            assertNull(store.selectPresetStyle(UiStyle.LIQUID_GLASS))

            store.undoPresetPick(undo!!)
            val undone = store.settings.first()
            assertEquals(UiStyle.SOFT_CLAY, undone.uiStyle)
            assertEquals(custom, undone.variantOverrides)
        } finally {
            store.setUiStyle(before.uiStyle)
            store.setVariantOverrides(before.variantOverrides)
        }
    }
}
