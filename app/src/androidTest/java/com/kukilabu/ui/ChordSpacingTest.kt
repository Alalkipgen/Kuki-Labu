package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.ChordPro
import com.kukilabu.domain.LyricsVerseStyle
import com.kukilabu.ui.reader.LyricLines
import com.kukilabu.ui.reader.LyricTextStyle
import com.kukilabu.ui.reader.StyledVerse
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A chorded line's spacing (DESIGN.md, chords): the verse number stays on
 * the first sung line's words with chords on or off, and the space opens
 * after each chord + lyric pair rather than between a chord and its words.
 */
@RunWith(AndroidJUnit4::class)
class ChordSpacingTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val lines = listOf("Tonsot a Pathen", "Hallelujah")
    private val chords = listOf("[G]Tonsot a [C]Pathen", "Halle[D7]lujah").map { ChordPro.parse(it)!! }
    private val text = LyricTextStyle(22.sp, 1.5.em, Color.Black, FontWeight.Normal)

    private fun setVerse(style: LyricsVerseStyle, showChords: () -> Boolean) {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                Column(Modifier.width(320.dp)) {
                    StyledVerse(
                        style = style,
                        number = 1,
                        lines = lines,
                        text = text,
                        accentColor = Color.Blue,
                        metaColor = Color.DarkGray,
                        pageColor = Color.White,
                        verseCount = 3,
                        chords = if (showChords()) chords else null,
                    )
                }
            }
        }
    }

    @Test
    fun theInlineNumberStaysOnTheFirstLyricLine() {
        var showChords by mutableStateOf(false)
        setVerse(LyricsVerseStyle.INLINE) { showChords }
        val number = hasContentDescription("Verse 1")
        composeRule.waitUntilExactlyOneExists(hasText(lines[0]))
        // In the first line's indent, on its line.
        assertCentred(bounds(number).center.y, bounds(hasText(lines[0])).center.y)
        assertEquals("number at the line's start", bounds(hasText(lines[0])).left, bounds(number).left, px(1f))

        composeRule.runOnIdle { showChords = true }
        // With chords it is read with the line, and sits on the lyric row: the line is no taller than a chorded line.
        val first = hasContentDescription("Verse 1, ${lines[0]}")
        composeRule.waitUntilExactlyOneExists(first)
        assertEquals("number adds no row", bounds(hasContentDescription(lines[1])).height, bounds(first).height, px(1f))
    }

    @Test
    fun theDropNumeralHangsBesideTheVerseAndFollowsTheChords() {
        var showChords by mutableStateOf(false)
        setVerse(LyricsVerseStyle.DROP) { showChords }
        val numeral = hasContentDescription("Verse 1")
        composeRule.waitUntilExactlyOneExists(hasText(lines[0]))
        val plain = bounds(numeral)
        val firstLine = bounds(hasText(lines[0]))
        assertTrue("numeral beside the verse", plain.right <= firstLine.left)
        assertTrue("numeral two lines deep", plain.bottom > firstLine.bottom)

        composeRule.runOnIdle { showChords = true }
        composeRule.waitUntilExactlyOneExists(hasContentDescription(lines[0]))
        // It moves down with the first lyric, under its chord row.
        assertTrue("numeral under the chord row", bounds(numeral).top - plain.top > px(22f * 0.4f))
    }

    @Test
    fun theSpaceOpensAfterTheLyricNotOverIt() {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                Column(Modifier.width(320.dp)) {
                    LyricLines(lines, text, centered = false, chords = chords)
                }
            }
        }
        composeRule.waitUntilExactlyOneExists(hasContentDescription(lines[1]))
        val first = bounds(hasContentDescription(lines[0]))
        val second = bounds(hasContentDescription(lines[1]))
        // Chord row (0.72 em × 1.15, less 0.12 em it reaches into the lyric) over a 1.25 em lyric.
        assertEquals("chorded line height", px(22f * (0.72f * 1.15f - 0.12f + 1.25f)), first.height, px(1.5f))
        // 0.55 em after it at line height 1.5: the lyric's leading beyond 1.25 em, and 0.3 em more.
        assertEquals("gap after a chorded line", px(22f * 0.55f), second.top - first.bottom, px(1.5f))
        assertTrue("a chord row cramped under the line above", second.top - first.bottom > px(22f * 0.4f))
    }

    private fun bounds(matcher: SemanticsMatcher): Rect =
        composeRule.onNode(matcher).fetchSemanticsNode().boundsInRoot

    private fun px(dp: Float): Float = with(composeRule.density) { dp.dp.toPx() }

    private fun assertCentred(number: Float, lyric: Float) =
        assertEquals("number centre vs first lyric line centre", lyric, number, px(2f))
}
