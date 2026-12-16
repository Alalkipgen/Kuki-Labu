package com.kukilabu.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The standard layer's sizes, one source for every theme: Liquid Glass's
 * values. A theme's look may change how a box is painted (shape, border,
 * material, decorations drawn over or behind it), never the box: its size,
 * position, insets or touch target. See docs/DESIGN.md.
 */
object StyleMetrics {
    // The big screen title ("Search", "Saved", "Settings").
    val screenTitleStart: Dp = 20.dp
    val screenTitleEnd: Dp = 20.dp
    val screenTitleTop: Dp = 10.dp
    val screenTitleBottom: Dp = 16.dp

    // List rows on a panel: the hymn row and the settings-style row.
    val hymnRowMinHeight: Dp = 52.dp
    val listRowMinHeight: Dp = 56.dp
    val rowInset: Dp = 14.dp
    val listRowEndInset: Dp = 12.dp
    val hymnRowVertical: Dp = 12.dp
    val listRowVertical: Dp = 9.dp
    val rowNumberGap: Dp = 6.dp

    // The floating tab dock.
    val dockSideMargin: Dp = 24.dp
    val dockVerticalMargin: Dp = 5.dp
    val dockInnerHorizontal: Dp = 6.dp
    val dockInnerVertical: Dp = 3.5.dp
    val dockItemMinHeight: Dp = 48.dp
    val dockItemVertical: Dp = 4.dp
    val dockItemVerticalIconOnly: Dp = 8.dp
    val dockIcon: Dp = 18.dp
    val dockIconIconOnly: Dp = 20.dp
    val dockIconLabelGap: Dp = 2.dp

    /** How tall the dock stands above the navigation bar. */
    val dockFootprint: Dp = dockVerticalMargin * 2 + dockInnerVertical * 2 + dockItemMinHeight

    // The Hymn of the Day card.
    val heroHorizontal: Dp = 13.dp
    val heroVertical: Dp = 8.dp
    val heroLabelGap: Dp = 3.dp
    val heroButtonGap: Dp = 12.dp
    val heroButton: Dp = 28.dp
    val heroButtonIcon: Dp = 18.dp

    // The Continue card.
    val continueMinHeight: Dp = 64.dp
    val continueHorizontal: Dp = 12.dp
    val continueVertical: Dp = 10.dp
    val continueButton: Dp = 44.dp
    val continueIcon: Dp = 24.dp
    val continuePlayIcon: Dp = 22.dp
    val continueGap: Dp = 12.dp
    val continueEndGap: Dp = 10.dp

    // The default lyrics layout's verse disc and its digits (fixed, so they stay inside at any font size).
    val verseBadge: Dp = 24.dp
    val verseBadgeDigits: Dp = 13.dp
}
