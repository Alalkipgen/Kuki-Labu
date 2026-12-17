package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.ChordPro
import com.kukilabu.domain.ChordSheet
import com.kukilabu.ui.reader.ChordEditor
import com.kukilabu.ui.reader.LyricTextStyle
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The chord editor (DESIGN.md, chords): a tap on a word opens the palette
 * in the hymn's key; a chord, an ending and Remove each change the word
 * and are handed back at once; Done closes.
 */
@RunWith(AndroidJUnit4::class)
class ChordEditorTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun aWordTakesAChordAnEndingAndLosesItAgain() {
        val verses = listOf(listOf("Vo Pathen chungnung pen", "kahinvah choije,"))
        val saved = mutableListOf<Pair<String, ChordPro.Hymn>>()
        var done = false
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                ChordEditor(
                    initial = ChordSheet.blank(verses, null),
                    initialKey = "Bb",
                    text = LyricTextStyle(22.sp, 33.sp, Color.Black, FontWeight.Normal),
                    chordColor = Color.Blue,
                    onChange = { key, chords -> saved += key to chords },
                    onDone = { done = true },
                )
            }
        }
        composeRule.onNodeWithContentDescription("chungnung, no chord").performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Chord for “chungnung”"))
        // The palette starts in the hymn's key.
        listOf("Bb", "Cm", "Dm", "Eb", "F", "Gm", "Adim").forEach { composeRule.onNodeWithContentDescription(it).assertExists() }
        composeRule.onNodeWithContentDescription("Eb").performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("chungnung, chord Eb"))
        assertEquals("Vo Pathen [Eb]chungnung pen", ChordSheet.lineText(saved.last().second.verses[0][0]))
        assertEquals("Bb", saved.last().first)

        composeRule.onNodeWithContentDescription("chungnung, chord Eb").performClick()
        composeRule.onNodeWithContentDescription("7").performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("chungnung, chord Eb7"))

        composeRule.onNodeWithContentDescription("chungnung, chord Eb7").performClick()
        // Below the fold on a short screen: the palette scrolls to it.
        composeRule.onNodeWithText("Remove").performScrollTo().performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("chungnung, no chord"))
        assertTrue("the last change leaves no chords", !ChordSheet.hasChords(saved.last().second))

        composeRule.onNodeWithText("Done").performClick()
        composeRule.runOnIdle { assertTrue(done) }
    }

    @Test
    fun theKeySheetSetsTheKeyAndThePaletteFollows() {
        val verses = listOf(listOf("Vo Pathen chungnung pen"))
        val saved = mutableListOf<String>()
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                ChordEditor(
                    initial = ChordSheet.blank(verses, null),
                    initialKey = "Bb",
                    text = LyricTextStyle(22.sp, 33.sp, Color.Black, FontWeight.Normal),
                    chordColor = Color.Blue,
                    onChange = { key, _ -> saved += key },
                    onDone = {},
                )
            }
        }
        // One Key chip, in the bar: Major keys with their signatures, then a tap closes the sheet.
        composeRule.onNodeWithContentDescription("Key B♭, change key").performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Key"))
        composeRule.onNodeWithContentDescription("B♭ major").assertIsSelected()
        composeRule.onNodeWithContentDescription("G major").performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("Key G, change key"))
        composeRule.waitUntilDoesNotExist(hasText("Key"))
        assertEquals("G", saved.last())

        composeRule.onNodeWithContentDescription("Key G, change key").performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Minor"))
        composeRule.onNodeWithText("Minor").performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("E minor"))
        composeRule.onNodeWithContentDescription("E minor").performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("Key Em, change key"))
        assertEquals("Em", saved.last())

        // The palette is in the new key, with a None cell after its seven chords.
        composeRule.onNodeWithContentDescription("chungnung, no chord").performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Chord for “chungnung”"))
        listOf("Em", "F#dim", "G", "Am", "Bm", "C", "D", "None").forEach { composeRule.onNodeWithContentDescription(it).assertExists() }
        composeRule.onNodeWithContentDescription("Am").performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription("chungnung, chord Am"))
    }
}
