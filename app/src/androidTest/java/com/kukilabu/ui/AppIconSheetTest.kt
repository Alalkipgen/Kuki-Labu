package com.kukilabu.ui

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.MainActivity
import com.kukilabu.domain.AppIcon
import com.kukilabu.ui.settings.aboutIconTestTag
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Settings › App icon (see docs/DECISIONS.md D-168): the row leads the
 * App group, its sheet shows the two icons as tiles named for TalkBack
 * with the chosen one selected, and a tap saves the pick at once; About
 * shows the chosen icon too. The pick persists on a reused emulator, so
 * the tests put it back; the launcher itself is AppIconLauncherTest's.
 * No sleeps.
 */
@RunWith(AndroidJUnit4::class)
class AppIconSheetTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val store get() = (composeRule.activity.application as KukiLabuApp).container.appIcon

    private fun tile(name: String) = composeRule.onNode(hasContentDescription(name) and isSelectable())

    @Test
    fun theAppIconSheetShowsTheChosenIconAndATapPicksTheOther() {
        val before = store.chosen.value
        try {
            store.choose(AppIcon.LYRE)
            composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
            composeRule.onNodeWithText("Settings").performClick()
            composeRule.waitUntilExactlyOneExists(hasText(APPEARANCE), TIMEOUT_MS)

            // First in the App group, above Check for updates.
            val row = composeRule.onNodeWithText(APP_ICON).performScrollToAboveDock(composeRule)
            val updates = composeRule.onNodeWithText(CHECK_UPDATES).getUnclippedBoundsInRoot().top
            assertTrue(row.getUnclippedBoundsInRoot().top < updates)

            row.performClick()
            composeRule.waitUntilExactlyOneExists(hasContentDescription(LYRE) and isSelectable(), TIMEOUT_MS)
            tile(LYRE).assertIsSelected()
            tile(BOOK_MUSIC).assertIsNotSelected().performClick()
            composeRule.waitUntil(TIMEOUT_MS) { store.chosen.value == AppIcon.BOOK_MUSIC }
            tile(BOOK_MUSIC).assertIsSelected()
            tile(LYRE).assertIsNotSelected()

            // The header's × closes the sheet.
            composeRule.onNode(hasContentDescription(CLOSE) and hasClickAction()).performClick()
            composeRule.waitUntilDoesNotExist(hasContentDescription(LYRE) and isSelectable(), TIMEOUT_MS)
        } finally {
            store.choose(before)
        }
    }

    @Test
    fun aboutShowsTheChosenIcon() {
        val before = store.chosen.value
        try {
            store.choose(AppIcon.BOOK_MUSIC)
            composeRule.waitUntilExactlyOneExists(hasText(BOOK_TITLE), TIMEOUT_MS)
            composeRule.onNodeWithText("Settings").performClick()
            composeRule.waitUntilExactlyOneExists(hasText(APPEARANCE), TIMEOUT_MS)
            composeRule.onNodeWithText(ABOUT).performScrollToAboveDock(composeRule).performClick()
            composeRule.waitUntilExactlyOneExists(hasTestTag(aboutIconTestTag(AppIcon.BOOK_MUSIC)), TIMEOUT_MS)

            // A new pick shows at once.
            store.choose(AppIcon.LYRE)
            composeRule.waitUntilExactlyOneExists(hasTestTag(aboutIconTestTag(AppIcon.LYRE)), TIMEOUT_MS)
        } finally {
            store.choose(before)
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val BOOK_TITLE = "Houbungla"
        const val APPEARANCE = "APPEARANCE"
        const val APP_ICON = "App icon"
        const val CHECK_UPDATES = "Check for updates"
        const val ABOUT = "About"
        const val LYRE = "Lyre"
        const val BOOK_MUSIC = "Book & Music"
        const val CLOSE = "Close"
    }
}
