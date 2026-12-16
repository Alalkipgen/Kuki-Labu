package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.EntryRow
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.favourites.FavouritesList
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Saved › Favourites: choosing a book in the book bar shows that book's
 * rows from the top, and going back to All shows the first favourite,
 * even after scrolling down to a row of another book. (The list used to
 * keep the row that was first in view, hiding the rows above it.)
 */
@RunWith(AndroidJUnit4::class)
class SavedBookFilterTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun aChosenBookStartsAtItsFirstRow() {
        var selected by mutableStateOf<String?>(null)
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                FavouritesList(
                    rows = ROWS,
                    books = BOOKS,
                    selectedBook = selected,
                    onSelectBook = { selected = it },
                    onOpen = {},
                    onRemove = {},
                    onBrowseLibrary = {},
                    showTip = false,
                    onDismissTip = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        list().performScrollToNode(hasText("Lamkai 20"))

        // The book bar: All, then one segment per book.
        composeRule.onAllNodes(isSelectable())[2].performClick()
        composeRule.waitForIdle()
        assertEquals("ldl", selected)
        composeRule.onNode(hasText("Lamkai 1")).assertIsDisplayed()

        list().performScrollToNode(hasText("Lamkai 25"))
        composeRule.onAllNodes(isSelectable())[0].performClick()
        composeRule.waitForIdle()
        assertNull(selected)
        composeRule.onNode(hasText("Hoilai 1")).assertIsDisplayed()
    }

    /** The favourites list: the last lazy list (the book bar comes first). */
    private fun list() = composeRule.onAllNodes(hasScrollToNodeAction()).onLast()

    private companion object {
        val BOOKS = listOf(
            BookInfo("hbl", "Houbungla", edition = null, rightsStatus = "permission", hymnCount = 30),
            BookInfo("ldl", "Ladeilhen", edition = null, rightsStatus = "permission", hymnCount = 30),
        )
        val ROWS = row("hbl", "Hoilai") + row("ldl", "Lamkai")

        fun row(bookId: String, word: String) = (1..30).map { n ->
            EntryRow(EntryKey(bookId, n), HymnSummary("$bookId-$n", bookId, n, "$word $n", "$word $n"))
        }
    }
}
