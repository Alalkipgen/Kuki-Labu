package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.ChordPro
import com.kukilabu.domain.ChordSheet
import com.kukilabu.ui.reader.CHORD_DELETE_TEST_TAG
import com.kukilabu.ui.reader.ChordEditor
import com.kukilabu.ui.reader.LyricTextStyle
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The chord editor (DESIGN.md, chords): a tap on a word opens the chord
 * sheet; nothing is saved until OK, which hands the chord and its key
 * back at once; a key alone means its I chord; × cancels; Remove clears
 * the word; Delete in the bar asks first, then removes every chord.
 */
@RunWith(AndroidJUnit4::class)
class ChordEditorTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val verses = listOf(listOf("Vo Pathen chungnung pen", "kahinvah choije,"))
    private val saved = mutableListOf<Pair<String?, ChordPro.Hymn>>()
    private var hasOwn by mutableStateOf(false)
    private var deleted = 0
    private var done = false

    private fun show(key: String?, bookHasChords: Boolean = false) {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                ChordEditor(
                    initial = ChordSheet.blank(verses, null),
                    initialKey = key,
                    hasOwnChords = hasOwn,
                    bookHasChords = bookHasChords,
                    text = LyricTextStyle(22.sp, 33.sp, Color.Black, FontWeight.Normal),
                    chordColor = Color.Blue,
                    onChange = { k, chords -> saved += k to chords },
                    onDeleteAll = { deleted++ },
                    onDone = { done = true },
                )
            }
        }
    }

    private fun open(word: String) {
        composeRule.onNodeWithContentDescription("$word, no chord").performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Chord for “$word”"))
    }

    private val ok = hasText("OK") and hasClickAction()

    @Test
    fun aChordAndAnEndingAreSavedByOkAndRemoveClearsTheWord() {
        show(key = "Bb")
        open("chungnung")
        // A known key opens at "In this key".
        listOf("Bb", "Cm", "Dm", "Eb", "F", "Gm", "Adim").forEach { composeRule.onNodeWithContentDescription(it).assertExists() }
        // The sheet scrolls on a short screen; Remove and OK stay under it.
        composeRule.onNodeWithContentDescription("Eb").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("7").performScrollTo().performClick()
        composeRule.runOnIdle { assertTrue("nothing is saved before OK", saved.isEmpty()) }
        composeRule.onNode(ok).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("chungnung, chord Eb7"))
        assertEquals("Vo Pathen [Eb7]chungnung pen", ChordSheet.lineText(saved.last().second.verses[0][0]))
        assertEquals("Bb", saved.last().first)

        composeRule.onNodeWithContentDescription("chungnung, chord Eb7").performClick()
        composeRule.onNodeWithText("Remove").performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("chungnung, no chord"))
        assertTrue("the last change leaves no chords", !ChordSheet.hasChords(saved.last().second))

        composeRule.onNodeWithText("Done").performClick()
        composeRule.runOnIdle { assertTrue(done) }
    }

    @Test
    fun withoutAKeyTheSheetStartsAtMajorOrMinorAndAKeyAloneIsItsChord() {
        show(key = null)
        open("chungnung")
        composeRule.onNodeWithText("Pick Major or Minor").assertExists()
        composeRule.onNode(ok).assertIsNotEnabled()

        // Minor: the twelve minor keys; E minor's chords add the major V (B).
        composeRule.onNodeWithText("Minor").performClick()
        composeRule.onNodeWithContentDescription("E minor").performScrollTo().performClick()
        listOf("Em", "F#dim", "G", "Am", "Bm", "B", "C", "D", "None").forEach { composeRule.onNodeWithContentDescription(it).assertExists() }
        // × cancels: nothing saved, no key kept.
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.waitUntilDoesNotExist(hasText("Chord for “chungnung”"))
        composeRule.runOnIdle { assertTrue(saved.isEmpty()) }

        open("chungnung")
        composeRule.onNodeWithText("Pick Major or Minor").assertExists()
        composeRule.onNodeWithText("Major").performClick()
        composeRule.onNodeWithContentDescription("G major").performScrollTo().performClick()
        composeRule.onNode(ok).assertIsEnabled().performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("chungnung, chord G"))
        assertEquals("G", saved.last().first)

        // The key is kept: the next word opens in G, and OK alone gives G again.
        open("Pathen")
        composeRule.onNodeWithContentDescription("G major").assertIsSelected()
        composeRule.onNode(ok).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("Pathen, chord G"))
    }

    @Test
    fun deleteIsGreyWithoutOwnChordsAndAsksBeforeRemovingThem() {
        show(key = "G", bookHasChords = true)
        composeRule.onNodeWithTag(CHORD_DELETE_TEST_TAG).assertIsNotEnabled()

        hasOwn = true
        composeRule.onNodeWithTag(CHORD_DELETE_TEST_TAG).assertIsEnabled().performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Delete all chords in this hymn?"))
        composeRule.onNodeWithText("The book’s own chords show again", substring = true).assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitUntilDoesNotExist(hasText("Delete all chords in this hymn?"))
        composeRule.runOnIdle { assertEquals(0, deleted) }

        composeRule.onNodeWithTag(CHORD_DELETE_TEST_TAG).performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Delete all chords in this hymn?"))
        composeRule.onNode(hasText("Delete") and hasClickAction() and !hasTestTag(CHORD_DELETE_TEST_TAG)).performClick()
        composeRule.runOnIdle { assertEquals(1, deleted) }
    }
}
