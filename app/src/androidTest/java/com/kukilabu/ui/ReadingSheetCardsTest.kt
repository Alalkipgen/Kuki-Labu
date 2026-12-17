package com.kukilabu.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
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
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.ui.reader.ReadingSheet
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Aa sheet in four cards (Text, Show, Auto-scroll, Look): the size
 * chips on the reader scale, the line-spacing words and the Show chips.
 */
@RunWith(AndroidJUnit4::class)
class ReadingSheetCardsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var settings by mutableStateOf(UserSettings())
    private var savedSize: Int? = null
    private var savedLineStep: Int? = null

    private fun showSheet() {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                ReadingSheet(
                    settings = settings,
                    headerStyle = LyricsHeaderStyle.COMPACT,
                    durationSec = 180,
                    onTextSize = { sp -> savedSize = sp; settings = settings.copy(customTextSizeSp = sp) },
                    onLineStep = { step -> savedLineStep = step; settings = settings.copy(readerLineHeightStep = step) },
                    onHeaderStyle = {},
                    onTheme = {},
                    themeResetKey = null,
                    onUndoThemeReset = {},
                    onThemeResetTimeout = {},
                    onBackground = {},
                    onShowSolfa = { on -> settings = settings.copy(showSolfa = on) },
                    onRepeatChorus = { on -> settings = settings.copy(repeatChorusFull = on) },
                    hasChords = true,
                    chordKey = "G",
                    onShowChords = { on -> settings = settings.copy(showChords = on) },
                    onEditChords = {},
                    onDuration = {},
                    onResetDuration = {},
                    onDelay = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitUntilAtLeastOneExists(hasText("Tight"), TIMEOUT_MS)
    }

    @Test
    fun fourCardsWithTheDefaultSizeChosen() {
        showSheet()
        listOf("Text", "Show", "Auto-scroll", "Look").forEach { title ->
            composeRule.onNode(isHeading() and hasText(title)).performScrollTo()
        }
        composeRule.onNode(isHeading() and hasText("Text")).performScrollTo()
        composeRule.onNode(isSelectable() and hasContentDescription("19 sp")).assertIsSelected()
        composeRule.onNode(isSelectable() and hasText("Normal")).assertIsSelected()
        composeRule.onNodeWithText("19 sp · 1.5×").assertExists()
    }

    @Test
    fun chipsSaveSizeSpacingAndShow() {
        showSheet()
        // The sheet opens half way, so taps go through the chips' click action.
        composeRule.onNode(isSelectable() and hasContentDescription("26 sp")).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(26, savedSize)
        composeRule.onNode(isSelectable() and hasContentDescription("26 sp")).assertIsSelected()

        composeRule.onNode(isSelectable() and hasText("Relaxed")).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(2, savedLineStep)

        composeRule.onNodeWithText("Full chorus").assertIsOff().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Full chorus").assertIsOn()
        assertEquals(true, settings.repeatChorusFull)
        composeRule.onNodeWithText("Chords · G").assertIsOff()
        composeRule.onNodeWithText("Sol-fa").assertIsOn()
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
