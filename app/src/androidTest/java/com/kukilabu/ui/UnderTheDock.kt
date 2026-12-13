package com.kukilabu.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo

/**
 * Tab screens scroll under the floating dock (D-52), so `performScrollTo()`
 * can stop with a row just inside the list but behind the dock, where a
 * tap lands on a tab instead. This scrolls the row into view and then
 * on by however much the dock still covers it (plus a little room); the
 * list's bottom padding (dock + 26 dp) always leaves space to do so.
 * The lyrics page floats its own dock over the lyrics the same way;
 * pass [dockTag] = [com.kukilabu.ui.reader.READER_DOCK_TEST_TAG] there.
 */
fun SemanticsNodeInteraction.performScrollToAboveDock(
    rule: ComposeTestRule,
    dockTag: String = TAB_DOCK_TEST_TAG,
): SemanticsNodeInteraction {
    performScrollTo()
    rule.waitForIdle()
    val node = fetchSemanticsNode("performScrollToAboveDock() failed.")
    val dockTop = rule.onNodeWithTag(dockTag).fetchSemanticsNode().boundsInRoot.top
    val covered = node.boundsInRoot.bottom - dockTop
    if (covered > 0f) {
        val scrollable = generateSequence(node.parent) { it.parent }
            .first { SemanticsActions.ScrollBy in it.config }
        val room = 8f * node.layoutInfo.density.density
        rule.runOnUiThread {
            scrollable.config[SemanticsActions.ScrollBy].action?.invoke(0f, covered + room)
        }
        rule.waitForIdle()
    }
    return this
}
