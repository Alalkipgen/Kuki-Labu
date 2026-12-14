package com.kukilabu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
                SampleTextButton(dismissLabel, MaterialTheme.colorScheme.primary, true, onDismiss)
                SampleTextButton(confirmLabel, confirmColour, confirmEnabled, onConfirm)
            }
        }
        DesignSample.Dialogs.FROSTED_PILL_BUTTONS -> StyledDialogSurface(onDismissRequest = onDismiss) {
            Text(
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionPill(text = dismissLabel, onClick = onDismiss, modifier = Modifier.weight(1f))
                ActionPill(
                    text = confirmLabel,
                    onClick = onConfirm,
                    kind = if (danger) PillKind.DANGER_FILLED else PillKind.PRIMARY,
                    enabled = confirmEnabled,
                    modifier = Modifier.weight(1f),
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
