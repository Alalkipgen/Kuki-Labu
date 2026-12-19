package com.kukilabu.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.LocalUiVariants
import com.kukilabu.ui.theme.PanelPosition
import com.kukilabu.ui.theme.StyleMetrics
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.disabledContent
import com.kukilabu.ui.theme.disabledFill
import com.kukilabu.ui.theme.onDangerFill
import com.kukilabu.ui.theme.panelDividerColor
import com.kukilabu.ui.theme.panelDividerWidth
import com.kukilabu.ui.theme.panelSegment
import com.kukilabu.ui.theme.separateHymnCards
import com.kukilabu.ui.theme.rememberDisplayWeight
import com.kukilabu.ui.theme.shapes
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.theme.styleType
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
    val weight = rememberDisplayWeight(style.styleType.screenTitleWeight, text)
    Text(
        text = text,
        style = AppType.screenTitle,
        fontWeight = weight.current,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = weight::onLayout,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = StyleMetrics.screenTitleStart,
                end = StyleMetrics.screenTitleEnd,
                top = StyleMetrics.screenTitleTop,
                bottom = StyleMetrics.screenTitleBottom,
            )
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
            style = AppType.section,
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
                    style = AppType.button,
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
            text = label.uppercase(),
            style = AppType.caps,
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
                style = AppType.smallLabel,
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
    minHeight: Dp = StyleMetrics.listRowMinHeight,
    content: @Composable RowScope.() -> Unit,
) {
    val style = LocalAppStyle.current
    val variants = LocalUiVariants.current
    val panel = style.usesListPanel()
    // Hymn rows follow the Customizer's hymn list layout, as Library's do:
    // with separate cards every row is a whole card, a gap below all but the last.
    val separate = style.separateHymnCards(variants.hymnListLayout)
    val drawn = if (separate) PanelPosition.ONLY else position
    val shape = if (panel) style.shapes.panelSegment(drawn, style.cardRadius) else RectangleShape
    val dividerColor = style.panelDividerColor()
    val dividerWidth = style.panelDividerWidth()
    val dividerInset = if (panel) StyleMetrics.rowInset else StyleMetrics.flatDividerInset
    val showDivider = !drawn.roundsBottom
    // Hymn rows follow the Customizer's list density, as Library's do.
    val densityPad = variants.listDensity.rowPaddingDelta()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (separate && !position.roundsBottom) Modifier.padding(bottom = StyleMetrics.separateCardGap) else Modifier)
            .then(if (panel) Modifier.panelSegment(style, drawn) else Modifier)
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
            // Flat rows keep their content where a panel row puts it; only the hairline is wider.
            .padding(
                start = StyleMetrics.rowInset,
                end = StyleMetrics.listRowEndInset,
                top = StyleMetrics.listRowVertical + densityPad,
                bottom = StyleMetrics.listRowVertical + densityPad,
            ),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * The hymn number column of a hymn row (Library, Search, Saved, a
 * setlist), in the accent colour, or in the badge style the owner chose
 * in the Customizer (D-91). [width] comes from [rememberHymnNumberWidth],
 * which fits the widest badge too.
 */
@Composable
fun PanelRowNumber(number: Int, width: Dp) {
    if (LocalUiVariants.current.badgeStyle != null) {
        Box(modifier = Modifier.width(width), contentAlignment = Alignment.CenterStart) {
            HymnNumberBadge(style = LocalAppStyle.current, number = number)
        }
    } else {
        Text(
            text = number.toString(),
            style = HymnNumberTextStyle,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(width),
        )
    }
}

/** Chips and tabs grow with the phone's font size only up to this scale (see docs/DECISIONS.md). */
internal const val ChipMaxFontScale = 1.15f

/** [size] as the phone's font size draws it, but never larger than [ChipMaxFontScale] × [size] in dp. */
@Composable
internal fun cappedFontSize(size: TextUnit): TextUnit = with(LocalDensity.current) {
    val capped = (size.value * ChipMaxFontScale).dp
    if (size.toDp() <= capped) size else capped.toSp()
}

