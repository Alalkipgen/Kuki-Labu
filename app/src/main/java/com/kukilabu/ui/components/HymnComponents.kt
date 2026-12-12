package com.kukilabu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kukilabu.domain.ListDensityVariant
import com.kukilabu.domain.model.HymnSummary
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.BadgeKind
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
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
    bookTag: String? = null,
    compactClean: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val density = LocalUiVariants.current.listDensity
    val rowVerticalPad = when (density) {
        ListDensityVariant.COMPACT -> 4.5.dp
        ListDensityVariant.BALANCED -> 7.dp
        ListDensityVariant.COZY -> 11.dp
    }
    val flatVerticalPad = when (density) {
        ListDensityVariant.COMPACT -> 6.dp
        ListDensityVariant.BALANCED -> 8.5.dp
        ListDensityVariant.COZY -> 12.dp
    }

    // Nordic Zen or ultra-clean compact Favourites row: cardless serene editorial row with hairline divider
    if (style.surfaceKind == SurfaceKind.EDITORIAL_FLAT || compactClean) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .clickable(onClick = onClick),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = flatVerticalPad),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (compactClean) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(50))
                            .background(style.badgeBg.takeIf { it != Color.Transparent } ?: style.chorusBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "#${hymn.number}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = style.badgeText,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                } else {
                    Text(
                        text = hymn.number.toString().padStart(2, '0'),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = style.badgeText,
                        modifier = Modifier.width(32.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hymn.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 18.5.sp,
                            fontWeight = if (compactClean) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!bookTag.isNullOrBlank()) {
                        Text(
                            text = bookTag,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                if (trailingContent != null) {
                    trailingContent()
                } else {
                    Icon(
                        imageVector = icons.chevronRight,
                        contentDescription = null,
                        tint = style.badgeText.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp),
                    )
                }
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
                .padding(horizontal = 12.dp, vertical = rowVerticalPad),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HymnNumberBadge(style = style, number = hymn.number)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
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
                )
                if (!bookTag.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    StyledBookTagChip(bookTag)
                }
            }
            Spacer(Modifier.width(6.dp))
            if (trailingContent != null) {
                trailingContent()
            } else {
                Icon(
                    imageVector = icons.chevronRight,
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
}

@Composable
fun HymnNumberBadge(style: AppStyleSpec, number: Int) {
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
                    .height(30.dp)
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
                    .height(30.dp)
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
                    .height(30.dp)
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

/**
 * Full-width segmented pill track that adapts cleanly to all 12 UI styles
 * without ever truncating labels on compact phone screens.
 */
@Composable
fun <T> StyledSegmentedTrack(
    options: List<T>,
    selected: T,
    labelOf: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val style = LocalAppStyle.current
    val trackShape: Shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(8.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(10.dp)
        else -> RoundedCornerShape(50)
    }
    val itemShape: Shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(2.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> RoundedCornerShape(50)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        if (style.brutalShadow != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.dp, y = 3.dp)
                    .clip(trackShape)
                    .background(style.brutalShadow),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .applyGlassOrStyleSurface(
                    style = style,
                    shape = trackShape,
                    fillColor = style.pillInactiveBg,
                    borderWidth = style.cardBorderWidth,
                    borderColor = style.pillInactiveBorder,
                    cornerRadiusForClay = 24.dp,
                )
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(itemShape)
                        .background(if (isSelected) style.pillActiveBg else Color.Transparent)
                        .clickable { onSelect(option) }
                        .padding(horizontal = 4.dp, vertical = if (compact) 3.5.dp else 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = labelOf(option),
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) style.pillActiveText else style.pillInactiveText,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        if (isSelected && style.accentDot != null) {
                            Spacer(Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(style.accentDot),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bespoke themed modal dialog container replacing generic AlertDialog so dialogs
 * match all 12 UI styles (Liquid Glass frosted rim, Neo-Brutal shadow, Cyber cut, etc.).
 */
@Composable
fun StyledDialogSurface(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = styleCardShape(style, style.heroRadius)
    val dialogFill = when {
        style.surfaceKind == SurfaceKind.GLASS && style.isDark -> Color(0xEB0D1B35)
        style.surfaceKind == SurfaceKind.GLASS -> Color(0xF0F4F8FF)
        else -> style.colors.surfaceContainerHigh
    }
    val dialogBorder = when {
        style.surfaceKind == SurfaceKind.GLASS && style.isDark -> Brush.linearGradient(
            listOf(Color(0xCCBAE6FD), Color(0x447DD3FC), Color(0x88A855F7)),
        )
        style.surfaceKind == SurfaceKind.GLASS -> Brush.linearGradient(
            listOf(Color(0xFFFFFFFF), Color(0x88DBEAFE), Color(0xEEFFFFFF)),
        )
        else -> null
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = true),
    ) {
        Box(modifier = modifier.fillMaxWidth()) {
            if (style.brutalShadow != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .clip(shape)
                        .background(style.brutalShadow),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(dialogFill)
                    .then(
                        if (dialogBorder != null) {
                            Modifier.border(1.5.dp, dialogBorder, shape)
                        } else if (style.cardBorder != Color.Transparent) {
                            Modifier.border(style.cardBorderWidth, style.cardBorder, shape)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                content = content,
            )
        }
    }
}

/** Compact pill badge for numeric readouts (e.g., 22sp, 1.5x, 2:30). */
@Composable
fun StyledValuePill(
    text: String,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(6.dp)
        else -> RoundedCornerShape(50)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(style.badgeBg)
            .then(
                if (style.badgeBorder != null) Modifier.border(1.dp, style.badgeBorder, shape)
                else Modifier,
            )
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = if (style.badgeMonospace) FontFamily.Monospace else null,
            color = style.badgeText,
            maxLines = 1,
        )
    }
}

/** Subtle book tag chip for Favourites, History, and Search result cards. */
@Composable
fun StyledBookTagChip(
    text: String,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(3.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(4.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(4.dp)
        else -> RoundedCornerShape(50)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(style.badgeBg.copy(alpha = if (style.badgeBg == Color.Transparent) 0f else 0.72f))
            .then(
                if (style.surfaceKind == SurfaceKind.EDITORIAL_FLAT || style.surfaceKind == SurfaceKind.BRUTAL) {
                    Modifier.border(0.75.dp, style.cardBorder, shape)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (style.badgeBg == Color.Transparent) MaterialTheme.colorScheme.onSurfaceVariant else style.badgeText,
            maxLines = 1,
        )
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
