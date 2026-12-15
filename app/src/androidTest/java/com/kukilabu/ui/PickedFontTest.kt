package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.FontPreset
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.components.HymnPanelRow
import com.kukilabu.ui.components.PanelRowNumber
import com.kukilabu.ui.settings.AutoScrollSheet
import com.kukilabu.ui.theme.KukiLabuTheme
import com.kukilabu.ui.theme.PanelPosition
import com.kukilabu.ui.theme.fontFamilyFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The font picked in Settings reaches the texts that set their own
 * style: the hymn numbers of the Library's rows and of the Search,
 * Saved and setlist panels, and the big time in the Auto-scroll sheet.
 * A bare TextStyle drops the picked font and draws the system one.
 */
@RunWith(AndroidJUnit4::class)
class PickedFontTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun listNumbersUseThePickedFont() {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false, fontPreset = PICKED) {
                Column {
                    HymnPanelRow(
                        hymn = HymnSummary(id = "t1", bookId = "b1", number = 456, title = "A title", firstLine = "A first line"),
                        position = PanelPosition.ONLY,
                        numberWidth = 60.dp,
                        onClick = {},
                    )
                    PanelRowNumber(number = 123, width = 60.dp)
                }
            }
        }
        assertEquals("Library row number", fontFamilyFor(PICKED), fontOf("456"))
        assertEquals("panel row number", fontFamilyFor(PICKED), fontOf("123"))
    }

    @Test
    fun autoScrollTimeUsesThePickedFont() {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false, fontPreset = PICKED) {
                AutoScrollSheet(
                    durationSec = 150,
                    delaySec = 0,
                    setlistAutoAdvance = false,
                    onDuration = {},
                    onDelay = {},
                    onSetlistAutoAdvance = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitUntilExactlyOneExists(hasText(TIME), TIMEOUT_MS)
        assertEquals("Auto-scroll time", fontFamilyFor(PICKED), fontOf(TIME))
    }

    private fun fontOf(text: String): FontFamily? {
        val node = composeRule.onNode(hasText(text), useUnmergedTree = true).fetchSemanticsNode()
        return layoutOf(node)?.layoutInput?.style?.fontFamily
    }

    private fun layoutOf(node: SemanticsNode): TextLayoutResult? {
        val results = mutableListOf<TextLayoutResult>()
        val action = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return null
        return if (action(results)) results.firstOrNull() else null
    }

    private companion object {
        /** A serif, so the system sans would be a different family. */
        val PICKED = FontPreset.LORA
        const val TIME = "2:30"
        const val TIMEOUT_MS = 5_000L
    }
}
