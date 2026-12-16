package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.HymnListLayout
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.components.HYMN_ROW_TEST_TAG
import com.kukilabu.ui.components.HymnPanelRow
import com.kukilabu.ui.components.PanelListRow
import com.kukilabu.ui.theme.KukiLabuTheme
import com.kukilabu.ui.theme.PanelPosition
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Customizer › Hymn list: one panel (the default) puts the rows edge to
 * edge; separate cards leaves an 8 dp gap between them, on the Library's
 * row and on the row Search, Saved and setlists use. Editorial cards
 * have no panel, so their rows stay flat and touching either way.
 */
@RunWith(AndroidJUnit4::class)
class HymnListLayoutTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var overrides by mutableStateOf(UiVariantOverrides())

    @Test
    fun separateCardsLeaveAGapBetweenHymnRows() {
        show()
        val panelLibrary = libraryGap()
        val panelList = listStep()
        assertEquals(0f, panelLibrary, 0.5f)

        overrides = UiVariantOverrides(hymnListLayout = HymnListLayout.SEPARATE_CARDS)
        composeRule.waitForIdle()
        assertEquals(8f, libraryGap(), 0.5f)
        assertEquals(panelList + 8f, listStep(), 0.5f)
    }

    @Test
    fun editorialRowsStayFlatWithSeparateCards() {
        overrides = UiVariantOverrides(cardStyle = CardStyleOverride.EDITORIAL_FLAT)
        show()
        val flatList = listStep()
        assertEquals(0f, libraryGap(), 0.5f)

        overrides = overrides.copy(hymnListLayout = HymnListLayout.SEPARATE_CARDS)
        composeRule.waitForIdle()
        assertEquals(0f, libraryGap(), 0.5f)
        assertEquals(flatList, listStep(), 0.5f)
    }

    private fun show() {
        composeRule.setContent {
            KukiLabuTheme(
                uiStyle = UiStyle.LIQUID_GLASS,
                choice = ThemeChoice.LIGHT,
                systemDark = false,
                variantOverrides = overrides,
            ) {
                Column(Modifier.padding(16.dp)) {
                    HymnPanelRow(HymnSummary("a", "b", 1, FIRST_HYMN, ""), PanelPosition.FIRST, numberWidth = 40.dp, onClick = {})
                    HymnPanelRow(HymnSummary("b", "b", 2, SECOND_HYMN, ""), PanelPosition.LAST, numberWidth = 40.dp, onClick = {})
                    Spacer(Modifier.height(16.dp))
                    PanelListRow(PanelPosition.FIRST, onClick = {}) { Text(ROW_A) }
                    PanelListRow(PanelPosition.LAST, onClick = {}) { Text(ROW_B) }
                }
            }
        }
        composeRule.waitForIdle()
    }

    /** From the bottom of the Library's first row to the top of the second, in dp. */
    private fun libraryGap(): Float {
        val rows = composeRule.onAllNodesWithTag(HYMN_ROW_TEST_TAG).fetchSemanticsNodes()
        assertEquals(2, rows.size)
        return dp(rows[1].boundsInRoot.top - rows[0].boundsInRoot.bottom)
    }

    /** From the first list row's label to the second's, in dp: the row's height plus any gap. */
    private fun listStep(): Float = dp(textTop(ROW_B) - textTop(ROW_A))

    private fun textTop(text: String): Float =
        composeRule.onNode(hasText(text), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top

    private fun dp(px: Float): Float = with(composeRule.density) { px.toDp().value }

    private companion object {
        const val FIRST_HYMN = "Leiset chunga cheng"
        const val SECOND_HYMN = "Eisem'a eihuhhing"
        const val ROW_A = "Row A"
        const val ROW_B = "Row B"
    }
}
