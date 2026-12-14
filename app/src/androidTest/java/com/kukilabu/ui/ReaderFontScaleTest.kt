package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.reader.READER_DOCK_TEST_TAG
import com.kukilabu.ui.reader.READER_END_TEST_TAG
import com.kukilabu.ui.reader.ReaderScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/**
 * The lyrics page at its largest (D-63): the 40 sp maximum text size with
 * the system font scale at 200%. Every lyric line wraps inside the screen
 * with nothing cut off, at the top of the hymn and at its end, and the top
 * bar's number and the dock stay on screen (DESIGN.md, reader scale).
 */
@RunWith(AndroidJUnit4::class)
class ReaderFontScaleTest {

    @get:Rule(order = 0)
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    // A stuck wait fails this test with the stuck thread's stack instead
    // of holding the whole emulator job until CI gives up.
    @get:Rule(order = 1)
    val timeout: Timeout = Timeout.builder()
        .withTimeout(4L, TimeUnit.MINUTES)
        .withLookingForStuckThread(true)
        .build()

    @Test
    fun maxTextAtDoubleFontScaleWrapsWithoutClipping() {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        runBlocking {
            assertNull("startup import failed", container.awaitStartupImport().importError)
        }
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) {
                KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                    ReaderScreen(
                        container = container,
                        settings = UserSettings(
                            keepScreenOn = false,
                            customTextSizeSp = UserSettings.MAX_TEXT_SIZE_SP,
                        ),
                        bookId = "houbungla",
                        number = 2,
                        onBack = {},
                        onOpenHymn = { _, _ -> },
                    )
                }
            }
        }
        composeRule.waitUntilExactlyOneExists(hasContentDescription(GO_TO_2), TIMEOUT_MS)

        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        assertOnScreen("top bar number", node(hasContentDescription(GO_TO_2)), root)
        assertOnScreen("dock", composeRule.onNodeWithTag(READER_DOCK_TEST_TAG).fetchSemanticsNode().boundsInRoot, root)
        assertLyricsFit(root, where = "top of the hymn")

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag(READER_END_TEST_TAG))
        composeRule.waitForIdle()
        assertLyricsFit(root, where = "end of the hymn")
    }

    private fun node(matcher: SemanticsMatcher): Rect =
        composeRule.onNode(matcher).fetchSemanticsNode().boundsInRoot

    private fun assertOnScreen(what: String, bounds: Rect, root: Rect) {
        assertTrue(
            "$what $bounds is outside the screen $root",
            bounds.left >= root.left - SLACK && bounds.right <= root.right + SLACK &&
                bounds.top >= root.top - SLACK && bounds.bottom <= root.bottom + SLACK,
        )
    }

    /**
     * Wrapping text (soft wrap, no line limit) must lay out without overflow
     * and inside the screen's width: a clipped or cut lyric fails here.
     */
    private fun assertLyricsFit(root: Rect, where: String) {
        val wrapping = composeRule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().mapNotNull { node -> layoutOf(node)?.let { node to it } }
            .filter { (_, layout) -> layout.layoutInput.softWrap && layout.layoutInput.maxLines == Int.MAX_VALUE }
        assertTrue("$where: no wrapping text found", wrapping.isNotEmpty())
        // Every problem at once, so one run names all the clipped texts.
        val problems = wrapping.mapNotNull { (node, layout) ->
            val text = layout.layoutInput.text.text
            val b = node.boundsInRoot
            when {
                layout.hasVisualOverflow -> "\"$text\" overflows its box"
                b.height > 0f && b.bottom > root.top && b.top < root.bottom &&
                    (b.left < root.left - SLACK || b.right > root.right + SLACK) ->
                    "\"$text\" $b runs off the screen ${root.width} wide"
                else -> null
            }
        }
        assertTrue("$where: ${problems.joinToString("; ")}", problems.isEmpty())
    }

    private fun layoutOf(node: SemanticsNode): TextLayoutResult? {
        val results = mutableListOf<TextLayoutResult>()
        val action = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return null
        return if (action(results)) results.firstOrNull() else null
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val SLACK = 1f
        const val GO_TO_2 = "Hymn 2, go to number"
    }
}
