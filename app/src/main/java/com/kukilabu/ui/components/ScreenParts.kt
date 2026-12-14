package com.kukilabu.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.domain.ChipFit
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.PanelPosition
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.panelDividerColor
import com.kukilabu.ui.theme.panelDividerWidth
import com.kukilabu.ui.theme.panelSegment
import com.kukilabu.ui.theme.panelSegmentShape
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.theme.usesListPanel
import kotlinx.coroutines.delay

/*
 * Shared pieces of the Search · Saved · Settings layout (D-42): the big
 * screen title, section and group headers, grouped panel rows, filter
 * chips and the Undo snackbar. Every piece takes its colours and
 * shapes from the active style (LocalAppStyle), so all styles share
 * one layout.
 */

/** The big screen title ("Search", "Saved", "Settings"): 36 sp bold, a heading for TalkBack. */
@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    Text(
        text = text,
        fontSize = 36.sp,
        lineHeight = 41.sp,
        letterSpacing = (-0.6).sp,
        fontWeight = if (style.surfaceKind == SurfaceKind.BRUTAL) FontWeight.Black else FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp)
            .semantics { heading() },
    )
}

/** A section title ("Recent", "Recently opened") with an optional text action on the right. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 2.dp, top = 22.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 20.sp,
            lineHeight = 25.sp,
            letterSpacing = (-0.2).sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (action != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = action,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
        }
    }
}

/** A result group label with its count in a soft pill ("In titles  65"); TalkBack reads [spokenLabel]. */
@Composable
fun GroupHeader(label: String, count: Int, spokenLabel: String, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 20.dp, bottom = 9.dp)
            .semantics(mergeDescendants = true) {
                heading()
                contentDescription = spokenLabel
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 15.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 1.dp),
        ) {
            Text(
                text = count.toString(),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
            )
        }
    }
}

/**
 * One row of a grouped list panel, drawing its own slice of the panel
 * (see [panelSegment]) with a hairline below unless it is the last row.
 * Editorial styles draw flat rows. The whole row is the tap target;
 * [onClick] = null for a row that only carries its own buttons.
 */
@Composable
fun PanelListRow(
    position: PanelPosition,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    minHeight: Dp = 56.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val style = LocalAppStyle.current
    val panel = style.usesListPanel()
    val shape = if (panel) panelSegmentShape(style, position) else RectangleShape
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
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = minHeight)
            .padding(start = if (panel) 14.dp else 6.dp, end = if (panel) 12.dp else 6.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

private val PanelNumberStyle = TextStyle(fontSize = 16.5.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")

/** The hymn number column of a panel row, in the accent colour. */
@Composable
fun PanelRowNumber(number: Int, width: Dp) {
    Text(
        text = number.toString(),
        style = PanelNumberStyle,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.width(width),
    )
}

/** The chip shape of the active style (square-ish for grid, brutal and cyber styles). */
fun styleChipShape(style: AppStyleSpec): Shape = when (style.surfaceKind) {
    SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
    SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
    SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
    else -> RoundedCornerShape(50)
}

private val ChipTextStyle = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
private val ChipGap = 6.dp
private val ChipDefaultPadding = 14.dp
private val ChipMinPadding = 8.dp
private val ChipRowInset = 14.dp
private val ChipHeight = 34.dp

/** Chips and tabs grow with the phone's font size only up to this scale (see docs/DECISIONS.md). */
internal const val ChipMaxFontScale = 1.15f

/** [size] as the phone's font size draws it, but never larger than [ChipMaxFontScale] × [size] in dp. */
@Composable
internal fun cappedFontSize(size: TextUnit): TextUnit = with(LocalDensity.current) {
    val capped = (size.value * ChipMaxFontScale).dp
    if (size.toDp() <= capped) size else capped.toSp()
}

/**
 * A row of filter chips (All · Houbungla · Ladeilhen · Lachom) as wide
 * as the search bar and the cards: each chip keeps its text width and
 * the spare room is shared out as equal side padding ([ChipFit]), so
 * the first chip starts and the last one ends on the same 14 dp lines.
 * Only when even 8 dp a side does not fit does the row scroll, so no
 * label is ever cut; then it fades out 44 dp at a side it can still
 * scroll towards. The text grows with the font size only up to
 * [ChipMaxFontScale]. Callers give it no side padding.
 * [soft] = the quieter Saved style (soft accent fill, accent text)
 * instead of the solid accent fill.
 */
@Composable
fun <T> FitChipRow(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    soft: Boolean = false,
    groupLabel: String? = null,
    rowInset: Dp = ChipRowInset,
) {
    // SAMPLE: Search and Saved as the joined bar; Saved solid like Search.
    if (DesignSample.selector == DesignSample.Selector.BAR_EVERYWHERE) {
        StyledSegmentedTrack(
            options = options,
            selected = selected,
            labelOf = { labelOf(it) },
            onSelect = onSelect,
            large = true,
            modifier = modifier.padding(horizontal = 14.dp),
        )
        return
    }
    val softFill = soft && DesignSample.selector == DesignSample.Selector.TODAY
    val measurer = rememberTextMeasurer()
    val fontSize = if (DesignSample.growText) ChipTextStyle.fontSize else cappedFontSize(ChipTextStyle.fontSize)
    val textStyle = MaterialTheme.typography.labelLarge.merge(ChipTextStyle).copy(fontSize = fontSize)
    val density = LocalDensity.current
    val haptics = rememberAppHaptics()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val fullLabels = options.map(labelOf)
        fun textWidthOf(labels: List<String>) = with(density) {
            labels.sumOf { measurer.measure(it, textStyle).size.width }.toDp()
        }
        fun paddingFor(labels: List<String>) = ChipFit.sidePadding(
            available = (maxWidth - rowInset * 2).value,
            textSum = textWidthOf(labels).value,
            count = options.size,
            gap = ChipGap.value,
            minPadding = ChipMinPadding.value + 0.5f,
        )
        // SAMPLE: under GROW_SHORT, short names when the full ones do not fit.
        val labels = DesignSample.labelsToDraw(fullLabels, options.indexOf(selected)) { paddingFor(it) != null }
        // Half a dp less a side keeps rounding from pushing the last chip
        // over the edge; SpaceBetween hands that back as gap.
        val fitPadding = paddingFor(labels)?.let { (it - 0.5f).dp }
        val fits = fitPadding != null
        val scroll = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (fits) Modifier
                    else Modifier
                        .fadeEdges(start = scroll.canScrollBackward, end = scroll.canScrollForward)
                        .horizontalScroll(scroll),
                )
                // 3 dp above and below keep the row 40 dp tall: room for the
                // chips' touch targets to reach past their 34 dp.
                .padding(horizontal = rowInset, vertical = 3.dp)
                .then(if (groupLabel != null) Modifier.semantics { contentDescription = groupLabel } else Modifier),
            horizontalArrangement = if (fits) Arrangement.SpaceBetween else Arrangement.spacedBy(ChipGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { optionIndex, option ->
                FilterChipPill(
                    label = labels[optionIndex],
                    spokenLabel = fullLabels[optionIndex].takeIf { it != labels[optionIndex] },
                    selected = option == selected,
                    soft = softFill,
                    horizontalPadding = fitPadding ?: ChipMinPadding,
                    fontSize = fontSize,
                    onClick = {
                        if (option != selected) haptics.segment()
                        onSelect(option)
                    },
                )
            }
        }
    }
}

