package com.kukilabu.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.ui.components.CategoryPager
import com.kukilabu.ui.theme.KukiLabuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The pager under a book bar, Search's filters and Saved's tabs picks
 * the page a swipe is heading for while the finger is still down, so
 * the bar above moves with the finger, not after the page comes to
 * rest; a drag let go short springs back and hands the bar back.
 */
@RunWith(AndroidJUnit4::class)
class CategoryPagerTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theBarMovesWhileTheFingerIsStillDown() {
        showPager()
        composeRule.onNodeWithTag(PAGER).performTouchInput {
            down(Offset(width * 0.9f, centerY))
            repeat(STEPS) { moveBy(Offset(-width * 0.6f / STEPS, 0f), delayMillis = 16) }
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onNodeWithTag(PAGES[1]).getBoundsInRoot().left > 1.dp)
        assertEquals("picked while the finger is down", PAGES[1], selected)

        composeRule.onNodeWithTag(PAGER).performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(0f, composeRule.onNodeWithTag(PAGES[1]).getBoundsInRoot().left.value, 1f)
        assertEquals(PAGES[1], selected)
    }

    @Test
    fun aDragLetGoShortSpringsBackAndHandsTheBarBack() {
        showPager()
        composeRule.onNodeWithTag(PAGER).performTouchInput {
            down(Offset(width * 0.9f, centerY))
            repeat(STEPS) { moveBy(Offset(-width * 0.3f / STEPS, 0f), delayMillis = 16) }
            // Hold still, so the release is not a fling.
            moveBy(Offset.Zero, delayMillis = 300)
            up()
        }
        composeRule.waitForIdle()
        assertEquals(0f, composeRule.onNodeWithTag(PAGES[0]).getBoundsInRoot().left.value, 1f)
        assertEquals(PAGES[0], selected)
    }

    private var selected by mutableStateOf(PAGES.first())

    private fun showPager() {
        composeRule.setContent {
            KukiLabuTheme(choice = ThemeChoice.LIGHT, systemDark = false) {
                CategoryPager(
                    categories = PAGES,
                    selected = selected,
                    onSelect = { selected = it },
                    modifier = Modifier.fillMaxSize().testTag(PAGER),
                ) { page ->
                    Box(Modifier.fillMaxSize().testTag(page))
                }
            }
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val PAGER = "pager"
        val PAGES = listOf("first", "second", "third")
        const val STEPS = 10
    }
}
