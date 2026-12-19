package com.kukilabu.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.kukilabu.data.prefs.UiStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Dialogs and the controls on them, in every style: the dialog is opaque,
 * an empty field's edge and an off switch read on it, and a red or a
 * not-yet-pressable button keeps a readable label.
 */
class ControlColorsTest {

    private val styles = UiStyle.entries.map(::styleSpecFor)

    @Test
    fun everyStylesDialogIsOpaque() {
        styles.forEach { s ->
            assertEquals("${s.style}: the dialog shows the page through it", 1f, s.dialogFill().alpha, 0f)
        }
    }

    @Test
    fun liquidGlassDialogIsTheFrostedSheetOverTheDimmedPage() {
        // The sample's #EBEFF6: the near-opaque sheet over the page at 60 % dim.
        val fill = styleSpecFor(UiStyle.LIQUID_GLASS).dialogFill()
        assertEquals(0xEB / 255f, fill.red, 1.5f / 255f)
        assertEquals(0xEF / 255f, fill.green, 1.5f / 255f)
        assertEquals(0xF6 / 255f, fill.blue, 1.5f / 255f)
    }

    @Test
    fun dialogTextReadsOnEveryDialog() {
        styles.forEach { s ->
            val ratio = contrastRatio(s.colors.onSurface, s.dialogFill())
            assertTrue("${s.style}: dialog text is %.2f:1".format(ratio), ratio >= 7f)
        }
    }

    @Test
    fun anEmptyFieldsEdgeReadsOnEveryDialog() {
        styles.forEach { s ->
            val dialog = s.dialogFill()
            val ratio = contrastRatio(s.restingOutline().compositeOver(dialog), dialog)
            assertTrue("${s.style}: a resting field edge is %.2f:1".format(ratio), ratio >= BOUNDARY_CONTRAST)
        }
    }

    @Test
    fun liquidGlassAndAmoledMintTakeTheSamplesOutline() {
        assertEquals(Color(0xFF64748B), styleSpecFor(UiStyle.LIQUID_GLASS).restingOutline())
        assertEquals(Color(0xFF7AA393), styleSpecFor(UiStyle.AMOLED_MINT).restingOutline())
    }

    @Test
    fun anOffSwitchsThumbReadsOnItsTrackOnLiquidGlassAndAmoledMint() {
        listOf(UiStyle.LIQUID_GLASS, UiStyle.AMOLED_MINT).map(::styleSpecFor).forEach { s ->
            val dialog = s.dialogFill()
            val track = (s.switchOffTrack ?: s.colors.surfaceContainerHighest).compositeOver(dialog)
            val ratio = contrastRatio(s.restingOutline(), track)
            assertTrue("${s.style}: off thumb on track is %.2f:1".format(ratio), ratio >= BOUNDARY_CONTRAST)
        }
    }

    @Test
    fun aRedButtonsLabelReadsInEveryStyle() {
        styles.forEach { s ->
            val red = if (s.isDark) s.colors.error else Color(0xFFD5281B)
            val ratio = contrastRatio(s.onDangerFill(), red)
            assertTrue("${s.style}: Delete on red is %.2f:1".format(ratio), ratio >= 4.5f)
        }
    }

    @Test
    fun aDarkStylesRedButtonUsesTheDarkOnErrorTone() {
        val amoled = styleSpecFor(UiStyle.AMOLED_MINT)
        assertEquals(amoled.colors.onError, amoled.onDangerFill())
        assertEquals(Color.White, styleSpecFor(UiStyle.LIQUID_GLASS).onDangerFill())
    }

    @Test
    fun aButtonThatCannotBePressedYetIsQuietButLegible() {
        styles.forEach { s ->
            val pill = s.disabledFill().compositeOver(s.dialogFill())
            val ratio = contrastRatio(s.disabledContent().compositeOver(pill), pill)
            assertTrue("${s.style}: disabled label is %.2f:1".format(ratio), ratio >= 2f)
            assertTrue("${s.style}: disabled label is as loud as text", ratio < contrastRatio(s.colors.onSurface, pill))
        }
    }

    @Test
    fun wallpaperColoursDropTheStylesControlOutline() {
        val dynamic = styleSpecFor(UiStyle.LIQUID_GLASS).withDynamicColors(
            darkColorScheme(background = Color(0xFF111318), surfaceContainerHigh = Color(0xFF282A2F)),
            dark = true,
        )
        assertNull(dynamic.controlOutline)
        assertNull(dynamic.switchOffTrack)
    }
}