/** One 34 dp filter chip in the active style. */
@Composable
fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    soft: Boolean = false,
    horizontalPadding: Dp = ChipDefaultPadding,
    fontSize: TextUnit = TextUnit.Unspecified,
    spokenLabel: String? = null,
) {
    val style = LocalAppStyle.current
    val shape = styleChipShape(style)
    val accent = MaterialTheme.colorScheme.primary
    val selectedBg = if (soft) accent.copy(alpha = if (style.isDark) 0.30f else 0.20f) else style.pillActiveBg
    val selectedText = if (soft) (if (style.isDark) MaterialTheme.colorScheme.onSurface else accent) else style.pillActiveText
    val chipHeight = DesignSample.chipHeightDp?.dp ?: ChipHeight
    Box(
        modifier = modifier
            .then(
                if (DesignSample.growText) Modifier.heightIn(min = chipHeight).padding(vertical = 0.dp)
                else Modifier.height(chipHeight),
            )
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(selectedBg, shape)
                } else {
                    Modifier.applyGlassOrStyleSurface(
                        style = style,
                        shape = shape,
                        fillColor = style.pillInactiveBg,
                        borderWidth = 1.dp,
                        borderColor = style.pillInactiveBorder,
                        cornerRadiusForClay = chipHeight / 2,
                    )
                },
            )
            .semantics {
                this.selected = selected
                if (spokenLabel != null) contentDescription = spokenLabel
            }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = if (DesignSample.growText) 5.dp else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.merge(ChipTextStyle),
            fontSize = fontSize,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) selectedText else style.pillInactiveText,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** "Show all 192" under a capped result group. */
@Composable
fun ShowAllButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    val shape = styleChipShape(style)
    Box(modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .clip(shape)
                .applyGlassOrStyleSurface(
                    style = style,
                    shape = shape,
                    fillColor = style.pillInactiveBg,
                    borderWidth = 1.dp,
                    borderColor = style.pillInactiveBorder,
                    cornerRadiusForClay = 20.dp,
                )
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

/**
 * A short-lived dark bar with an Undo action ("Recent searches cleared ·
 * Undo"), above the dock. It hides itself after about four seconds
 * (longer when the accessibility service asks for more time) and is
 * announced politely by TalkBack. [key] restarts the timer.
 */
@Composable
fun UndoSnackbar(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    onTimeout: () -> Unit,
    modifier: Modifier = Modifier,
    key: Any? = message,
) {
    val style = LocalAppStyle.current
    val a11y = LocalAccessibilityManager.current
    val timeout = rememberUpdatedState(onTimeout)
    LaunchedEffect(key) {
        val millis = a11y?.calculateRecommendedTimeoutMillis(
            4_200L,
            containsIcons = false,
            containsText = true,
            containsControls = true,
        ) ?: 4_200L
        delay(millis)
        timeout.value()
    }
    val bg = if (style.isDark) Color(0xF2E9EEFF) else Color(0xED0E1B4D)
    val fg = if (style.isDark) Color(0xFF0E1B4D) else Color.White
    val actionColor = if (style.isDark) Color(0xFF0B50DA) else Color(0xFFA9C4FF)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            fontSize = 15.sp,
            color = fg,
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onAction)
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = actionLabel, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = actionColor)
        }
    }
}

