package com.kukilabu.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Children side by side, centred. When they don't fit the width (large
 * system text), children are left out in [dropOrder] (child indices)
 * until the rest fit, so nothing is cut to "Po…" (D-79). At least one
 * child always stays. Use for icon + label pills and chips.
 */
@Composable
fun FitRow(
    dropOrder: List<Int>,
    modifier: Modifier = Modifier,
    gap: Dp = 6.dp,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val placeables = measurables.map { it.measure(Constraints(maxHeight = constraints.maxHeight)) }
        val shown = placeables.indices.toMutableList()
        fun width() = shown.sumOf { placeables[it].width } + gapPx * (shown.size - 1).coerceAtLeast(0)
        for (index in dropOrder) {
            if (width() <= constraints.maxWidth || shown.size <= 1) break
            shown.remove(index)
        }
        val contentWidth = width()
        val layoutWidth = contentWidth.coerceIn(constraints.minWidth, constraints.maxWidth)
        val layoutHeight = (shown.maxOfOrNull { placeables[it].height } ?: 0)
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(layoutWidth, layoutHeight) {
            var x = ((layoutWidth - contentWidth) / 2).coerceAtLeast(0)
            shown.forEach { index ->
                val placeable = placeables[index]
                placeable.placeRelative(x, (layoutHeight - placeable.height) / 2)
                x += placeable.width + gapPx
            }
        }
    }
}
