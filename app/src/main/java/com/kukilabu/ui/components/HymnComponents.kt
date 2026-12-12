package com.kukilabu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.BadgeKind
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.bentoTileColors
import com.kukilabu.ui.theme.brutalTileBg
import com.kukilabu.ui.theme.styleCardShape

/**
 * Architecturally distinct hymn row that transforms its geometry, surface shader,
 * badge construction, and elevation for each of the 12 UI styles.
 */
@Composable
fun HymnListRow(
    hymn: HymnSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current

    // Nordic Zen: Cardless serene editorial book row with refined hairline divider
    if (style.surfaceKind == SurfaceKind.EDITORIAL_FLAT) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .clickable(onClick = onClick),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = hymn.number.toString().padStart(2, '0'),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = style.badgeText,
                    modifier = Modifier.width(34.dp),
                )
                Text(
                    text = hymn.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = style.badgeText.copy(alpha = 0.55f),
                    modifier = Modifier.size(16.dp),
                )
            }
            HorizontalDivider(thickness = 0.75.dp, color = style.cardBorder)
        }
        return
    }

    val shape = styleCardShape(style)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (style.surfaceKind == SurfaceKind.CLAY) Modifier.padding(horizontal = 2.dp, vertical = 1.dp) else Modifier),
    ) {
        // Neo-Brutal Pop: hard solid black offset drop shadow
        if (style.brutalShadow != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.5.dp, y = 3.5.dp)
                    .clip(shape)
                    .background(style.brutalShadow),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .applyGlassOrStyleSurface(
                    style = style,
                    shape = shape,
                    fillColor = style.cardBg,
                    borderWidth = style.cardBorderWidth,
                    borderColor = style.cardBorder,
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HymnNumberBadge(style = style, number = hymn.number)
            Spacer(Modifier.width(12.dp))
            Text(
                text = hymn.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = if (style.surfaceKind == SurfaceKind.BRUTAL) FontWeight.ExtraBold else FontWeight.SemiBold,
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
                tint = if (style.surfaceKind == SurfaceKind.BRUTAL) {
                    Color(0xFF111111)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                },
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun HymnNumberBadge(style: AppStyleSpec, number: Int) {
    when (style.badgeKind) {
        BadgeKind.TYPO_ONLY -> {
            // Spotify Pro Teal: clean borderless track number
            Text(
                text = number.toString().padStart(2, '0'),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = style.badgeText,
                modifier = Modifier.width(32.dp),
            )
        }

        BadgeKind.OUTLINE_RING -> {
            // Minimalist Monochrome: hollow circular black outline ring
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(1.25.dp, style.badgeBorder ?: style.badgeText, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = style.badgeText,
                    maxLines = 1,
                )
            }
        }

        BadgeKind.BENTO_CYCLE -> {
            val (bg, fg) = bentoTileColors(number)
            val shape = RoundedCornerShape(style.badgeRadius)
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(34.dp)
                    .clip(shape)
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                )
            }
        }

        BadgeKind.BRUTAL_CYCLE -> {
            val bg = brutalTileBg(number)
            val shape = RoundedCornerShape(style.badgeRadius)
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(34.dp)
                    .clip(shape)
                    .background(bg)
                    .border(2.dp, Color(0xFF111111), shape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF111111),
                    maxLines = 1,
                )
            }
        }

        BadgeKind.CYBER_CHAMFER -> {
            val shape = CutCornerShape(style.badgeRadius)
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(32.dp)
                    .clip(shape)
                    .background(style.badgeBg)
                    .border(1.dp, style.badgeBorder ?: style.badgeText, shape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "[${number.toString().padStart(2, '0')}]",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = style.badgeText,
                    maxLines = 1,
                )
            }
        }

        BadgeKind.CLAY_CIRCLE -> {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(style.badgeBg)
                    .border(1.dp, Color(0xCCFFFFFF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = style.badgeText,
                    maxLines = 1,
                )
            }
        }

        BadgeKind.MONOSPACE_TAG -> {
            val shape = RoundedCornerShape(style.badgeRadius)
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(32.dp)
                    .clip(shape)
                    .background(style.badgeBg)
                    .let { m -> if (style.badgeBorder != null) m.border(1.dp, style.badgeBorder, shape) else m },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "[${number.toString().padStart(2, '0')}]",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = style.badgeText,
                    maxLines = 1,
                )
            }
        }

        BadgeKind.GLASS_CHIP, BadgeKind.PILL_FILLED -> {
            val shape = RoundedCornerShape(style.badgeRadius)
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(34.dp)
                    .clip(shape)
                    .background(style.badgeBg)
                    .let { m -> if (style.badgeBorder != null) m.border(1.dp, style.badgeBorder, shape) else m },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = style.badgeText,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Compact action button styled to match the active UI architecture (Glass, Clay, Brutal, Cyber, Swiss). */
@Composable
fun StyledCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val style = LocalAppStyle.current
    val shape: Shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(6.dp)
        else -> CircleShape
    }
    val radius = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> 4.dp
        SurfaceKind.BRUTAL -> 6.dp
        SurfaceKind.CYBER_CUT -> 6.dp
        else -> 18.dp
    }

    Box(modifier = modifier.size(34.dp)) {
        if (style.brutalShadow != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 2.dp, y = 2.dp)
                    .clip(shape)
                    .background(style.brutalShadow),
            )
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .applyGlassOrStyleSurface(
                    style = style,
                    shape = shape,
                    fillColor = if (active) style.pillActiveBg else style.iconButtonBg,
                    borderWidth = if (style.surfaceKind == SurfaceKind.BRUTAL) 2.dp else style.cardBorderWidth,
                    borderColor = if (active) style.pillActiveBg else style.iconButtonBorder,
                    cornerRadiusForClay = radius,
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) style.pillActiveText else style.iconButtonTint,
                modifier = Modifier.size(17.dp),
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
