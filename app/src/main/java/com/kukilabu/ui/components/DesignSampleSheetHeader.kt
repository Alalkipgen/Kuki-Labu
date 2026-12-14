package com.kukilabu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

/*
 * SAMPLE BRANCH ONLY: the options for the sheets' close button and the
 * centred title row (see [DesignSample.closeStyle], [DesignSample.centredTitles]).
 */

/** The sheet close button: today's faint circle, a stronger circle, or a "Close" chip. */
@Composable
fun SampleCloseButton(contentDescription: String, onClick: () -> Unit) {
    val fill = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val ink = MaterialTheme.colorScheme.onSurface
    when (DesignSample.closeStyle) {
        DesignSample.CloseStyle.TODAY -> StyledCircleIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = contentDescription,
            onClick = onClick,
            size = 40.dp,
        )
        DesignSample.CloseStyle.STRONG_ROUND -> Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(fill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
            }
        }
        DesignSample.CloseStyle.CLOSE_CHIP -> Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(fill)
                    .heightIn(min = 36.dp)
                    .padding(start = 10.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = contentDescription,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = ink,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * A sheet title in the middle with the close button at the end; an
 * invisible twin of the close button at the start keeps the title truly
 * centred. A long title wraps instead of being cut.
 */
@Composable
fun SampleCentredTitleRow(
    title: String,
    fontSize: TextUnit,
    closeDescription: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.alpha(0f).clearAndSetSemantics {}) { SampleCloseButton(closeDescription) {} }
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Spacer(Modifier.width(8.dp))
        SampleCloseButton(closeDescription, onClose)
    }
}