/** The red of destructive actions (Delete, Reset): a fixed red on light styles, the style's error colour on dark ones. */
@Composable
fun dangerColor(): Color {
    val style = LocalAppStyle.current
    return if (style.isDark) MaterialTheme.colorScheme.error else Color(0xFFD5281B)
}

/**
 * A card in the active style (glass, clay, brutal offset shadow, …) with
 * the style's corner radius; [onClick] makes the whole card one tap target.
 */
@Composable
fun StyledCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = styleCardShape(style)
    Box(modifier.fillMaxWidth()) {
        if (style.brutalShadow != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = 3.5.dp, y = 3.5.dp)
                    .clip(shape)
                    .background(style.brutalShadow),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .applyGlassOrStyleSurface(style = style, shape = shape)
                .clip(shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            content = content,
        )
    }
}

/**
 * How an [ActionPill] is filled: the accent fill, a quiet glass pill with
 * accent text, red text for a destructive action, or a red fill for the
 * confirming button of one ("Reset").
 */
enum class PillKind { PRIMARY, SECONDARY, DANGER, DANGER_FILLED }

/** A 46 dp pill button with an optional leading icon ("+ New setlist", "Import", "Share", "Delete"). */
@Composable
fun ActionPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    kind: PillKind = PillKind.SECONDARY,
    enabled: Boolean = true,
) {
    val style = LocalAppStyle.current
    val shape = styleChipShape(style)
    val danger = dangerColor()
    val content = when (kind) {
        PillKind.PRIMARY -> style.pillActiveText
        PillKind.SECONDARY -> MaterialTheme.colorScheme.primary
        PillKind.DANGER -> danger
        PillKind.DANGER_FILLED -> Color.White
    }
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .heightIn(min = 46.dp)
            .clip(shape)
            .then(
                when (kind) {
                    PillKind.PRIMARY -> Modifier.background(style.pillActiveBg, shape)
                    PillKind.DANGER_FILLED -> Modifier.background(danger, shape)
                    else ->
                        Modifier.applyGlassOrStyleSurface(
                            style = style,
                            shape = shape,
                            fillColor = style.pillInactiveBg,
                            borderWidth = 1.dp,
                            borderColor = style.pillInactiveBorder,
                            cornerRadiusForClay = 23.dp,
                        )
                },
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * An empty list, said kindly: an icon in a soft circle, a title, one line
 * on what to do, and an optional button ("No favourites yet" · Browse Library).
 */
@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val accent = MaterialTheme.colorScheme.primary
    StyledCard(modifier.padding(top = 16.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                fontSize = 20.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                fontSize = 15.5.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (action != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                ActionPill(text = action, onClick = onAction, kind = PillKind.PRIMARY)
            }
        }
    }
}

/**
 * The fill of a bottom sheet in the active style: a solid pale (or navy)
 * sheet on glass, so lyrics and lists never show through it; the style's
 * raised surface otherwise.
 */
fun styleSheetColor(style: AppStyleSpec): Color = when {
    style.surfaceKind == SurfaceKind.GLASS && style.isDark -> Color(0xFF0D1B35)
    style.surfaceKind == SurfaceKind.GLASS -> Color(0xFFF4F7FF)
    else -> style.colors.surfaceContainerHigh
}

/**
 * The small title bar that fades in at the top once the big
 * [ScreenTitle] has scrolled away ("Settings", 17.5 sp bold). It only
 * repeats the title, so accessibility services skip it. A 1 px hairline
 * and a soft shadow under it show where the rows slide beneath (D-52).
 */
@Composable
fun CollapsedTitleBar(text: String, visible: Boolean, modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    val hairline = if (style.isDark) Color.White.copy(alpha = 0.12f) else Color(0x29465AAA)
    val shadow = if (style.isDark) Color.Black.copy(alpha = 0.30f) else Color(0x1A14204F)
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val line = 1f
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(shadow, Color.Transparent),
                            startY = size.height,
                            endY = size.height + 8.dp.toPx(),
                        ),
                        topLeft = Offset(0f, size.height),
                        size = Size(size.width, 8.dp.toPx()),
                    )
                    drawRect(hairline, topLeft = Offset(0f, size.height - line), size = Size(size.width, line))
                }
                .then(
                    if (style.surfaceKind == SurfaceKind.GLASS) {
                        Modifier.applyGlassOrStyleSurface(style = style, shape = RectangleShape, borderWidth = 0.dp)
                    } else {
                        Modifier.background(style.canvasBg.copy(alpha = 0.97f))
                    },
                )
                .heightIn(min = 52.dp)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                fontSize = 17.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 56.dp, vertical = 14.dp),
            )
        }
    }
}
