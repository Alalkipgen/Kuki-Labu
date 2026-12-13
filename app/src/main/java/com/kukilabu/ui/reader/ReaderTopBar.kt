package com.kukilabu.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.LyricsHeaderStyle
import com.kukilabu.domain.LyricsNumberStyle
import com.kukilabu.ui.components.StyledCircleButton
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.applyGlassOrStyleSurface

/** Height the lyrics list leaves free at its top for the floating bar. */
internal val ReaderTopBarHeight = 74.dp

private val BarButton = 46.dp
private val BarGap = 8.dp
private val BarInset = 8.dp

// The middle column stays clear of the buttons on both sides, so the
// number is centred on the screen: back on the left, Aa and ⋮ on the right.
private val CenterInset = BarInset + BarButton + BarGap + BarButton + 4.dp

/**
 * The lyrics page's top bar: ← · number · Aa · ⋮. It floats over the
 * lyrics; once the title scrolls under it ([collapsed]) it turns into a
 * glass pill with the title below a smaller number and a reading
 * progress line. In Classic the number lives in the header, so the
 * middle stays empty until the pill shows "2 · Title". The number (and
 * the Classic pill) opens the go-to-number keypad.
 */
@Composable
internal fun ReaderTopBar(
    headerStyle: LyricsHeaderStyle,
    numberStyle: LyricsNumberStyle,
    number: Int,
    title: String,
    collapsed: Boolean,
    progress: () -> Float,
    accentColor: Color,
    textColor: Color,
    metaColor: Color,
    onBack: () -> Unit,
    onNumberClick: () -> Unit,
    onOpenReading: () -> Unit,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val icons = LocalAppIcons.current
    val pillAlpha by animateFloatAsState(if (collapsed) 1f else 0f, label = "barPill")
    val numberLabel = stringResource(R.string.reader_number_go_to, number)
    val pillShape = RoundedCornerShape(31.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            // Taps on the bar's empty parts must not reach the lyrics
            // below (an edge tap there turns the page).
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
    ) {
        if (pillAlpha > 0f) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = pillAlpha }
                    .applyGlassOrStyleSurface(
                        style = style,
                        shape = pillShape,
                        fillColor = style.navBg,
                        borderWidth = style.cardBorderWidth.coerceAtLeast(1.dp),
                        borderColor = style.navBorder,
                        cornerRadiusForClay = 31.dp,
                    ),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = BarInset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StyledCircleIconButton(
                icon = icons.arrowBack,
                contentDescription = stringResource(R.string.reader_back),
                onClick = onBack,
                size = BarButton,
            )
            Spacer(Modifier.weight(1f))
            StyledCircleButton(
                onClick = onOpenReading,
                size = BarButton,
                contentDescription = stringResource(R.string.reader_settings),
            ) { tint ->
                Text("Aa", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = tint)
            }
            Spacer(Modifier.size(BarGap))
            StyledCircleIconButton(
                icon = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.reader_more_options),
                onClick = onOpenMore,
                size = BarButton,
            )
        }

        if (headerStyle != LyricsHeaderStyle.CLASSIC) {
            val numberSize by animateFloatAsState(if (collapsed) 21f else 31f, label = "barNumber")
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = CenterInset)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button, onClick = onNumberClick)
                    .clearAndSetSemantics {
                        contentDescription = numberLabel
                        role = Role.Button
                        onClick { onNumberClick(); true }
                    }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                TopBarNumber(
                    number = number,
                    numberStyle = numberStyle,
                    sizeSp = numberSize,
                    accentColor = accentColor,
                    textColor = textColor,
                )
                AnimatedVisibility(
                    visible = collapsed,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Text(
                        text = title,
                        fontSize = 12.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 156.dp).padding(bottom = 4.dp),
                    )
                }
            }
        } else {
            AnimatedVisibility(
                visible = collapsed,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = BarInset + BarButton + 4.dp, end = CenterInset),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button, onClick = onNumberClick)
                        .clearAndSetSemantics {
                            contentDescription = numberLabel
                            role = Role.Button
                            onClick { onNumberClick(); true }
                        }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = number.toString(),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                    )
                    Text(
                        text = " · ",
                        fontSize = 16.sp,
                        color = metaColor,
                        maxLines = 1,
                    )
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    DropMark(accentColor, 18.dp)
                }
            }
        }

        if (collapsed) {
            ProgressLine(
                progress = progress,
                color = accentColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 22.dp, end = 22.dp, bottom = 5.dp)
                    .fillMaxWidth()
                    .height(4.dp),
            )
        }
    }
}

/**
 * The hymn number as the top bar shows it, in the Customizer's Top Bar
 * Number style, with the small ▾ that says it opens the keypad.
 * [sizeSp] is the plain number's size; the boxed styles scale from it.
 */
@Composable
internal fun TopBarNumber(
    number: Int,
    numberStyle: LyricsNumberStyle,
    sizeSp: Float,
    accentColor: Color,
    textColor: Color,
) {
    val style = LocalAppStyle.current
    val markSize = (sizeSp * 0.7f).dp
    when (numberStyle) {
        LyricsNumberStyle.GLASS_PILL -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = number.toString(),
                fontSize = sizeSp.sp,
                lineHeight = (sizeSp * 1.1f).sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
            )
            DropMark(accentColor, markSize)
        }
        LyricsNumberStyle.SOLID_ACCENT -> Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(style.pillActiveBg)
                .padding(start = (sizeSp * 0.45f).dp, end = (sizeSp * 0.2f).dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = number.toString(),
                fontSize = (sizeSp * 0.72f).sp,
                lineHeight = (sizeSp * 1.05f).sp,
                fontWeight = FontWeight.ExtraBold,
                color = style.pillActiveText,
                maxLines = 1,
            )
            DropMark(style.pillActiveText, markSize * 0.85f)
        }
        LyricsNumberStyle.SWISS_MONO -> Row(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(style.cardBg)
                .border(1.25.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                .padding(start = 6.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "[ ${number.toString().padStart(2, '0')} ]",
                fontSize = (sizeSp * 0.62f).sp,
                lineHeight = (sizeSp * 1.05f).sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                color = accentColor,
                maxLines = 1,
            )
            DropMark(accentColor, markSize * 0.8f)
        }
        LyricsNumberStyle.MINIMAL_SLASH -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = number.toString().padStart(2, '0'),
                fontSize = (sizeSp * 0.9f).sp,
                lineHeight = (sizeSp * 1.1f).sp,
                fontWeight = FontWeight.Black,
                color = textColor,
                maxLines = 1,
            )
            DropMark(textColor.copy(alpha = 0.6f), markSize)
        }
    }
}

/** The small ▾ beside a number that opens the keypad; decorative. */
@Composable
internal fun DropMark(color: Color, size: Dp) {
    Icon(
        imageVector = Icons.Rounded.ArrowDropDown,
        contentDescription = null,
        tint = color.copy(alpha = color.alpha * 0.8f),
        modifier = Modifier.size(size),
    )
}

/** A thin reading-progress line: a faint track with the read part in [color], read at draw time. */
@Composable
internal fun ProgressLine(progress: () -> Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.drawBehind {
            val radius = CornerRadius(size.height / 2, size.height / 2)
            drawRoundRect(color.copy(alpha = 0.16f), cornerRadius = radius)
            val read = size.width * progress().coerceIn(0f, 1f)
            if (read > 0f) drawRoundRect(color, size = Size(read, size.height), cornerRadius = radius)
        },
    )
}
