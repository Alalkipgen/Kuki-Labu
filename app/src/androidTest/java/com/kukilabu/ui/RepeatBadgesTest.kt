package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.ChordPro
import com.kukilabu.ui.reader.LyricLines
import com.kukilabu.ui.reader.LyricTextStyle
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Repeat marks in the lyrics (D-202): "(n)" is drawn as a ×n pill, with or
 * without chords, and TalkBack says it in words ("repeat 3 times"), never
 * "(3)". A repeated group's first and last lines say where it starts and ends.
 */
@RunWith(AndroidJUnit4::class)
class RepeatBadgesTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val text = LyricTextStyle(22.sp, 33.sp, Color.Black, FontWeight.Normal)

    private fun setLines(lines: List<String>, chords: List<ChordPro.Line>? = null) {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                Column(Modifier.width(320.dp)) {
                    LyricLines(lines, text, centered = false, chords = chords, chordColor = Color.Blue)
                }
            }
        }
    }

    private fun assertNoWrittenMark() {
        assertTrue(
            "a mark is read as written",
            composeRule.onAllNodes(hasText("(3)", substring = true)).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun aMarkIsReadInWords() {
        setLines(listOf("Hossana (3) Chungnung", "Hallelujah"))
        composeRule.waitUntilExactlyOneExists(hasContentDescription("Hossana, repeat 3 times, Chungnung"))
        composeRule.waitUntilExactlyOneExists(hasText("Hallelujah"))
        assertNoWrittenMark()
    }

    @Test
    fun aMarkInAChordedLineIsReadInWords() {
        val lines = listOf("Hossana (3) Chungnung")
        setLines(lines, chords = listOf(ChordPro.parse("[G]Hossana (3) [C]Chungnung")!!))
        composeRule.waitUntilExactlyOneExists(hasContentDescription("Hossana, repeat 3 times, Chungnung"))
        assertNoWrittenMark()
        listOf("G", "C").forEach { chord ->
            assertTrue("TalkBack would read the chord $chord", composeRule.onAllNodes(hasText(chord)).fetchSemanticsNodes().isEmpty())
        }
    }

    @Test
    fun aGroupSaysWhereItStartsAndEnds() {
        setLines(listOf("Vo Pathen", "{Hiche Pathen nipha hi,", "Van tonsot ol kihetna.} (2)"))
        composeRule.waitUntilExactlyOneExists(hasText("Vo Pathen"))
        composeRule.waitUntilExactlyOneExists(hasContentDescription("repeat starts, Hiche Pathen nipha hi,"))
        composeRule.waitUntilExactlyOneExists(hasContentDescription("Van tonsot ol kihetna., repeat ends, 2 times"))
        assertTrue(
            "a brace is drawn",
            composeRule.onAllNodes(hasText("{", substring = true)).fetchSemanticsNodes().isEmpty(),
        )
    }
}
