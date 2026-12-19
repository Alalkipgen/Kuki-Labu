package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.ui.setlists.SetlistDetailContent
import com.kukilabu.ui.theme.KukiLabuTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * An open setlist (D-61): dragging a row's handle moves the row and saves
 * the new play order when let go; a tap on the handle still opens the
 * Move up / Move down / Remove menu, and Undo puts a removed hymn back.
 * A row reads "No. 2 · Houbungla" under its title.
 */
@RunWith(AndroidJUnit4::class)
class SetlistReorderTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val container get() = ApplicationProvider.getApplicationContext<KukiLabuApp>().container

    @Test
    fun draggingTheHandleMovesTheRowAndSavesTheOrder() {
        val setlistId = showSetlist()
        try {
            val handle = composeRule.onAllNodesWithContentDescription(HANDLE, substring = true).onFirst()
            // The 48 dp handle's height × 1.3, less the touch slop, is about
            // one row: the first hymn passes the second but not the third.
            val handleHeight = handle.fetchSemanticsNode().boundsInRoot.height
            handle.performTouchInput {
                down(center)
                repeat(STEPS) { moveBy(Offset(0f, handleHeight * 1.3f / STEPS)) }
                up()
            }
            composeRule.waitUntil(TIMEOUT_MS) { order(setlistId) == listOf(B, A, C) }
        } finally {
            runBlocking { container.repository.deleteSetlist(setlistId) }
        }
    }

    @Test
    fun aTapOnTheHandleStillOpensTheMenu() {
        val setlistId = showSetlist()
        try {
            composeRule.onAllNodesWithContentDescription(HANDLE, substring = true).onFirst().performClick()
            composeRule.waitUntilExactlyOneExists(hasText(MOVE_DOWN), TIMEOUT_MS)
        } finally {
            runBlocking { container.repository.deleteSetlist(setlistId) }
        }
    }

    @Test
    fun eachRowNamesItsNumberAndBookUnderTheTitle() {
        val setlistId = showSetlist()
        try {
            // The play-order badge stands alone; the hymn number is in the second line.
            composeRule.waitUntilExactlyOneExists(hasText("No. 2 · Houbungla"), TIMEOUT_MS)
            composeRule.onAllNodesWithContentDescription(HANDLE, substring = true).onFirst().performClick()
            composeRule.waitUntilExactlyOneExists(hasText(REMOVE), TIMEOUT_MS)
            composeRule.onNode(hasText(MOVE_UP)).assertIsNotEnabled()
        } finally {
            runBlocking { container.repository.deleteSetlist(setlistId) }
        }
    }

    @Test
    fun aRemovedHymnComesBackInItsPlaceOnUndo() {
        val setlistId = showSetlist()
        try {
            composeRule.onAllNodesWithContentDescription(HANDLE, substring = true)[1].performClick()
            composeRule.waitUntilExactlyOneExists(hasText(REMOVE), TIMEOUT_MS)
            composeRule.onNode(hasText(REMOVE)).performClick()
            composeRule.waitUntil(TIMEOUT_MS) { order(setlistId) == listOf(A, C) }
            composeRule.waitUntilExactlyOneExists(hasText(UNDO), TIMEOUT_MS)
            composeRule.onNode(hasText(UNDO)).performClick()
            composeRule.waitUntil(TIMEOUT_MS) { order(setlistId) == listOf(A, B, C) }
        } finally {
            runBlocking { container.repository.deleteSetlist(setlistId) }
        }
    }

    private fun showSetlist(): Long {
        runBlocking { assertNull("startup import failed", container.awaitStartupImport().importError) }
        val setlistId = runBlocking {
            val id = container.repository.createSetlist("Reorder ${System.currentTimeMillis()}")
            listOf(A, B, C).forEach { container.repository.addToSetlist(id, it) }
            id
        }
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                SetlistDetailContent(
                    container = container,
                    setlistId = setlistId,
                    onBack = {},
                    onPlayEntry = { _, _ -> },
                )
            }
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodes(hasContentDescription(HANDLE, substring = true)).fetchSemanticsNodes().size == 3
        }
        return setlistId
    }

    private fun order(setlistId: Long): List<EntryKey> =
        runBlocking { container.repository.setlistEntries(setlistId).first() }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val STEPS = 12
        const val HANDLE = "Move or remove "
        const val MOVE_UP = "Move up"
        const val MOVE_DOWN = "Move down"
        const val REMOVE = "Remove"
        const val UNDO = "Undo"
        val A = EntryKey("houbungla", 1)
        val B = EntryKey("houbungla", 2)
        val C = EntryKey("houbungla", 3)
    }
}
