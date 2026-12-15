package com.kukilabu.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.styleCardShape

/**
 * The one dialog style: the frosted card ([StyledDialogSurface]) with
 * the title centred, 21 sp Bold, an optional [body] and [content] (a
 * text field), then pill buttons — [dismissLabel] and the action side
 * by side in two equal halves, or stacked full width with the action on
 * top when large text would cut either label. Without a [dismissLabel]
 * the action alone takes the full width. [danger] fills the action red
 * (Delete, Reset).
 */
@Composable
fun AppDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String? = null,
    body: String? = null,
    confirmEnabled: Boolean = true,
    danger: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    StyledDialogSurface(onDismissRequest = onDismiss) {
        Text(
            text = title,
            fontSize = 21.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { heading() },
        )
        if (body != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (content != null) {
            Spacer(Modifier.height(12.dp))
            content()
        }
        Spacer(Modifier.height(14.dp))
        val action: @Composable () -> Unit = {
            ActionPill(
                text = confirmLabel,
                onClick = onConfirm,
                kind = if (danger) PillKind.DANGER_FILLED else PillKind.PRIMARY,
                enabled = confirmEnabled,
            )
        }
        if (dismissLabel == null) {
            DialogButtons { action() }
        } else {
            DialogButtons {
                ActionPill(text = dismissLabel, onClick = onDismiss)
                action()
            }
        }
    }
}

/**
 * Dialog buttons, given dismiss first and the action last: two equal
 * halves side by side when every label fits its half, else stacked full
 * width with the action on top; one button takes the full width.
 */
@Composable
internal fun DialogButtons(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 10.dp.roundToPx()
        val half = (width - gap) / 2
        val sideBySide = measurables.size == 2 &&
            measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= half }
        if (sideBySide) {
            val placeables = measurables.map { it.measure(Constraints.fixedWidth(half)) }
            val height = placeables.maxOf { it.height }
            layout(width, height) {
                placeables.forEachIndexed { i, p ->
                    p.placeRelative(i * (half + gap), (height - p.height) / 2)
                }
            }
        } else {
            val stacked = measurables.reversed().map { it.measure(Constraints.fixedWidth(width)) }
            val height = stacked.sumOf { it.height } + gap * (stacked.size - 1)
            layout(width, height) {
                var y = 0
                stacked.forEach { p ->
                    p.placeRelative(0, y)
                    y += p.height + gap
                }
            }
        }
    }
}

/** A dialog's text field: full width, its corners following the style; [singleLine] = false gives four lines. */
@Composable
fun DialogTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 4,
        shape = styleCardShape(LocalAppStyle.current, 14.dp),
        modifier = modifier.fillMaxWidth(),
    )
}
