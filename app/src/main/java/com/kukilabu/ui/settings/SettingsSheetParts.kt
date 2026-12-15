package com.kukilabu.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.styleSheetColor
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.panelDividerColor
import com.kukilabu.ui.theme.panelDividerWidth
import com.kukilabu.ui.theme.styleCardShape
import kotlinx.coroutines.launch
import com.kukilabu.ui.components.SampleCentredTitleRow
import com.kukilabu.ui.components.SampleCloseButton
import com.kukilabu.ui.components.DesignSample

/*
 * The pieces every Settings sheet shares (D-49): the sheet itself
 * (28 dp top corners, a 40 dp close button), 54 dp sheet buttons, the
 * 22 dp inner cards, labels, the round −/+ buttons and the expandable
 * rows of About and Open-source licences.
 */

/** How a Settings sheet's top reads: a plain title, a title with an icon, or no title (the hero sheets). */
internal data class SheetHeader(
    val title: String?,
    val icon: ImageVector? = null,
    /** Shows a round ← before a centred title (Open-source licences → About). */
    val onBack: (() -> Unit)? = null,
    val backDescription: String? = null,
)

/**
 * A Settings bottom sheet. With a [SheetHeader.title] it has a title row
 * and a close button; without one (About, App updates) the close
 * button floats at the top end over the sheet's own hero header.
 * [content] gets a `close` that slides the sheet away before dismissing.
 * [canDismiss] = false keeps a swipe or a tap outside from closing it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSheet(
    header: SheetHeader,
    onDismiss: () -> Unit,
    canDismiss: Boolean = true,
    onCloseRequest: (() -> Unit)? = null,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val style = LocalAppStyle.current
    val dismissAllowed by rememberUpdatedState(canDismiss)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { value -> value != SheetValue.Hidden || dismissAllowed },
    )
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }
    val closeButton: @Composable () -> Unit = {
        SampleCloseButton(stringResource(R.string.settings_close), onCloseRequest ?: close)
    }
    ModalBottomSheet(
        onDismissRequest = { if (dismissAllowed) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = styleSheetColor(style),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        if (header.title == null) {
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) { content(close) }
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 16.dp),
                ) { closeButton() }
            }
        } else if (DesignSample.centredTitles && header.onBack == null && header.icon == null) {
            SampleCentredTitleRow(
                title = header.title,
                fontSize = 26.sp,
                closeDescription = stringResource(R.string.settings_close),
                onClose = onCloseRequest ?: close,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
            content(close)
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (header.onBack != null) 16.dp else 22.dp, end = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (header.onBack != null) {
                    StyledCircleIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = header.backDescription ?: stringResource(R.string.settings_back),
                        onClick = header.onBack,
                        size = 40.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                if (header.icon != null) {
                    Icon(
                        imageVector = header.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = header.title,
                    fontSize = if (header.onBack != null) 22.sp else 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = if (header.onBack != null) TextAlign.Center else TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                if (header.onBack != null) Spacer(Modifier.width(8.dp))
                closeButton()
            }
            content(close)
        }
    }
}

/**
 * A 54 dp sheet button: the accent gradient with white text when
 * [filled], a quiet card-coloured pill with accent text otherwise.
 */
@Composable
internal fun SheetButton(
    text: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(27.dp)
    val tint = if (filled) Color.White else primary
    Row(
        modifier = modifier
            .heightIn(min = 54.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .then(
                if (filled) {
                    Modifier.background(Brush.verticalGradient(listOf(primary.copy(alpha = 0.86f), primary)))
                } else {
                    Modifier
                        .background(style.cardBg)
                        .border(1.dp, style.cardBorder, shape)
                },
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(8.dp))
        }
        // Long labels ("Check again" in a narrow half) shrink a little
        // instead of being cut off.
        BasicText(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = tint,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = 17.sp, stepSize = 0.5.sp),
        )
    }
}

/** Two sheet buttons side by side: the quiet one, then the main one a little wider (1 : 1.45). */
@Composable
internal fun SheetButtonRow(
    secondary: @Composable (Modifier) -> Unit,
    primary: @Composable (Modifier) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        secondary(Modifier.weight(1f))
        primary(Modifier.weight(1.45f))
    }
}

/** A 22 dp card inside a sheet (the preview, credits, links). */
@Composable
internal fun SheetCard(
    modifier: Modifier = Modifier,
    background: Brush? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = styleCardShape(style, 22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (background != null) Modifier.background(background) else Modifier.background(style.cardBg))
            .border(style.cardBorderWidth, style.cardBorder, shape),
        content = content,
    )
}

