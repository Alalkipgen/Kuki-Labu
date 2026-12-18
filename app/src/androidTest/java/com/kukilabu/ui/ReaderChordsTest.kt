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
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.ChordPro
import com.kukilabu.domain.ChordSheet
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.ui.reader.LyricLines
import com.kukilabu.ui.reader.LyricTextStyle
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Chords over the lyrics (DESIGN.md, chords): with chords on, each line
 * gains a chord row above its words, and TalkBack still reads only the
 * lyric line (never "G" or "C"). A line without chords keeps its plain
 * spacing, and the reader's own chords show on the lyrics page.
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

    @Test
    fun aLineWithoutChordsKeepsItsPlainSpacing() {
        val lines = listOf("Tonsot tonsot a Pathen", "Hallelujah")
        val oneChorded = listOf(ChordPro.parse("[G]Tonsot tonsot a [C]Pathen")!!, ChordPro.Line("Hallelujah", emptyList()))
        val bothChorded = listOf(oneChorded[0], ChordPro.parse("Halle[D7]lujah")!!)
        var chords by mutableStateOf(bothChorded)
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                Column(Modifier.width(320.dp).testTag(STANZA)) {
                    LyricLines(lines, LyricTextStyle(22.sp, 33.sp, Color.Black, FontWeight.Normal), centered = false, chords = chords)
                }
            }
        }
        composeRule.waitUntilExactlyOneExists(hasContentDescription(lines[1]))
        val bothHeight = composeRule.onNodeWithTag(STANZA).fetchSemanticsNode().boundsInRoot.height
        composeRule.runOnIdle { chords = oneChorded }
        // The unchorded line is plain text again, with no empty chord row over it.
        composeRule.waitUntilExactlyOneExists(hasText(lines[1]))
        composeRule.waitUntilExactlyOneExists(hasContentDescription(lines[0]))
        val oneHeight = composeRule.onNodeWithTag(STANZA).fetchSemanticsNode().boundsInRoot.height
        assertTrue("$oneHeight vs $bothHeight", oneHeight < bothHeight)
    }

    @Test
    fun theReadersOwnChordsShowOnTheLyricsPage() {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        val key = EntryKey("houbungla", 2)
        val firstLine = runBlocking {
            assertNull("startup import failed", container.awaitStartupImport().importError)
            val text = container.repository.hymnByNumber(key.bookId, key.number)!!.text
            val sheet = ChordSheet.blank(text.verses, text.chorus).let { blank ->
                val first = blank.verses[0][0]
                blank.copy(
                    verses = listOf(listOf(first.copy(marks = listOf(ChordPro.Mark(0, "G")))) + blank.verses[0].drop(1)) +
                        blank.verses.drop(1),
                )
            }
            container.repository.saveUserChords(key, ChordSheet.write("G", sheet))
            text.verses[0][0]
        }
        try {
            composeRule.setContent {
                KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                    ReaderScreen(
                        container = container,
                        settings = UserSettings(keepScreenOn = false, showChords = true),
                        bookId = key.bookId,
                        number = key.number,
                        onBack = {},
                        onOpenHymn = { _, _ -> },
                    )
                }
            }
            // The chorded line reads as the verse number and its words (the default
            // Inline verse keeps its number on the line); the chord is not spoken.
            composeRule.waitUntilExactlyOneExists(hasContentDescription("Verse 1, $firstLine"), TIMEOUT_MS)
            assertTrue(composeRule.onAllNodes(hasText("G")).fetchSemanticsNodes().isEmpty())
        } finally {
            runBlocking { container.repository.removeUserChords(key) }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val STANZA = "stanza_under_test"
    }
}
