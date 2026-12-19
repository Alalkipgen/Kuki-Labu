package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.ui.reader.LyricSection
import com.kukilabu.ui.reader.MoreSheet
import com.kukilabu.ui.reader.VerseSheet
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * With very large text (double font size on the small CI phone) a long
 * verse or a long title makes the lyrics page's sheets taller than the
 * screen: they scroll, so the last action can still be reached and used.
 * Double the font size comes from App text size on a phone at 100 %.
 */
@RunWith(AndroidJUnit4::class)
class ReaderSheetsLargeTextTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun aLongVerseSheetScrollsToCopy() {
        var copied = false
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false, appTextScale = DOUBLE) {
                VerseSheet(
                    section = LyricSection("Verse 1", List(6) { "Kipahin naijun thanomin, vahchoijun amintheng $it" }),
                    onLyricCard = {},
                    onShareText = {},
                    onCopy = { copied = true },
                    onDismiss = {},
                )
            }
        }
        val copy = hasContentDescription(COPY) and hasClickAction()
        composeRule.waitUntilExactlyOneExists(copy, TIMEOUT_MS)
        composeRule.onNode(copy).performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitUntil(TIMEOUT_MS) { copied }
        assertTrue(copied)
    }

    @Test
    fun theMoreSheetScrollsToItsLastRow() {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false, appTextScale = DOUBLE) {
                MoreSheet(
                    number = 517,
                    title = "Kipahin Naijun Thanomin Vahchoijun Amintheng Chungnung Ibolding",
                    bookTitle = "Houbungla",
                    onAddToSetlist = {},
                    onAddToCollection = {},
                    onLyricCard = {},
                    onShare = {},
                    onCopy = {},
                    onDismiss = {},
                )
            }
        }
        val copy = hasContentDescription(COPY) and hasClickAction()
        composeRule.waitUntilExactlyOneExists(copy, TIMEOUT_MS)
        composeRule.onNode(copy).performScrollTo().assertIsDisplayed()
    }

    private companion object {
        const val DOUBLE = 2f
        const val COPY = "Copy to clipboard"
        const val TIMEOUT_MS = 10_000L
    }
}
