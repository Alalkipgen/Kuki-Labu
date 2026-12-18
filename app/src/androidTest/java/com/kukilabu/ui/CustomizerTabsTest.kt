package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.KukiLabuApp
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.ui.settings.CUSTOMIZER_PAGER_TEST_TAG
import com.kukilabu.ui.settings.StyleCustomizerScreen
import com.kukilabu.ui.theme.KukiLabuTheme
import com.kukilabu.ui.theme.StyleMetrics
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Customize's tabs: a sideways swipe moves to the next tab, the
 * Bar / Pills choice reaches the tab track itself before Apply, and the
 * Lyrics tab's layout card is titled without a count.
 */
@RunWith(AndroidJUnit4::class)
class CustomizerTabsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun showCustomizer() {
        val container = ApplicationProvider.getApplicationContext<KukiLabuApp>().container
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                StyleCustomizerScreen(container = container, settings = UserSettings(), onBack = {})
            }
        }
        composeRule.waitUntilAtLeastOneExists(tab(SURFACE), TIMEOUT_MS)
    }

    private fun tab(name: String) = hasText(name) and isSelectable()

    /** The space between the Surface and Sliders tabs, in dp. */
    private fun tabGapDp(): Float {
        val surface = composeRule.onNode(tab(SURFACE)).fetchSemanticsNode().boundsInRoot
        val sliders = composeRule.onNode(tab(SLIDERS)).fetchSemanticsNode().boundsInRoot
        return with(composeRule.density) { (sliders.left - surface.right).toDp().value }
    }

    @Test
    fun aSwipeLeftOpensSliders() {
        showCustomizer()
        composeRule.onNode(tab(SURFACE)).assertIsSelected()
        composeRule.onNodeWithTag(CUSTOMIZER_PAGER_TEST_TAG).performTouchInput { swipeLeft() }
        // Book bar design (Bar / Pills) is on the Sliders page.
        composeRule.waitUntilAtLeastOneExists(hasText(PILLS), TIMEOUT_MS)
        composeRule.onNode(tab(SLIDERS)).assertIsSelected()
    }

    @Test
    fun pillsMakeTheTabTrackFourPillsBeforeApply() {
        showCustomizer()
        val barGap = tabGapDp()
        assertTrue("Bar: tabs share one track ($barGap dp apart)", barGap < 4f)
        composeRule.onNode(tab(SLIDERS)).performClick()
        composeRule.waitUntilAtLeastOneExists(hasText(PILLS), TIMEOUT_MS)
        composeRule.onNodeWithText(PILLS).performScrollTo().performClick()
        composeRule.waitForIdle()
        val pillGap = tabGapDp()
        assertTrue("Pills: tabs stand apart ($pillGap dp)", pillGap >= StyleMetrics.bookPillGap.value - 0.5f)
    }

    @Test
    fun theLyricsTabNamesItsLayoutsWithoutACount() {
        showCustomizer()
        composeRule.onNode(tab(LYRICS)).performClick()
        // Card titles show in capitals.
        composeRule.waitUntilAtLeastOneExists(hasText(LAYOUTS, ignoreCase = true), TIMEOUT_MS)
        composeRule.onNodeWithText(LAYOUTS, ignoreCase = true).performScrollTo()
        composeRule.onNodeWithText("designs)", substring = true, ignoreCase = true).assertDoesNotExist()
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
        const val LYRICS = "Lyrics"
        const val LAYOUTS = "Lyrics page layout"
        const val SURFACE = "Surface"
        const val SLIDERS = "Sliders"
        const val PILLS = "Pills"
    }
}
