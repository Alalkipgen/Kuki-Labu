package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.EntryRow
import com.kukilabu.domain.model.FavouriteCollection
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.favourites.FavouritesList
import com.kukilabu.ui.reader.AddToCollectionSheet
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Collections inside Favourites: the chip row appears once there is a
 * collection; a collection shows its hymns with Remove from <name>
 * beside the heart, and a long press offers Rename and Delete. In the
 * reader, the Add to collection sheet ticks the hymn's collections and
 * refuses a name another collection has.
 */
@RunWith(AndroidJUnit4::class)
class FavouriteCollectionsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun aCollectionShowsItsHymnsAndOffersRemoveRenameAndDelete() {
        var open by mutableStateOf<Long?>(null)
        var removedFrom: EntryKey? = null
        var deleted: FavouriteCollection? = null
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                FavouritesList(
                    rows = ROWS,
                    books = BOOKS,
                    selectedBook = null,
                    onSelectBook = {},
                    onOpen = {},
                    onRemove = {},
                    onBrowseLibrary = {},
                    showTip = false,
                    onDismissTip = {},
                    modifier = Modifier.fillMaxSize(),
                    collections = listOf(CHRISTMAS),
                    openCollection = if (open == CHRISTMAS.id) CHRISTMAS else null,
                    collectionRows = if (open == CHRISTMAS.id) ROWS.take(1) else null,
                    onSelectCollection = { open = it },
                    onDeleteCollection = { deleted = it },
                    onRemoveFromCollection = { removedFrom = it },
                )
            }
        }
        composeRule.onNode(hasText("All favourites")).assertIsDisplayed()
        composeRule.onNode(hasText("Christmas") and hasClickAction()).performClick()
        composeRule.waitForIdle()
        assertEquals(CHRISTMAS.id, open)
        composeRule.onAllNodes(hasContentDescription("Remove from Christmas")).assertCountEquals(1)
        composeRule.onNode(hasContentDescription("Remove from Christmas")).performClick()
        assertEquals(ROWS.first().key, removedFrom)

        composeRule.onNode(hasText("Christmas") and hasClickAction()).performTouchInput { longClick() }
        composeRule.onNode(hasText("Rename")).assertIsDisplayed()
        composeRule.onNode(hasText("Delete collection")).performClick()
        assertEquals(CHRISTMAS, deleted)
    }

    @Test
    fun theSheetTicksTheHymnsCollectionsAndRefusesATakenName() {
        val toggled = mutableListOf<Pair<Long, Boolean>>()
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                AddToCollectionSheet(
                    collections = listOf(CHRISTMAS, YOUTH),
                    memberOf = setOf(CHRISTMAS.id),
                    onToggle = { c, on -> toggled += c.id to on },
                    onCreate = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.onNode(hasText("Christmas", substring = true) and isToggleable()).assertIsOn()
        composeRule.onNode(hasText("Youth night", substring = true) and isToggleable()).assertIsOff().performClick()
        assertEquals(listOf(YOUTH.id to true), toggled)

        composeRule.onNode(hasContentDescription("+ New collection") and hasClickAction()).performClick()
        composeRule.onNode(hasText("Name")).performTextInput("christmas")
        composeRule.onNode(hasText("Another collection already has this name.")).assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Create") and hasClickAction()).assertIsNotEnabled()
    }

    private companion object {
        val BOOKS = listOf(BookInfo("hbl", "Houbungla", edition = null, rightsStatus = "permission", hymnCount = 3))
        val ROWS = (1..3).map { n -> EntryRow(EntryKey("hbl", n), HymnSummary("hbl-$n", "hbl", n, "Hoilai $n", "Hoilai $n")) }
        val CHRISTMAS = FavouriteCollection(1, "Christmas", entryCount = 1)
        val YOUTH = FavouriteCollection(2, "Youth night", entryCount = 0)
    }
}