/** "Show all 192" under a capped result group. */
@Composable
fun ShowAllButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    val shape = style.shapes.chip()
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
                style = AppType.button,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

/**
 * A short-lived dark bar with an Undo action ("Recent searches cleared ·
 * Undo"), above the dock, or a message alone when [actionLabel] is null
 * ("Backup saved"). It hides itself after about four seconds (longer
 * when the accessibility service asks for more time) and is announced
 * politely by TalkBack. [key] restarts the timer.
 */
@Composable
fun UndoSnackbar(
    message: String,
    actionLabel: String?,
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
            containsControls = actionLabel != null,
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
            style = AppType.supporting,
            color = fg,
            modifier = Modifier.weight(1f).padding(top = 8.dp, bottom = 8.dp, end = if (actionLabel == null) 12.dp else 0.dp),
        )
        if (actionLabel != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = actionLabel, style = AppType.button, color = actionColor)
            }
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

/**
 * A 46 dp pill button with an optional leading icon ("+ New setlist", "Import", "Share", "Delete").
 * Its label is one line; a button alone in a card whose label carries a word
 * the user must read ("Did you mean “mijousen”?") passes [maxLines] 2 so a
 * large font size wraps it instead of cutting the word.
 */
@Composable
fun ActionPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    kind: PillKind = PillKind.SECONDARY,
    enabled: Boolean = true,
    maxLines: Int = 1,
) {
    val style = LocalAppStyle.current
    val shape = style.shapes.chip()
    val danger = dangerColor()
    val filled = kind == PillKind.PRIMARY || kind == PillKind.DANGER_FILLED
    // A filled button that cannot be pressed yet turns a quiet grey pill
    // rather than a see-through accent one.
    val asleep = filled && !enabled
    val content = when {
        asleep -> style.disabledContent()
        kind == PillKind.PRIMARY -> style.pillActiveText
        kind == PillKind.SECONDARY -> MaterialTheme.colorScheme.primary
        kind == PillKind.DANGER -> danger
        else -> style.onDangerFill()
    }
    Row(
        modifier = modifier
            .alpha(if (enabled || filled) 1f else 0.45f)
            .heightIn(min = 46.dp)
            .clip(shape)
            .then(
                when {
                    asleep -> Modifier.background(style.disabledFill(), shape)
                    kind == PillKind.PRIMARY -> Modifier.background(style.pillActiveBg, shape)
                    kind == PillKind.DANGER_FILLED -> Modifier.background(danger, shape)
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
            .padding(horizontal = 18.dp, vertical = if (maxLines > 1) 8.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = AppType.button,
            color = content,
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * An empty list, said kindly: an icon in a soft circle, a title, one line
 * on what to do, and an optional button ("No favourites yet" · Browse Library,
 * "No matches for …" · Did you mean …?).
 */
@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    body: String?,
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
                style = AppType.title,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            if (body != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = body,
                    style = AppType.body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (action != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                // Two lines at large font sizes: the suggested word is the point of the button.
                ActionPill(text = action, onClick = onAction, kind = PillKind.PRIMARY, maxLines = 2)
            }
        }
    }
}

/**
 * The fill of a bottom sheet in the active style: the style's own page
 * colour, under the backdrop [StyledBottomSheet] draws, so the theme's
 * cards stand out on a sheet as they do on a screen and nothing behind
 * the sheet shows through.
 */
fun styleSheetColor(style: AppStyleSpec): Color = style.canvasBg

/**
 * The small title bar that fades in at the top once the big
 * [ScreenTitle] has scrolled away ("Settings", 17.5 sp bold). It only
 * repeats the title, so accessibility services skip it. A 1 px hairline
 * and a soft shadow under it show where the rows slide beneath (D-52).
 */
@Composable
fun CollapsedTitleBar(text: String, visible: Boolean, modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    val hairline = style.decor.collapsedHairline
    val shadow = style.decor.collapsedShadow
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
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = text,
                style = AppType.title,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}