/** The hairline between rows of a [SheetCard]. */
@Composable
internal fun SheetCardDivider(start: Dp = 0.dp) {
    val style = LocalAppStyle.current
    Box(
        Modifier
            .padding(start = start)
            .fillMaxWidth()
            .heightIn(min = style.panelDividerWidth(), max = style.panelDividerWidth())
            .background(style.panelDividerColor()),
    )
}

/** A bold 19 sp label above a control ("Text size", "Start delay"). */
@Composable
internal fun SheetLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { heading() },
    )
}

/** Spaced capitals over a group ("CREDITS", "FONTS"); [accent] colours them blue (the licences sheet). */
@Composable
internal fun SheetCaps(text: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Text(
        text = text.uppercase(),
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.semantics { heading() },
    )
}

/** A muted caption under a control. */
@Composable
internal fun SheetCaption(text: String, modifier: Modifier = Modifier, center: Boolean = false) {
    Text(
        text = text,
        fontSize = 14.5.sp,
        lineHeight = 21.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        modifier = modifier,
    )
}

/** A round −/+ button (44 dp, or 56 dp for the duration): card fill, a fine rim, the accent icon. */
@Composable
internal fun RoundStepButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp = 44.dp,
    enabled: Boolean = true,
) {
    val style = LocalAppStyle.current
    Box(
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(style.cardBg)
            .border(1.dp, style.cardBorder, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
    }
}

/** A soft accent pill with bold accent text ("16 sp", "See book", "Read licence"); tappable when [onClick] is set. */
@Composable
internal fun SoftPill(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp = 34.dp,
    onClick: (() -> Unit)? = null,
    contentDescription: String? = null,
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .heightIn(min = height)
            .clip(RoundedCornerShape(50))
            .background(primary.copy(alpha = 0.14f))
            .then(
                if (onClick != null) {
                    Modifier
                        .clickable(role = Role.Button, onClick = onClick)
                        .then(
                            if (contentDescription != null) {
                                Modifier.clearAndSetSemantics {
                                    this.contentDescription = contentDescription
                                    role = Role.Button
                                }
                            } else {
                                Modifier
                            },
                        )
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = primary, maxLines = 1)
    }
}

/**
 * A row that opens and closes (a credits book, a licence): bold title,
 * muted subtitle, a turning chevron; [action] sits before the chevron
 * while open ("See book"); [body] shows under it while open.
 * TalkBack reads it as a button with an Expanded / Collapsed state.
 */
@Composable
internal fun ExpandableRow(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    action: (@Composable () -> Unit)? = null,
    body: @Composable ColumnScope.() -> Unit,
) {
    val turn by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
    val expandedLabel = stringResource(R.string.settings_expanded)
    val collapsedLabel = stringResource(R.string.settings_collapsed)
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics(mergeDescendants = true) {
                        stateDescription = if (expanded) expandedLabel else collapsedLabel
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (action == null || !expanded) {
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(24.dp)
                            .rotate(turn),
                    )
                }
            }
            if (action != null && expanded) {
                Spacer(Modifier.width(8.dp))
                action()
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onToggle)
                        .semantics {
                            contentDescription = title
                            stateDescription = expandedLabel
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(24.dp)
                            .rotate(turn),
                    )
                }
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                content = body,
            )
        }
    }
}

/** A link row inside a card ("Source code on GitHub"): icon, accent text, chevron. */
@Composable
internal fun SheetLinkRow(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            text = text,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = com.kukilabu.ui.theme.LocalAppIcons.current.chevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** The GitHub mark (Material Icons has none), drawn from its 24-unit path. */
internal val GitHubIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "GitHub",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = PathParser().parsePathString(GITHUB_PATH).toNodes(),
        fill = SolidColor(Color.Black),
    ).build()
}

private const val GITHUB_PATH =
    "M12 .5C5.73.5.5 5.73.5 12a11.5 11.5 0 0 0 7.86 10.91c.58.11.79-.25.79-.56v-2.02c-3.2.7-3.87-1.37-3.87-1.37" +
        "-.52-1.33-1.28-1.69-1.28-1.69-1.04-.71.08-.7.08-.7 1.15.08 1.76 1.18 1.76 1.18 1.03 1.76 2.69 1.25 3.35.96" +
        ".1-.74.4-1.25.73-1.54-2.55-.29-5.24-1.28-5.24-5.68 0-1.26.45-2.28 1.18-3.09-.12-.29-.51-1.46.11-3.04 0 0" +
        " .97-.31 3.17 1.18a11 11 0 0 1 5.77 0c2.2-1.49 3.17-1.18 3.17-1.18.63 1.58.23 2.75.11 3.04.74.81 1.18 1.83" +
        " 1.18 3.09 0 4.41-2.69 5.39-5.25 5.67.41.36.78 1.06.78 2.14v3.17c0 .31.21.68.8.56A11.5 11.5 0 0 0 23.5 12" +
        "C23.5 5.73 18.27.5 12 .5z"
