package com.kukilabu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * SAMPLE BRANCH ONLY: one dialog drawn in each of the app's three
 * dialog styles today — the plain Material dialog (setlists), the
 * frosted card with text buttons (Reset to default) and the frosted
 * card with pill buttons (Custom text size).
 */
@Composable
fun SampleDialog(
    title: String,
    body: String?,
    dismissLabel: String,
    confirmLabel: String,
    danger: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    field: (@Composable () -> Unit)? = null,
) {
    val confirmColour = if (danger) dangerColor() else MaterialTheme.colorScheme.primary
    when (DesignSample.dialogs) {
        DesignSample.Dialogs.FROSTED_TEXT_BUTTONS -> StyledDialogSurface(onDismissRequest = onDismiss) {
            Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            if (body != null) {
                Spacer(Modifier.height(10.dp))
                Text(body, fontSize = 15.sp, lineHeight = 22.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (field != null) {
                Spacer(Modifier.height(12.dp))
                field()
            }
            Spacer(Modifier.height(14.dp))
            DialogButtonPair(gap = 6.dp, equalWidths = false) {
                SampleTextButton(dismissLabel, MaterialTheme.colorScheme.primary, true, onDismiss)
                SampleTextButton(confirmLabel, confirmColour, confirmEnabled, onConfirm)
            }
        }
        DesignSample.Dialogs.FROSTED_PILL_BUTTONS -> StyledDialogSurface(onDismissRequest = onDismiss) {
            if (DesignSample.centredTitles) Text(
                title,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            ) else Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (body != null) {
                Spacer(Modifier.height(4.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (field != null) {
                Spacer(Modifier.height(12.dp))
                field()
            }
            Spacer(Modifier.height(14.dp))
            DialogButtonPair(gap = 10.dp, equalWidths = true) {
                ActionPill(text = dismissLabel, onClick = onDismiss)
                ActionPill(
                    text = confirmLabel,
                    onClick = onConfirm,
                    kind = if (danger) PillKind.DANGER_FILLED else PillKind.PRIMARY,
                    enabled = confirmEnabled,
                )
            }
        }
        else -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = {
                Column {
                    if (body != null) Text(body)
                    if (field != null) {
                        if (body != null) Spacer(Modifier.height(12.dp))
                        field()
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                    Text(confirmLabel, color = if (danger) dangerColor() else Color.Unspecified)
                }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(dismissLabel) } },
        )
    }
}

@Composable
private fun SampleTextButton(text: String, color: Color, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) color else color.copy(alpha = 0.4f),
            maxLines = 1,
        )
    }
}

/**
 * Cancel and the action side by side when both labels fit; stacked
 * (action on top) when large text would cut either one. [equalWidths]:
 * two equal halves side by side and full width stacked (pills); else
 * natural widths at the end (text buttons).
 */
@Composable
private fun DialogButtonPair(gap: Dp, equalWidths: Boolean, content: @Composable () -> Unit) {
    Layout(content = content, modifier = Modifier.fillMaxWidth()) { measurables, constraints ->
        val width = constraints.maxWidth
        val space = gap.roundToPx()
        val natural = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val sideBySide = if (equalWidths) natural.all { it <= (width - space) / 2 } else natural.sum() + space <= width
        if (sideBySide) {
            val placeables = measurables.mapIndexed { i, m ->
                val w = if (equalWidths) (width - space) / 2 else natural[i]
                m.measure(Constraints.fixedWidth(w))
            }
            val height = placeables.maxOf { it.height }
            layout(width, height) {
                var x = if (equalWidths) 0 else width - placeables.sumOf { it.width } - space
                placeables.forEach { p ->
                    p.placeRelative(x, (height - p.height) / 2)
                    x += p.width + space
                }
            }
        } else {
            // Action first, then Cancel.
            val ordered = measurables.reversed().map { m ->
                m.measure(if (equalWidths) Constraints.fixedWidth(width) else Constraints(maxWidth = width))
            }
            val height = ordered.sumOf { it.height } + space * (ordered.size - 1)
            layout(width, height) {
                var y = 0
                ordered.forEach { p ->
                    p.placeRelative(width - p.width, y)
                    y += p.height + space
                }
            }
        }
    }
}
