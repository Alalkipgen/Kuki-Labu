package com.kukilabu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import com.kukilabu.domain.TitleCase
import com.kukilabu.ui.theme.PanelPosition
import com.kukilabu.ui.theme.panelDividerColor
import com.kukilabu.ui.theme.panelDividerWidth
import com.kukilabu.ui.theme.panelSegment
import com.kukilabu.ui.theme.panelSegmentShape
import com.kukilabu.ui.theme.usesListPanel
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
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
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.BadgeKind
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.bentoTileColors
import com.kukilabu.ui.theme.brutalTileBg
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.theme.numberBadgeStyle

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
    val title = remember(hymn.title) { TitleCase.display(hymn.title) }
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
                            fontWeight = FontWeight.SemiBold,
                            color = style.badgeText,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                } else {
                    Text(
                        text = hymn.number.toString().padStart(2, '0'),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = style.badgeText,
                        modifier = Modifier.width(32.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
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
                if (trailingContent != null) {
                    Spacer(Modifier.width(8.dp))
                    trailingContent()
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
                    text = title,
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
            if (trailingContent != null) {
                Spacer(Modifier.width(6.dp))
                trailingContent()
            }
        }
    }
}

/** Test tag on every Library hymn row, so UI tests can tell a row from the Continue card. */
const val HYMN_ROW_TEST_TAG = "hymn_row"

/**
 * Width of the number column for a list whose highest number is
 * [maxNumber]: wide enough for its digits at the current font scale,
 * and the same for every row so the titles line up.
 */
@Composable
fun rememberHymnNumberWidth(maxNumber: Int): Dp {
    val digits = maxOf(2, maxNumber.toString().length)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = HymnNumberTextStyle
    return remember(digits, density, style) {
        val px = measurer.measure("0".repeat(digits), style).size.width
        with(density) { px.toDp() } + 8.dp
    }
}

/**
 * A list's hymn number (Library, Search, Saved, a setlist): 16 sp Medium
 * with tabular digits so the column lines up, in the font picked in
 * Settings like every other text. A bare TextStyle would drop that font
 * and draw the system one, so the family is copied in here.
 */
internal val HymnNumberTextStyle: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = TextStyle(
        fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
    )

/**
 * One hymn in the Library's grouped list panel: the number in the
 * accent colour, the title in Title Case (up to two lines, three at
 * very large font scales, never cut mid-word by a fixed length), no
 * chevron — the whole row is the tap target (≥ 52 dp). [position]
 * picks this row's slice of the panel; Editorial styles draw flat rows
 * with a hairline instead. A user-chosen badge style still applies.
 */
@Composable
fun HymnPanelRow(
    hymn: HymnSummary,
    position: PanelPosition,
    numberWidth: Dp,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val variants = LocalUiVariants.current
    val title = remember(hymn.title) { TitleCase.display(hymn.title) }
    val panel = style.usesListPanel()
    val shape = if (panel) panelSegmentShape(style, position) else RectangleShape
    val verticalPad = when (variants.listDensity) {
        ListDensityVariant.COMPACT -> 8.dp
        ListDensityVariant.BALANCED -> 12.dp
        ListDensityVariant.COZY -> 16.dp
    }
    val maxLines = if (LocalDensity.current.fontScale >= 1.6f) 3 else 2
    val dividerColor = style.panelDividerColor()
    val dividerWidth = style.panelDividerWidth()
    val dividerInset = if (panel) 14.dp else 6.dp
    val showDivider = !position.roundsBottom

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (panel) Modifier.panelSegment(style, position) else Modifier)
            .clip(shape)
            .then(
                if (showDivider) {
                    Modifier.drawBehind {
                        val y = size.height - dividerWidth.toPx() / 2f
                        drawLine(
                            color = dividerColor,
                            start = Offset(dividerInset.toPx(), y),
                            end = Offset(size.width - dividerInset.toPx(), y),
                            strokeWidth = dividerWidth.toPx(),
                        )
                    }
                } else {
                    Modifier
                },
            )
            .testTag(HYMN_ROW_TEST_TAG)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 52.dp)
            .padding(horizontal = if (panel) 14.dp else 6.dp, vertical = verticalPad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (variants.badgeStyle != null) {
            HymnNumberBadge(style = style, number = hymn.number)
            Spacer(Modifier.width(12.dp))
        } else {
            Text(
                text = hymn.number.toString(),
                style = HymnNumberTextStyle,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.width(numberWidth),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = title,
            style = AppType.rowTitle.copy(
                fontWeight = if (style.surfaceKind == SurfaceKind.BRUTAL) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun HymnNumberBadge(style: AppStyleSpec, number: Int) {
    val badge = style.numberBadgeStyle()
    when (badge.badgeKind) {
        BadgeKind.TYPO_ONLY -> {
            // Spotify Pro Teal: clean borderless track number
            Text(
                text = number.toString().padStart(2, '0'),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = badge.badgeText,
                modifier = Modifier.widthIn(min = 32.dp),
            )
        }

        BadgeKind.OUTLINE_RING -> {
            // Minimalist Monochrome: hollow circular black outline ring
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 34.dp, minHeight = 34.dp)
                    .clip(CircleShape)
                    .border(1.25.dp, badge.badgeBorder ?: badge.badgeText, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badge.badgeText,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        BadgeKind.BENTO_CYCLE -> {
            val (bg, fg) = bentoTileColors(number)
            val shape = RoundedCornerShape(badge.badgeRadius)
            Box(
                modifier = Modifier
                    .widthIn(min = 38.dp)
                    .heightIn(min = 30.dp)
                    .clip(shape)
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        BadgeKind.BRUTAL_CYCLE -> {
            val bg = brutalTileBg(number)
            val shape = RoundedCornerShape(badge.badgeRadius)
            Box(
                modifier = Modifier
                    .widthIn(min = 38.dp)
                    .heightIn(min = 30.dp)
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
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        BadgeKind.CYBER_CHAMFER -> {
            val shape = CutCornerShape(badge.badgeRadius)
            Box(
                modifier = Modifier
                    .widthIn(min = 46.dp)
                    .heightIn(min = 32.dp)
                    .clip(shape)
                    .background(badge.badgeBg)
                    .border(1.dp, badge.badgeBorder ?: badge.badgeText, shape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "[${number.toString().padStart(2, '0')}]",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    color = badge.badgeText,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        BadgeKind.CLAY_CIRCLE -> {
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 36.dp, minHeight = 36.dp)
                    .clip(CircleShape)
                    .background(badge.badgeBg)
                    .border(1.dp, Color(0xCCFFFFFF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badge.badgeText,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        BadgeKind.MONOSPACE_TAG -> {
            val shape = RoundedCornerShape(badge.badgeRadius)
            Box(
                modifier = Modifier
                    .widthIn(min = 46.dp)
                    .heightIn(min = 32.dp)
                    .clip(shape)
                    .background(badge.badgeBg)
                    .let { m -> if (badge.badgeBorder != null) m.border(1.dp, badge.badgeBorder, shape) else m },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "[${number.toString().padStart(2, '0')}]",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    color = badge.badgeText,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        BadgeKind.GLASS_CHIP, BadgeKind.PILL_FILLED -> {
            val shape = RoundedCornerShape(badge.badgeRadius)
            Box(
                modifier = Modifier
                    .widthIn(min = 38.dp)
                    .heightIn(min = 30.dp)
                    .clip(shape)
                    .background(badge.badgeBg)
                    .let { m -> if (badge.badgeBorder != null) m.border(1.dp, badge.badgeBorder, shape) else m },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badge.badgeText,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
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
    size: Dp = 34.dp,
) {
    StyledCircleButton(onClick = onClick, modifier = modifier, active = active, size = size) { tint ->
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size / 2),
        )
    }
}

/**
 * The round button behind [StyledCircleIconButton], for content other
 * than one icon (the reader's "Aa"); [content] gets the tint to use.
 * When [contentDescription] is set it replaces the content's semantics.
 */
@Composable
fun StyledCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    size: Dp = 34.dp,
    contentDescription: String? = null,
    content: @Composable (tint: Color) -> Unit,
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
        else -> size / 2
    }

    Box(modifier = modifier.size(size)) {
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
                .size(size)
                .applyGlassOrStyleSurface(
                    style = style,
                    shape = shape,
                    fillColor = if (active) style.pillActiveBg else style.iconButtonBg,
                    borderWidth = if (style.surfaceKind == SurfaceKind.BRUTAL) 2.dp else style.cardBorderWidth,
                    borderColor = if (active) style.pillActiveBg else style.iconButtonBorder,
                    cornerRadiusForClay = radius,
                )
                .clickable(role = Role.Button, onClick = onClick)
                .then(
                    if (contentDescription != null) {
                        Modifier.clearAndSetSemantics {
                            this.contentDescription = contentDescription
                            role = Role.Button
                            onClick { onClick(); true }
                        }
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            content(if (active) style.pillActiveText else style.iconButtonTint)
        }
    }
}

/**
 * Bespoke themed modal dialog container replacing generic AlertDialog so dialogs
 * match every UI style (Liquid Glass frosted rim, Neo-Brutal shadow, Cyber cut,
 * etc.); [AppDialog] lays out every dialog inside it.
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
            style = AppType.smallLabel,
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
            .background(style.badgeBg.copy(alpha = style.badgeBg.alpha * 0.72f))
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
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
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
        style = AppType.body,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 24.dp),
    )
}
