package com.kukilabu.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.frostedGlassColors

/**
 * How the collapsed top-bar pill is painted. [followsTheme] keeps the
 * theme's own surface (glass, clay, …) because the page text already
 * reads on it. When a page tint or a fixed-polarity layout flips the
 * text against the theme (Night on a light theme; Sky, Lavender, Cream,
 * Mint or Manuscript on a dark one), the pill is a plain [fill] instead:
 * a glass surface paints its own tint and would ignore the fill.
 */
internal data class ReaderTopBarPill(
    val fill: Color,
    val border: Color,
    val followsTheme: Boolean,
)

/** Picks the collapsed pill so the page text ([textColor]) always reads on it. */
internal fun resolveReaderTopBarPill(
    style: AppStyleSpec,
    textColor: Color,
): ReaderTopBarPill {
    val lightText = textColor.luminance() > 0.5f
    return when {
        lightText == style.isDark -> ReaderTopBarPill(style.navBg, style.navBorder, followsTheme = true)
        lightText -> ReaderTopBarPill(Color(0xEB141824), Color(0x38FFFFFF), followsTheme = false)
        else -> ReaderTopBarPill(Color(0xEBFFFFFF), Color(0x280F172A), followsTheme = false)
    }
}

/**
 * What the number sits on: the top of the lyrics page ([page]) while the
 * bar is open, the collapsed pill once it shows. Glass is measured as
 * painted, its frosted tint and sheen, and as its plain fill (no blur).
 */
internal fun readerTopBarNumberBackdrops(style: AppStyleSpec, textColor: Color, page: Color, collapsed: Boolean): List<Color> {
    if (!collapsed) return listOf(page)
    val pill = resolveReaderTopBarPill(style, textColor)
    val plain = pill.fill.compositeOver(page)
    return if (pill.followsTheme && style.surfaceKind == SurfaceKind.GLASS) style.frostedGlassColors() + plain else listOf(plain)
}

/** The Swiss Mono number's box: the accent at this alpha. */
internal const val SWISS_MONO_TINT = 0.12f

/** Height the lyrics list leaves free at its top for the floating bar. */
internal val ReaderTopBarHeight = 74.dp

private val BarButton = 46.dp
private val BarGap = 8.dp
private val BarInset = 8.dp

/** The Aa glyph's size: 18 sp at the default font scale, fixed like an icon. */
private val AaGlyphSize = 18.dp

// The middle column stays clear of the buttons on both sides, so the
// number is centred on the screen: back on the left, Aa and ⋮ on the right.
private val CenterInset = BarInset + BarButton + BarGap + BarButton + 4.dp

/**
 * The lyrics page's top bar: ← · number · Aa · ⋮. It floats over the
 * lyrics; once the title scrolls under it ([collapsed]) it turns into a
 * glass pill with the number and the title on one line and a thin
 * reading progress line along its bottom edge ([showProgress]: not
 * while auto-scroll is paused, when the dock has its own). In Classic
 * the number lives in the header, so the middle stays empty until the
 * pill shows. The number (and the collapsed line) opens the
 * go-to-number keypad.
 */
@Composable
internal fun ReaderTopBar(
    headerStyle: LyricsHeaderStyle,
    numberStyle: LyricsNumberStyle,
    number: Int,
    title: String,
    collapsed: Boolean,
    progress: () -> Float,
    showProgress: Boolean,
    accentColor: Color,
    textColor: Color,
    pageColor: Color,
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
            val pill = resolveReaderTopBarPill(style, textColor)
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = pillAlpha }
                    .then(
                        if (pill.followsTheme) {
                            Modifier.applyGlassOrStyleSurface(
                                style = style,
                                shape = pillShape,
                                fillColor = pill.fill,
                                borderWidth = style.cardBorderWidth.coerceAtLeast(1.dp),
                                borderColor = pill.border,
                                cornerRadiusForClay = 31.dp,
                            )
                        } else {
                            Modifier
                                .clip(pillShape)
                                .background(pill.fill)
                                .border(1.dp, pill.border, pillShape)
                        },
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
                // "Aa" is this button's icon, so like the icons beside it it
                // keeps its size under a large system font scale instead
                // of spilling out of the 46 dp circle (D-63).
                Text(
                    "Aa",
                    fontSize = with(LocalDensity.current) { AaGlyphSize.toSp() },
                    fontWeight = FontWeight.SemiBold,
                    color = tint,
                    maxLines = 1,
                    softWrap = false,
                )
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
            AnimatedVisibility(
                visible = !collapsed,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = CenterInset),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button, onClick = onNumberClick)
                        .clearAndSetSemantics {
                            contentDescription = numberLabel
                            role = Role.Button
                            onClick { onNumberClick(); true }
                        }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TopBarNumber(
                        number = number,
                        numberStyle = numberStyle,
                        sizeSp = 28f,
                        accentColor = accentColor,
                        textColor = textColor,
                        backdrops = readerTopBarNumberBackdrops(style, textColor, pageColor, collapsed = false),
                    )
                }
            }
        }
        // Collapsed, every header style shows "2 Title" on one line.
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
                TopBarNumber(
                    number = number,
                    numberStyle = numberStyle,
                    sizeSp = 16f,
                    accentColor = accentColor,
                    textColor = textColor,
                    backdrops = readerTopBarNumberBackdrops(style, textColor, pageColor, collapsed = true),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = title,
                    style = AppType.rowTitleStrong,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }

        if (collapsed && showProgress) {
            ProgressLine(
                progress = progress,
                color = accentColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 30.dp, end = 30.dp, bottom = 1.dp)
                    .fillMaxWidth()
                    .height(3.dp),
            )
        }
    }
}

/**
 * The hymn number as the top bar shows it, in the Customizer's Top Bar
 * Number style, with the small ▾ that says it opens the keypad.
 * [sizeSp] is the plain number's size; the boxed styles scale from it.
 * [backdrops] are what it sits on: Swiss Mono keeps the accent on its
 * tinted box only where that reads on all of them, else the text colour.
 */
@Composable
internal fun TopBarNumber(
    number: Int,
    numberStyle: LyricsNumberStyle,
    sizeSp: Float,
    accentColor: Color,
    textColor: Color,
    backdrops: List<Color>,
) {
    val style = LocalAppStyle.current
    val markSize = (sizeSp * 0.7f).dp
    when (numberStyle) {
        LyricsNumberStyle.GLASS_PILL -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = number.toString(),
                fontSize = sizeSp.sp,
                lineHeight = (sizeSp * 1.1f).sp,
                fontWeight = FontWeight.SemiBold,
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
                .background(accentColor.copy(alpha = SWISS_MONO_TINT))
                .border(1.25.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                .padding(start = 6.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val ink = remember(accentColor, textColor, backdrops) {
                accentOnOwnTint(accentColor, SWISS_MONO_TINT, backdrops, textColor).second
            }
            Text(
                text = "[ ${number.toString().padStart(2, '0')} ]",
                fontSize = (sizeSp * 0.62f).sp,
                lineHeight = (sizeSp * 1.05f).sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                color = ink,
                maxLines = 1,
            )
            DropMark(ink, markSize * 0.8f)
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
