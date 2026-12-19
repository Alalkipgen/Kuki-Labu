package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.model.Setlist
import com.kukilabu.ui.reader.AddToSetlistSheet
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Add to setlist marks a setlist the hymn is already in with ✓ Added and
 * leaves it untappable; every other setlist keeps its ⊕ and adds on a tap.
 */
@RunWith(AndroidJUnit4::class)
class AddToSetlistSheetTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun aSetlistTheHymnIsInSaysAddedAndCannotBeTapped() {
        val added = mutableListOf<String>()
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                AddToSetlistSheet(
                    setlists = listOf(Setlist(1, "Sunday service", 3), Setlist(2, "Youth service", 4)),
                    memberOf = setOf(1L),
                    onAdd = { added += it.name },
                    onCreate = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitUntilExactlyOneExists(hasText("Sunday service", substring = true), TIMEOUT_MS)
        composeRule.onNodeWithText("Added", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Sunday service", substring = true).assertHasNoClickAction()
        composeRule.onNodeWithText("Youth service", substring = true).assertHasClickAction().performClick()
        composeRule.waitUntil(TIMEOUT_MS) { added.isNotEmpty() }
        assertEquals(listOf("Youth service"), added)
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
