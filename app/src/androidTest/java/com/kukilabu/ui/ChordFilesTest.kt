package com.kukilabu.ui

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.ui.reader.ChordFiles
import com.kukilabu.ui.reader.MoreSheet
import com.kukilabu.ui.theme.KukiLabuTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Chords as .cho files: a picked file reads back (its byte-order mark
 * dropped) and one too big to be a chord sheet is refused; a share
 * whose file can't be written says so instead of crashing; the ⋮ sheet
 * offers Share chords only when the hymn has chords, and Import always.
 */
@RunWith(AndroidJUnit4::class)
class ChordFilesTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun aPickedFileReadsBackAndATooBigOneIsRefused() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(context.cacheDir, "chord-files-test").apply { mkdirs() }
        try {
            val sheet = File(dir, "a.cho").apply { writeText("\uFEFF{key: G}\n[G]Amen\n") }
            assertEquals("{key: G}\n[G]Amen\n", ChordFiles.read(context, Uri.fromFile(sheet)))
            val big = File(dir, "big.cho").apply { writeBytes(ByteArray(ChordFiles.MAX_BYTES + 1) { 'a'.code.toByte() }) }
            assertNull("too big for a chord sheet", ChordFiles.read(context, Uri.fromFile(big)))
            assertNull("no such file", ChordFiles.read(context, Uri.fromFile(File(dir, "missing.cho"))))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun aShareThatCannotWriteItsFileFailsQuietly() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // A file where the share folder should be: nothing can be written,
        // as on a full disk.
        val folder = File(context.cacheDir, "shared_chords")
        folder.deleteRecursively()
        folder.writeText("in the way")
        try {
            assertFalse(ChordFiles.share(context, "2. Amen.cho", "{key: G}\n[G]Amen\n"))
        } finally {
            folder.delete()
        }
    }

    @Test
    fun theMoreSheetOffersShareChordsOnlyWhenThereAreSome() {
        var shareChords by mutableStateOf<(() -> Unit)?>(null)
        var imported = false
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                MoreSheet(
                    number = 2,
                    title = "Eisem'a eihuhhing",
                    bookTitle = "Houbungla",
                    onAddToSetlist = {},
                    onAddToCollection = {},
                    onLyricCard = {},
                    onShare = {},
                    onCopy = {},
                    onDismiss = {},
                    onShareChords = shareChords,
                    onImportChords = { imported = true },
                )
            }
        }
        val import = hasContentDescription(IMPORT) and hasClickAction()
        composeRule.waitUntilExactlyOneExists(import, TIMEOUT_MS)
        assertTrue(composeRule.onAllNodes(hasContentDescription(SHARE)).fetchSemanticsNodes().isEmpty())
        composeRule.runOnIdle { shareChords = {} }
        composeRule.waitUntilExactlyOneExists(hasContentDescription(SHARE), TIMEOUT_MS)
        composeRule.onNode(import).performScrollTo().performClick()
        composeRule.waitUntil(TIMEOUT_MS) { imported }
    }

    private companion object {
        const val SHARE = "Share chords (.cho)"
        const val IMPORT = "Import chords (.cho)"
        const val TIMEOUT_MS = 10_000L
    }
}
