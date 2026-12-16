package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.settings.StyleCustomizerScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Customizer › Surface at a 200 % phone font size. Each card's title
 * shares its line with the preset note ("Preset default · Liquid
 * Glass"); the note used to take the whole width and squeeze the title
 * to one letter a line. Now the note moves under the title.
 */
@RunWith(AndroidJUnit4::class)
class CustomizerLargeTextTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun cardTitleKeepsItsWordsAtTheLargestText() {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) {
                KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                    StyleCustomizerScreen(container = container, settings = UserSettings(), onBack = {})
                }
            }
        }
        composeRule.waitUntilAtLeastOneExists(hasText(TITLE), TIMEOUT_MS)
        val layout = titleLayout()
        assertTrue("\"$TITLE\" took ${layout.lineCount} lines", layout.lineCount <= 2)
    }

    private fun titleLayout(): TextLayoutResult {
        val node = composeRule.onNode(hasText(TITLE), useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        val action = checkNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action)
        check(action(results))
        return results.first()
    }

    private companion object {
        const val TITLE = "CARD ARCHITECTURE"
        const val TIMEOUT_MS = 10_000L
    }
}
