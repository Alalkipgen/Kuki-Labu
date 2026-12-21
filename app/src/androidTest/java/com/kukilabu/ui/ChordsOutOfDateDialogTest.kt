package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.ui.reader.ChordsOutOfDateDialog
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Own chords that no longer fit a hymn's words (D-201): before the chord
 * editor opens, the reader is asked. Share old chords sends them and
 * keeps asking, Cancel keeps them, and only Replace opens the editor.
 */
@RunWith(AndroidJUnit4::class)
class ChordsOutOfDateDialogTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private fun show() {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                ChordsOutOfDateDialog(
                    onShareOld = { calls += "share" },
                    onReplace = { calls += "replace" },
                    onDismiss = { calls += "dismiss" },
                )
            }
        }
        composeRule.onNode(isDialog()).assertExists()
        composeRule.onNode(hasText(TITLE)).assertExists()
    }

    private fun tap(label: String) {
        composeRule.onNode(hasText(label) and hasClickAction()).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun shareThenCancelKeepsTheOldChords() {
        show()
        tap(SHARE)
        tap(CANCEL)
        assertEquals(listOf("share", "dismiss"), calls)
    }

    @Test
    fun onlyReplaceOpensTheEditor() {
        show()
        tap(REPLACE)
        assertEquals(listOf("replace"), calls)
    }

    private companion object {
        const val TITLE = "Your chords no longer fit"
        const val SHARE = "Share old chords (.cho)"
        const val CANCEL = "Cancel"
        const val REPLACE = "Replace"
    }
}
