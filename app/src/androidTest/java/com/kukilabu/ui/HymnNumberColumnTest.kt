package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.domain.BadgeStyleOverride
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.ui.components.PanelRowNumber
import com.kukilabu.ui.components.rememberHymnNumberWidth
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A chosen number badge style shows in every hymn row's number column
 * (D-91): at double font size the titles after a one-digit and a
 * four-digit badge still start in one column, no badge runs into its
 * title, and TalkBack hears the number, not "[1234]".
 */
@RunWith(AndroidJUnit4::class)
class HymnNumberColumnTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun chosenBadgesKeepTitlesInOneColumnAtDoubleFontSize() {
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) {
                Column {
                    BadgeStyleOverride.entries.forEach { badge ->
                        KukiLabuTheme(
                            choice = ThemeChoice.LIGHT,
                            systemDark = false,
                            variantOverrides = UiVariantOverrides(badgeStyle = badge),
                        ) {
                            val width = rememberHymnNumberWidth(LONG)
                            listOf(SHORT, LONG).forEach { number ->
                                Row(Modifier.fillMaxWidth()) {
                                    PanelRowNumber(number, width)
                                    Spacer(Modifier.width(6.dp))
                                    Text(text = title(badge, number), modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        // The merged tree, as TalkBack reads it: a badge clears its inner
        // text, which the unmerged tree still lists (6 nodes, not 4).
        val badges = composeRule.onAllNodesWithText(LONG.toString()).fetchSemanticsNodes()
        assertEquals(BadgeStyleOverride.entries.size, badges.size)
        BadgeStyleOverride.entries.forEachIndexed { i, badge ->
            val short = composeRule.onNodeWithText(title(badge, SHORT)).fetchSemanticsNode().positionInRoot.x
            val long = composeRule.onNodeWithText(title(badge, LONG)).fetchSemanticsNode().positionInRoot.x
            assertEquals("$badge titles line up", short, long, 1f)
            val badgeRight = badges[i].positionInRoot.x + badges[i].size.width
            assertTrue("$badge badge runs into its title", badgeRight <= long + 1f)
        }
        val raw = composeRule.onAllNodesWithText("[$LONG]").fetchSemanticsNodes()
        assertTrue("TalkBack hears the tag's brackets", raw.isEmpty())
    }

    private fun title(badge: BadgeStyleOverride, number: Int) = "Title ${badge.name} $number"

    private companion object {
        const val SHORT = 7
        const val LONG = 1234
    }
}
