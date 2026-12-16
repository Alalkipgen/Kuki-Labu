package com.kukilabu.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Each tab in the bottom bar is a 48 dp tall target, and TalkBack hears
 * its name once: the label names it, the icon adds nothing (D-92).
 */
@RunWith(AndroidJUnit4::class)
class DockTabTargetTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun everyTabIsA48DpTargetNamedOnce() {
        val tab = hasAnyAncestor(hasTestTag(TAB_DOCK_TEST_TAG)) and isSelectable()
        composeRule.waitUntil(TIMEOUT_MS) { composeRule.onAllNodes(tab).fetchSemanticsNodes().size == TABS }
        val minPx = with(composeRule.density) { 48.dp.toPx() }
        composeRule.onAllNodes(tab).fetchSemanticsNodes().forEach { node ->
            val text = node.config.getOrNull(SemanticsProperties.Text)?.map { it.text }
            assertEquals("one label per tab", 1, text?.size)
            assertNull("${text?.first()} is also an icon description", node.config.getOrNull(SemanticsProperties.ContentDescription))
            assertTrue("${text?.first()} is ${node.size.height} px tall", node.size.height >= minPx - 1f)
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val TABS = 4
    }
}
