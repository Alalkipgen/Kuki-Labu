package com.kukilabu.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.domain.LyricsChorusStyle
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.LyricsVerseStyle
import com.kukilabu.ui.reader.ReadingSheet
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Aa sheet in four sections (Text, Show, Auto-scroll, Look), each
 * with its heading: − / + with a small and a big A for the text size
 * (no A− / A+) and the size alone as the section's value, Line spacing
 * in words under its caption, the Show chips (label only), an Edit
 * chords row, "This hymn only" under Auto-scroll, Start delay above
 * Reset, and the Look section's named rows — the lyrics header, the
 * verse and chorus pickers for the default layout, Theme, and the
 * Background swatches with their names.
 */
@RunWith(AndroidJUnit4::class)
class ReadingSheetCardsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var settings by mutableStateOf(UserSettings())
    private var savedSize: Int? = null
    private var savedLineStep: Int? = null
    private var savedDelay: Int? = null
    private var savedBackground: Int? = null
    private var verseStyle by mutableStateOf(LyricsVerseStyle.INLINE)
    private var chorusStyle by mutableStateOf(LyricsChorusStyle.BAND)

    private fun showSheet(showVerseChorusStyles: Boolean = true) {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                ReadingSheet(
                    settings = settings,
                    headerStyle = LyricsHeaderStyle.COMPACT,
                    verseStyle = verseStyle,
                    chorusStyle = chorusStyle,
                    showVerseChorusStyles = showVerseChorusStyles,
                    durationSec = 180,
                    onTextSize = { sp -> savedSize = sp; settings = settings.copy(customTextSizeSp = sp) },
                    onLineStep = { step -> savedLineStep = step; settings = settings.copy(readerLineHeightStep = step) },
                    onHeaderStyle = {},
                    onVerseStyle = { verseStyle = it },
                    onChorusStyle = { chorusStyle = it },
                    onTheme = {},
                    onBackground = { index -> savedBackground = index },
                    onShowSolfa = { on -> settings = settings.copy(showSolfa = on) },
                    onRepeatChorus = { on -> settings = settings.copy(repeatChorusFull = on) },
                    hasChords = true,
                    chordKey = "G",
                    onShowChords = { on -> settings = settings.copy(showChords = on) },
                    onEditChords = {},
                    onDuration = {},
                    onResetDuration = {},
                    onDelay = { sec -> savedDelay = sec; settings = settings.copy(autoScrollDelaySec = sec) },
                    onDismiss = {},
                )
            }
        }
        composeRule.waitUntilAtLeastOneExists(hasText("Tight"), TIMEOUT_MS)
    }

    @Test
    fun fourSectionsAndTheirNamedControls() {
        showSheet()
        listOf(
            "Text", "Line spacing", "Show", "Auto-scroll", "Start delay",
            "Look", "Lyrics header", "Verse", "Chorus", "Theme", "Background",
        ).forEach { title ->
            composeRule.onNode(isHeading() and hasText(title)).performScrollTo()
        }
        composeRule.onNodeWithText("This hymn only").assertExists()
        composeRule.onNode(isHeading() and hasText("Text")).performScrollTo()
        composeRule.onNode(isSelectable() and hasText("Normal")).assertIsSelected()
        // The size alone: the spacing words below already say it.
        composeRule.onNodeWithText("19 sp").assertExists()
        composeRule.onNodeWithText("1.5×", substring = true).assertDoesNotExist()
        // − / + with a small and a big A, not the old A− / A+ marks.
        composeRule.onNode(hasContentDescription("Smaller text")).assertExists()
        composeRule.onNodeWithText("A−").assertDoesNotExist()
        composeRule.onNodeWithText("A+").assertDoesNotExist()
        composeRule.onNodeWithText("Edit chords").performScrollTo()
        // The one-tap sizes and the small notes are gone.
        composeRule.onNode(hasContentDescription("26 sp")).assertDoesNotExist()
        composeRule.onNodeWithText("faster").assertDoesNotExist()
        composeRule.onNodeWithText("all hymns").assertDoesNotExist()
    }

    @Test
    fun stepsSaveSizeSpacingShowAndDelay() {
        showSheet()
        // The sheet opens half way, so taps go through the controls' click action.
        composeRule.onNode(hasContentDescription("Larger text")).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(20, savedSize)

        composeRule.onNode(isSelectable() and hasText("Relaxed")).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(2, savedLineStep)

        // A chip is its label only, so it keeps its width when tapped.
        val chorusWidth = composeRule.onNodeWithText("Full chorus").fetchSemanticsNode().size.width
        // Full chorus and Chords are on by default.
        composeRule.onNodeWithText("Full chorus").assertIsOn().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Full chorus").assertIsOff()
        assertEquals(chorusWidth, composeRule.onNodeWithText("Full chorus").fetchSemanticsNode().size.width)
        assertEquals(false, settings.repeatChorusFull)
        composeRule.onNodeWithText("Chords · G").assertIsOn()
        composeRule.onNodeWithText("Sol-fa").assertIsOn()

        composeRule.onNode(isSelectable() and hasText("Off")).assertIsSelected()
        composeRule.onNode(isSelectable() and hasText("10s")).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(10, savedDelay)
        composeRule.onNode(isSelectable() and hasText("10s")).assertIsSelected()
        composeRule.onNodeWithText("Reset to 2:30").assertExists()
    }

    @Test
    fun lookCardPicksTheVerseAndChorus() {
        showSheet()
        // Inline and Band are the defaults; the selected cards' outline is the only mark (no "Default" pill).
        composeRule.onNode(isSelectable() and hasText("Inline")).performScrollTo().assertIsSelected()
        composeRule.onNode(isSelectable() and hasText("Band")).assertIsSelected()
        composeRule.onNodeWithText("Default").assertDoesNotExist()

        composeRule.onNode(isSelectable() and hasText("Drop")).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(LyricsVerseStyle.DROP, verseStyle)
        composeRule.onNode(isSelectable() and hasText("Drop")).assertIsSelected()
        composeRule.onNode(isSelectable() and hasText("Inline")).assertIsNotSelected()

        composeRule.onNode(isSelectable() and hasText("Bracket")).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(LyricsChorusStyle.BRACKET, chorusStyle)
        composeRule.onNode(isSelectable() and hasText("Bracket")).assertIsSelected()
    }

    @Test
    fun otherLayoutsShowNoVerseOrChorusPicker() {
        showSheet(showVerseChorusStyles = false)
        composeRule.onNode(isHeading() and hasText("Look")).performScrollTo()
        // The header row keeps its name; only the verse and chorus rows go.
        composeRule.onNode(isHeading() and hasText("Lyrics header")).assertExists()
        composeRule.onNode(isHeading() and hasText("Verse")).assertDoesNotExist()
        composeRule.onNode(isSelectable() and hasText("Drop")).assertDoesNotExist()
        composeRule.onNode(isSelectable() and hasText("Bracket")).assertDoesNotExist()
    }

    @Test
    fun backgroundSwatchesShowTheirNames() {
        showSheet()
        // Each swatch is one choice with its visible name; Auto is the default.
        composeRule.onNode(isSelectable() and hasText("Auto")).performScrollTo().assertIsSelected()
        composeRule.onNode(isSelectable() and hasText("Lavender")).assertIsNotSelected()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(2, savedBackground)
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
