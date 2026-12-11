package com.kukilabu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.theme.LocalAppStyle

/**
 * Balanced styled hymn card used across Library, Favourites, Collections, and History.
 * Sized so 7-8 cards are visible at once while preserving each of the 10 UI styles.
 */
@Composable
fun HymnListRow(
    hymn: HymnSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val shape = RoundedCornerShape(style.cardRadius)
    val badgeShape = RoundedCornerShape(style.badgeRadius)
    val numberLabel = if (style.badgeMonospace) {
        "[${hymn.number.toString().padStart(2, '0')}]"
    } else {
        hymn.number.toString()
    }

    Box(modifier = modifier.fillMaxWidth()) {
        if (style.brutalShadow != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 2.dp, y = 2.dp)
                    .clip(shape)
                    .background(style.brutalShadow),
            )
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .clip(shape)
                .clickable(onClick = onClick),
            shape = shape,
            color = style.cardBg,
            border = BorderStroke(style.cardBorderWidth, style.cardBorder),
            shadowElevation = style.cardElevation,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(if (style.badgeMonospace) 46.dp else 36.dp)
                        .height(34.dp)
                        .clip(badgeShape)
                        .background(style.badgeBg)
                        .let { m ->
                            if (style.badgeBorder != null) {
                                m.border(1.dp, style.badgeBorder, badgeShape)
                            } else {
                                m
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = numberLabel,
                        fontSize = if (style.badgeMonospace) 12.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = if (style.badgeMonospace) FontFamily.Monospace else null,
                        color = style.badgeText,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = hymn.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Compact circular icon button styled according to the active UI theme. */
@Composable
fun StyledCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val style = LocalAppStyle.current
    Surface(
        onClick = onClick,
        modifier = modifier.size(36.dp),
        shape = CircleShape,
        color = if (active) style.pillActiveBg else style.iconButtonBg,
        border = BorderStroke(
            style.cardBorderWidth,
            if (active) style.pillActiveBg else style.iconButtonBorder,
        ),
        shadowElevation = if (style.cardElevation > 0.dp) 1.dp else 0.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) style.pillActiveText else style.iconButtonTint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Reusable empty-state message for list screens. */
@Composable
fun AppEmptyState(message: String, modifier: Modifier = Modifier) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 24.dp),
    )
}
