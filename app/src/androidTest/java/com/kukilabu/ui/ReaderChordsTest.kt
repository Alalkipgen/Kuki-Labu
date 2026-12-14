package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
 * Chords over the lyrics (DESIGN.md, chords): with chords on, each line
 * gains a chord row above its words, and TalkBack still reads only the
 * lyric line (never "G" or "C").
 */
@RunWith(AndroidJUnit4::class)
class ReaderChordsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var showChords by mutableStateOf(false)

    @Test
    fun chordsSitOverTheWordsAndTalkBackReadsOnlyTheLyrics() {
        val lines = listOf("Tonsot tonsot a Pathen", "Hallelujah")
        val chords = listOf("[G]Tonsot tonsot a [C]Pathen", "Halle[D7]lujah").map { ChordPro.parse(it)!! }
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                Column(Modifier.width(320.dp).testTag(STANZA)) {
                    LyricLines(
                        lines = lines,
                        text = LyricTextStyle(22.sp, 33.sp, Color.Black, FontWeight.Normal),
                        centered = false,
                        chords = if (showChords) chords else null,
                        chordColor = Color.Blue,
                    )
                }
            }
        }
        composeRule.waitUntilExactlyOneExists(hasText(lines[0]))
        val plainHeight = composeRule.onNodeWithTag(STANZA).fetchSemanticsNode().boundsInRoot.height

        composeRule.runOnIdle { showChords = true }
        composeRule.waitUntilExactlyOneExists(hasContentDescription(lines[0]))
        composeRule.waitUntilExactlyOneExists(hasContentDescription(lines[1]))
        listOf("G", "C", "D7").forEach { chord ->
            assertTrue("TalkBack would read the chord $chord", composeRule.onAllNodes(hasText(chord)).fetchSemanticsNodes().isEmpty())
        }
        val chordHeight = composeRule.onNodeWithTag(STANZA).fetchSemanticsNode().boundsInRoot.height
        assertTrue("no chord rows: $chordHeight vs $plainHeight", chordHeight > plainHeight * 1.3f)
    }

    private companion object {
        const val STANZA = "stanza_under_test"
    }
}
